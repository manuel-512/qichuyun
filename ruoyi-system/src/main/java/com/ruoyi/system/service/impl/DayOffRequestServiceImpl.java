package com.ruoyi.system.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.system.domain.AttendanceRecord;
import com.ruoyi.system.domain.DayOffRequest;
import com.ruoyi.system.domain.DayOffAdjustment;
import com.ruoyi.system.domain.vo.DayOffQuotaSummary;
import com.ruoyi.system.mapper.AttendanceRecordMapper;
import com.ruoyi.system.mapper.DayOffAdjustmentMapper;
import com.ruoyi.system.mapper.DayOffRequestMapper;
import com.ruoyi.system.mapper.LegalHolidayConfigMapper;
import com.ruoyi.system.domain.SysUserNotice;
import com.ruoyi.system.service.IDayOffRequestService;
import com.ruoyi.system.service.IAttendanceParticipantService;
import com.ruoyi.system.service.IPushNotificationService;
import com.ruoyi.system.service.ISysUserNoticeService;
import com.ruoyi.system.service.ITodoTaskService;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.system.service.ISysUserService;

/**
 * 调休申请Service实现
 *
 * @author 伊甸
 * @date 2026-02-27
 */
@Service
public class DayOffRequestServiceImpl implements IDayOffRequestService
{
    private static final int QUOTA_TYPE_NORMAL = 1;
    private static final int QUOTA_TYPE_LEGAL_PAID_HOLIDAY = 2;

    @Autowired
    private DayOffRequestMapper dayOffRequestMapper;

    @Autowired
    private AttendanceRecordMapper attendanceRecordMapper;

    @Autowired
    private DayOffAdjustmentMapper dayOffAdjustmentMapper;

    @Autowired
    private com.ruoyi.system.mapper.LeaveApplicationMapper leaveApplicationMapper;

    @Autowired
    private ISysUserNoticeService userNoticeService;

    @Autowired
    private ITodoTaskService todoTaskService;

    @Autowired
    private ISysUserService userService;

    @Autowired
    private LegalHolidayConfigMapper legalHolidayConfigMapper;

    @Autowired
    private IPushNotificationService pushNotificationService;

    @Autowired
    private IAttendanceParticipantService attendanceParticipantService;

    @Autowired
    private DepartmentAttendanceGuard departmentAttendanceGuard;

    @Override
    public DayOffRequest selectDayOffRequestById(Long id)
    {
        DayOffRequest request = dayOffRequestMapper.selectDayOffRequestById(id);
        fillApprovalRoute(request);
        return request;
    }

    @Override
    public List<DayOffRequest> selectDayOffRequestList(DayOffRequest dayOffRequest)
    {
        List<DayOffRequest> list = dayOffRequestMapper.selectDayOffRequestList(dayOffRequest);
        for (DayOffRequest request : list) {
            fillApprovalRoute(request);
        }
        return list;
    }

    @Override
    public int insertDayOffRequest(DayOffRequest dayOffRequest)
    {
        prepareEmployeeSnapshot(dayOffRequest);
        normalizeAndSetQuotaType(dayOffRequest);
        calcDayOffDays(dayOffRequest);

        // 校验日期是否与已有请假/调休重叠
        validateDayOffDateOverlap(dayOffRequest.getEmployeeId(),
            dayOffRequest.getDayOffDate(),
            dayOffRequest.getDayOffEndDate(),
            null);

        validateDayOffQuota(dayOffRequest);

        // 检查部门出勤人数
        departmentAttendanceGuard.validateDayOffAvailable(dayOffRequest, null);

        dayOffRequest.setCreateBy(SecurityUtils.getUsername());
        dayOffRequest.setCreateTime(DateUtils.getNowDate());
        fillApprovalRoute(dayOffRequest);
        int result = dayOffRequestMapper.insertDayOffRequest(dayOffRequest);

        // 生成待办任务给所有审批人
        if (result > 0) {
            createApprovalTodos(dayOffRequest);
        }

        return result;
    }

    @Override
    public int updateDayOffRequest(DayOffRequest dayOffRequest)
    {
        // 如果修改了日期，需要重新校验
        if (dayOffRequest.getDayOffDate() != null) {
            DayOffRequest existing = dayOffRequestMapper.selectDayOffRequestById(dayOffRequest.getId());
            if (existing != null) {
                Date endDate = dayOffRequest.getDayOffEndDate() != null ?
                    dayOffRequest.getDayOffEndDate() : dayOffRequest.getDayOffDate();
                validateDayOffDateOverlap(existing.getEmployeeId(),
                    dayOffRequest.getDayOffDate(),
                    endDate,
                    dayOffRequest.getId());
                DayOffRequest candidate = new DayOffRequest();
                candidate.setId(existing.getId());
                candidate.setEmployeeId(existing.getEmployeeId());
                candidate.setEmployeeName(existing.getEmployeeName());
                candidate.setDeptId(existing.getDeptId());
                candidate.setDeptName(existing.getDeptName());
                candidate.setDayOffDate(dayOffRequest.getDayOffDate());
                candidate.setDayOffEndDate(endDate);
                candidate.setStartPeriod(dayOffRequest.getStartPeriod() != null ? dayOffRequest.getStartPeriod() : existing.getStartPeriod());
                candidate.setEndPeriod(dayOffRequest.getEndPeriod() != null ? dayOffRequest.getEndPeriod() : existing.getEndPeriod());
                departmentAttendanceGuard.validateDayOffAvailable(candidate, existing.getId());
            }
        }
        dayOffRequest.setUpdateBy(SecurityUtils.getUsername());
        return dayOffRequestMapper.updateDayOffRequest(dayOffRequest);
    }

    @Override
    public int deleteDayOffRequestByIds(Long[] ids)
    {
        return dayOffRequestMapper.deleteDayOffRequestByIds(ids);
    }

    @Override
    @Transactional
    public int approve(Long id, String approveRemark)
    {
        DayOffRequest request = dayOffRequestMapper.selectDayOffRequestById(id);
        if (request == null || request.getStatus() != 0)
        {
            throw new ServiceException("该调休申请不存在或已处理");
        }
        validateDayOffQuota(request);
        departmentAttendanceGuard.validateDayOffAvailable(request, request.getId());
        // 更新审批状态
        DayOffRequest update = new DayOffRequest();
        update.setId(id);
        update.setStatus(1);
        update.setApproverId(SecurityUtils.getUserId());
        update.setApproverName(SecurityUtils.getLoginUser().getUser().getNickName());
        update.setApproveTime(new Date());
        update.setApproveRemark(approveRemark);
        update.setUpdateBy(SecurityUtils.getUsername());
        int rows = dayOffRequestMapper.updateDayOffRequest(update);

        // 自动生成考勤记录 status=6
        generateDayOffAttendanceRecord(request);

        // 删除待办任务
        todoTaskService.completeTodo(id, "dayoff");

        // 发送审批通知给申请人
        if (rows > 0) {
            SysUserNotice notice = new SysUserNotice();
            notice.setUserId(request.getEmployeeId());
            notice.setTitle("调休申请审批通知");
            notice.setContent(String.format("您的调休申请已通过审批。审批人：%s，审批时间：%s",
                SecurityUtils.getLoginUser().getUser().getNickName(), DateUtils.getTime()));
            notice.setType("2");
            notice.setStatus("0");
            userNoticeService.insertUserNotice(notice);

            // 获取通知ID用于推送跳转
            Long noticeId = notice.getNoticeId();

            // 发送推送通知
            try {
                pushNotificationService.sendApprovalResultPush(request.getEmployeeId(), "通过", "dayoff", noticeId, id);
            } catch (Exception e) {
                // 日志已在上层记录
            }
        }

        return rows;
    }

    @Override
    public int reject(Long id, String approveRemark)
    {
        DayOffRequest request = dayOffRequestMapper.selectDayOffRequestById(id);
        if (request == null || request.getStatus() != 0)
        {
            throw new ServiceException("该调休申请不存在或已处理");
        }
        DayOffRequest update = new DayOffRequest();
        update.setId(id);
        update.setStatus(2);
        update.setApproverId(SecurityUtils.getUserId());
        update.setApproverName(SecurityUtils.getLoginUser().getUser().getNickName());
        update.setApproveTime(new Date());
        update.setApproveRemark(approveRemark);
        update.setUpdateBy(SecurityUtils.getUsername());
        int rows = dayOffRequestMapper.updateDayOffRequest(update);

        // 删除待办任务
        todoTaskService.completeTodo(id, "dayoff");

        // 发送审批通知给申请人
        if (rows > 0) {
            SysUserNotice notice = new SysUserNotice();
            notice.setUserId(request.getEmployeeId());
            notice.setTitle("调休申请审批通知");
            notice.setContent(String.format("您的调休申请已被拒绝。审批人：%s，拒绝原因：%s，审批时间：%s",
                SecurityUtils.getLoginUser().getUser().getNickName(), approveRemark, DateUtils.getTime()));
            notice.setType("2");
            notice.setStatus("0");
            userNoticeService.insertUserNotice(notice);

            // 获取通知ID用于推送跳转
            Long noticeId = notice.getNoticeId();

            // 发送推送通知
            try {
                pushNotificationService.sendApprovalResultPush(request.getEmployeeId(), "拒绝", "dayoff", noticeId, id);
            } catch (Exception e) {
                // 日志已在上层记录
            }
        }

        return rows;
    }

    @Override
    public int cancel(Long id)
    {
        DayOffRequest request = dayOffRequestMapper.selectDayOffRequestById(id);
        if (request == null)
        {
            throw new ServiceException("调休申请不存在");
        }
        if (request.getStatus() != 0)
        {
            throw new ServiceException("只能撤销待审批状态的申请");
        }
        // 校验只能撤销自己的申请
        Long currentUserId = SecurityUtils.getUserId();
        if (!currentUserId.equals(request.getEmployeeId()))
        {
            throw new ServiceException("只能撤销自己的申请");
        }
        DayOffRequest update = new DayOffRequest();
        update.setId(id);
        update.setStatus(3); // 3=已撤销
        update.setUpdateBy(SecurityUtils.getUsername());
        return dayOffRequestMapper.updateDayOffRequest(update);
    }

    @Override
    @Transactional
    public int assignDayOff(DayOffRequest dayOffRequest)
    {
        prepareEmployeeSnapshot(dayOffRequest);
        normalizeAndSetQuotaType(dayOffRequest);
        calcDayOffDays(dayOffRequest);

        // 校验日期是否与已有请假/调休重叠
        validateDayOffDateOverlap(dayOffRequest.getEmployeeId(),
            dayOffRequest.getDayOffDate(),
            dayOffRequest.getDayOffEndDate(),
            null);

        validateDayOffQuota(dayOffRequest);
        departmentAttendanceGuard.validateDayOffAvailable(dayOffRequest, null);
        dayOffRequest.setApplyType(2);
        dayOffRequest.setStatus(1);
        dayOffRequest.setApproverId(SecurityUtils.getUserId());
        dayOffRequest.setApproverName(SecurityUtils.getLoginUser().getUser().getNickName());
        dayOffRequest.setApproveTime(new Date());
        dayOffRequest.setCreateBy(SecurityUtils.getUsername());
        dayOffRequest.setCreateTime(DateUtils.getNowDate());
        fillApprovalRoute(dayOffRequest);
        int rows = dayOffRequestMapper.insertDayOffRequest(dayOffRequest);

        // 自动生成考勤记录
        generateDayOffAttendanceRecord(dayOffRequest);
        return rows;
    }

    private void prepareEmployeeSnapshot(DayOffRequest request)
    {
        if (request == null || request.getEmployeeId() == null) {
            throw new ServiceException("调休员工不能为空");
        }
        SysUser employee = userService.selectUserById(request.getEmployeeId());
        if (employee == null) {
            throw new ServiceException("调休员工不存在");
        }
        if (!attendanceParticipantService.isAttendanceParticipant(employee)) {
            throw new ServiceException("总经理不参与调休申请");
        }
        request.setEmployeeName(employee.getNickName());
        request.setDeptId(employee.getDeptId());
        if (employee.getDept() != null) {
            request.setDeptName(employee.getDept().getDeptName());
        }
    }

    /**
     * 根据开始/结束日期和时段自动计算dayOffDays
     * startPeriod/endPeriod: 1=上午(0.5天), 2=下午(0.5天), 3=全天(1天)
     */
    private void calcDayOffDays(DayOffRequest req)
    {
        if (req.getDayOffDate() == null || req.getDayOffEndDate() == null) return;
        int sp = req.getStartPeriod() != null ? req.getStartPeriod() : 3;
        int ep = req.getEndPeriod() != null ? req.getEndPeriod() : 3;
        ZoneId zone = ZoneId.systemDefault();
        LocalDate start = req.getDayOffDate().toInstant().atZone(zone).toLocalDate();
        LocalDate end = req.getDayOffEndDate().toInstant().atZone(zone).toLocalDate();
        double days = calcDayOffDaysValue(start, end, sp, ep);
        req.setDayOffDays(new BigDecimal(String.valueOf(days)));
    }

    private double calcDayOffDaysValue(LocalDate start, LocalDate end, int sp, int ep) {
        if (start.equals(end)) {
            return sp == ep ? periodValue(sp) : Math.min(periodValue(sp) + periodValue(ep), 1.0);
        }
        double days = periodValue(sp) + periodValue(ep);
        for (LocalDate d = start.plusDays(1); d.isBefore(end); d = d.plusDays(1)) {
            days += 1.0;
        }
        return days;
    }

    private double periodValue(int period) {
        return period == 3 ? 1.0 : 0.5;
    }

    /**
     * 验证部门出勤人数：每天至少保证1人正常出勤
     */
    private void validateDepartmentAttendance(DayOffRequest request)
    {
        if (request.getDeptId() == null || request.getDayOffDate() == null) return;

        // 查询部门总人数
        int totalEmployees = dayOffRequestMapper.countDeptEmployees(request.getDeptId());
        if (totalEmployees <= 1) return; // 部门只有1人或0人，无需检查

        Date endDate = request.getDayOffEndDate() != null ? request.getDayOffEndDate() : request.getDayOffDate();
        Calendar cal = Calendar.getInstance();
        cal.setTime(request.getDayOffDate());
        Calendar endCal = Calendar.getInstance();
        endCal.setTime(endDate);

        // 检查每一天的调休人数
        while (!cal.after(endCal))
        {
            int dayOffCount = dayOffRequestMapper.countApprovedDayOffByDeptAndDate(request.getDeptId(), cal.getTime());
            // 如果加上当前申请人，调休人数将等于部门总人数，则拒绝
            if (dayOffCount + 1 >= totalEmployees) {
                throw new ServiceException("调休申请失败：部门每天至少需要1人正常出勤，该日期已有" + dayOffCount + "人调休");
            }
            cal.add(Calendar.DAY_OF_MONTH, 1);
        }
    }

    /**
     * 按天拆分生成 status=6 的考勤记录，支持首日下午/末日上午半天
     */
    private void generateDayOffAttendanceRecord(DayOffRequest request)
    {
        if (request.getDayOffDate() == null) return;
        Date endDate = request.getDayOffEndDate() != null ? request.getDayOffEndDate() : request.getDayOffDate();
        int sp = request.getStartPeriod() != null ? request.getStartPeriod() : 3;
        int ep = request.getEndPeriod() != null ? request.getEndPeriod() : 3;

        Calendar cal = Calendar.getInstance();
        cal.setTime(request.getDayOffDate());
        Calendar endCal = Calendar.getInstance();
        endCal.setTime(endDate);

        while (!cal.after(endCal))
        {
            LocalDate localDate = cal.getTime().toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
            boolean isFirst = isSameDay(cal, request.getDayOffDate());
            boolean isLast = isSameDay(cal, endDate);
            List<DayOffSegment> segments = getDayOffSegments(isFirst, isLast, sp, ep);
            String dateStr = localDate.toString();
            for (DayOffSegment segment : segments) {
                if (attendanceRecordMapper.selectRecordByEmployeeDateAndClockType(
                        request.getEmployeeId(), segment.clockType, dateStr) == null) {
                    insertDayOffRecord(request, cal.getTime(), segment.clockType, segment.remark);
                }
            }
            cal.add(Calendar.DAY_OF_MONTH, 1);
        }
    }

    private List<DayOffSegment> getDayOffSegments(boolean isFirst, boolean isLast, int sp, int ep)
    {
        List<DayOffSegment> segments = new ArrayList<>();
        // 新语义: 1=上午, 2=下午, 3=全天
        if (isFirst && isLast) {
            // 单天：按startPeriod和endPeriod组合
            addSegmentsByPeriod(segments, sp);
            if (sp != ep) addSegmentsByPeriod(segments, ep);
            return segments;
        }
        if (isFirst) {
            addSegmentsByPeriod(segments, sp);
            return segments;
        }
        if (isLast) {
            addSegmentsByPeriod(segments, ep);
            return segments;
        }
        // 中间天：全天
        segments.add(new DayOffSegment(1L, "调休全天"));
        segments.add(new DayOffSegment(2L, "调休全天"));
        return segments;
    }

    private void addSegmentsByPeriod(List<DayOffSegment> segments, int period) {
        if (period == 1) {
            segments.add(new DayOffSegment(1L, "调休半天（上午）"));
        } else if (period == 2) {
            segments.add(new DayOffSegment(2L, "调休半天（下午）"));
        } else {
            segments.add(new DayOffSegment(1L, "调休全天"));
            segments.add(new DayOffSegment(2L, "调休全天"));
        }
    }

    private boolean isSameDay(Calendar cal, Date date)
    {
        Calendar c2 = Calendar.getInstance();
        c2.setTime(date);
        return cal.get(Calendar.YEAR) == c2.get(Calendar.YEAR)
            && cal.get(Calendar.DAY_OF_YEAR) == c2.get(Calendar.DAY_OF_YEAR);
    }

    private void insertDayOffRecord(DayOffRequest request, Date clockTime, Long clockType, String remark)
    {
        AttendanceRecord record = new AttendanceRecord();
        record.setEmployeeId(request.getEmployeeId());
        record.setEmployeeName(request.getEmployeeName());
        record.setDeptId(request.getDeptId());
        record.setDeptName(request.getDeptName());
        record.setClockType(clockType);
        record.setAttendanceType(3L);
        record.setClockTime(clockTime);
        record.setIsFieldWork(0L);
        record.setStatus(6L);
        record.setQuotaType(normalizeQuotaType(request));
        record.setRemark(buildDayOffRecordRemark(request, remark));
        attendanceRecordMapper.insertAttendanceRecord(record);
    }

    private void validateDayOffQuota(DayOffRequest request)
    {
        if (request.getEmployeeId() == null || request.getDayOffDate() == null) return;
        int quotaType = normalizeAndSetQuotaType(request);
        Date endDate = request.getDayOffEndDate() != null ? request.getDayOffEndDate() : request.getDayOffDate();
        Map<YearMonth, BigDecimal> requested = splitDayOffDaysByMonth(request);
        if (requested.isEmpty()) return;
        if (quotaType == QUOTA_TYPE_LEGAL_PAID_HOLIDAY && requested.size() > 1) {
            throw new ServiceException("法定带薪假期调休暂不支持跨月，请按月份拆分提交");
        }

        List<DayOffRequest> approved = dayOffRequestMapper.selectApprovedDayOffByEmployeeAndRange(
            request.getEmployeeId(), request.getDayOffDate(), endDate, request.getId());
        Map<YearMonth, BigDecimal> usedByMonth = new HashMap<>();
        for (DayOffRequest approvedReq : approved) {
            if (normalizeQuotaType(approvedReq) != quotaType) {
                continue;
            }
            Map<YearMonth, BigDecimal> split = splitDayOffDaysByMonth(approvedReq);
            for (Map.Entry<YearMonth, BigDecimal> entry : split.entrySet()) {
                usedByMonth.merge(entry.getKey(), entry.getValue(), BigDecimal::add);
            }
        }

        Map<YearMonth, BigDecimal> adjustByMonth = new HashMap<>();
        List<DayOffAdjustment> adjustments = dayOffAdjustmentMapper
            .selectAdjustmentsByEmployeeAndRange(request.getEmployeeId(), request.getDayOffDate(), endDate);
        for (DayOffAdjustment adjustment : adjustments) {
            if (adjustment.getAdjustDate() == null || adjustment.getAdjustDays() == null) continue;
            YearMonth ym = YearMonth.from(adjustment.getAdjustDate().toInstant().atZone(ZoneId.systemDefault()).toLocalDate());
            adjustByMonth.merge(ym, adjustment.getAdjustDays(), BigDecimal::add);
        }

        for (Map.Entry<YearMonth, BigDecimal> entry : requested.entrySet()) {
            YearMonth ym = entry.getKey();
            BigDecimal adjustDays = quotaType == QUOTA_TYPE_NORMAL
                ? adjustByMonth.getOrDefault(ym, BigDecimal.ZERO)
                : BigDecimal.ZERO;
            BigDecimal used = usedByMonth.getOrDefault(ym, BigDecimal.ZERO)
                .subtract(adjustDays);
            if (used.compareTo(BigDecimal.ZERO) < 0) {
                used = BigDecimal.ZERO;
            }
            BigDecimal apply = entry.getValue();
            BigDecimal quota = quotaType == QUOTA_TYPE_LEGAL_PAID_HOLIDAY
                ? countLegalHolidayQuotaDays(ym)
                : countNormalQuotaDays(ym);
            if (used.add(apply).compareTo(quota) > 0) {
                BigDecimal remaining = quota.subtract(used).max(BigDecimal.ZERO).setScale(1, RoundingMode.DOWN);
                String monthLabel = ym.toString();
                String quotaName = quotaType == QUOTA_TYPE_LEGAL_PAID_HOLIDAY ? "法定带薪假期" : "普通调休";
                throw new ServiceException(quotaName + "额度不足：" + monthLabel + "剩余可用" + remaining + "天");
            }
        }
    }

    @Override
    public DayOffQuotaSummary getMonthlyQuotaSummary(Long employeeId, YearMonth yearMonth)
    {
        DayOffQuotaSummary summary = new DayOffQuotaSummary();
        if (employeeId == null || yearMonth == null) {
            summary.setMonth(yearMonth != null ? yearMonth.toString() : "");
            fillZeroQuotaSummary(summary);
            return summary;
        }

        ZoneId zone = ZoneId.systemDefault();
        LocalDate start = yearMonth.atDay(1);
        LocalDate end = yearMonth.atEndOfMonth();
        Date startDate = Date.from(start.atStartOfDay(zone).toInstant());
        Date endDate = Date.from(end.atStartOfDay(zone).toInstant());

        List<DayOffRequest> approved = dayOffRequestMapper.selectApprovedDayOffByEmployeeAndRange(
            employeeId, startDate, endDate, null);
        BigDecimal normalUsed = BigDecimal.ZERO;
        BigDecimal legalUsed = BigDecimal.ZERO;
        for (DayOffRequest approvedReq : approved) {
            Map<YearMonth, BigDecimal> split = splitDayOffDaysByMonth(approvedReq);
            BigDecimal usedInMonth = split.getOrDefault(yearMonth, BigDecimal.ZERO);
            if (normalizeQuotaType(approvedReq) == QUOTA_TYPE_LEGAL_PAID_HOLIDAY) {
                legalUsed = legalUsed.add(usedInMonth);
            } else {
                normalUsed = normalUsed.add(usedInMonth);
            }
        }

        List<DayOffAdjustment> adjustments = dayOffAdjustmentMapper
            .selectAdjustmentsByEmployeeAndRange(employeeId, startDate, endDate);
        BigDecimal adjusted = BigDecimal.ZERO;
        for (DayOffAdjustment adjustment : adjustments) {
            if (adjustment.getAdjustDate() == null || adjustment.getAdjustDays() == null) continue;
            YearMonth ym = YearMonth.from(adjustment.getAdjustDate().toInstant().atZone(zone).toLocalDate());
            if (yearMonth.equals(ym)) {
                adjusted = adjusted.add(adjustment.getAdjustDays());
            }
        }

        BigDecimal normalUsedAfterAdjust = normalUsed.subtract(adjusted);
        if (normalUsedAfterAdjust.compareTo(BigDecimal.ZERO) < 0) {
            normalUsedAfterAdjust = BigDecimal.ZERO;
        }

        BigDecimal normalQuota = countNormalQuotaDays(yearMonth);
        BigDecimal legalQuota = countLegalHolidayQuotaDays(yearMonth);
        BigDecimal totalQuota = normalQuota.add(legalQuota);
        BigDecimal totalUsed = normalUsedAfterAdjust.add(legalUsed);
        BigDecimal normalRemaining = normalQuota.subtract(normalUsedAfterAdjust).max(BigDecimal.ZERO);
        BigDecimal legalRemaining = legalQuota.subtract(legalUsed).max(BigDecimal.ZERO);
        BigDecimal totalRemaining = normalRemaining.add(legalRemaining);

        summary.setMonth(yearMonth.toString());
        summary.setQuotaDays(scaleDays(totalQuota));
        summary.setUsedDays(scaleDays(totalUsed));
        summary.setAdjustDays(scaleDays(adjusted));
        summary.setRemainingDays(scaleDays(totalRemaining));
        summary.setNormalQuotaDays(scaleDays(normalQuota));
        summary.setNormalUsedDays(scaleDays(normalUsedAfterAdjust));
        summary.setNormalAdjustDays(scaleDays(adjusted));
        summary.setNormalRemainingDays(scaleDays(normalRemaining));
        summary.setLegalHolidayQuotaDays(scaleDays(legalQuota));
        summary.setLegalHolidayUsedDays(scaleDays(legalUsed));
        summary.setLegalHolidayRemainingDays(scaleDays(legalRemaining));
        return summary;
    }

    private void fillZeroQuotaSummary(DayOffQuotaSummary summary)
    {
        summary.setQuotaDays(BigDecimal.ZERO);
        summary.setUsedDays(BigDecimal.ZERO);
        summary.setAdjustDays(BigDecimal.ZERO);
        summary.setRemainingDays(BigDecimal.ZERO);
        summary.setNormalQuotaDays(BigDecimal.ZERO);
        summary.setNormalUsedDays(BigDecimal.ZERO);
        summary.setNormalAdjustDays(BigDecimal.ZERO);
        summary.setNormalRemainingDays(BigDecimal.ZERO);
        summary.setLegalHolidayQuotaDays(BigDecimal.ZERO);
        summary.setLegalHolidayUsedDays(BigDecimal.ZERO);
        summary.setLegalHolidayRemainingDays(BigDecimal.ZERO);
    }

    private BigDecimal scaleDays(BigDecimal value)
    {
        return value == null ? BigDecimal.ZERO : value.setScale(1, RoundingMode.DOWN);
    }

    private int normalizeAndSetQuotaType(DayOffRequest request)
    {
        int quotaType = normalizeQuotaType(request);
        request.setQuotaType(quotaType);
        return quotaType;
    }

    private int normalizeQuotaType(DayOffRequest request)
    {
        return request != null && Integer.valueOf(QUOTA_TYPE_LEGAL_PAID_HOLIDAY).equals(request.getQuotaType())
            ? QUOTA_TYPE_LEGAL_PAID_HOLIDAY : QUOTA_TYPE_NORMAL;
    }

    private String buildDayOffRecordRemark(DayOffRequest request, String remark)
    {
        if (normalizeQuotaType(request) != QUOTA_TYPE_LEGAL_PAID_HOLIDAY) {
            return remark;
        }
        if (remark == null || remark.isEmpty()) {
            return "法定带薪假期";
        }
        return remark.replace("调休", "法定带薪假期");
    }

    private Map<YearMonth, BigDecimal> splitDayOffDaysByMonth(DayOffRequest request)
    {
        if (request.getDayOffDate() == null) return Map.of();
        Date endDate = request.getDayOffEndDate() != null ? request.getDayOffEndDate() : request.getDayOffDate();
        int sp = request.getStartPeriod() != null ? request.getStartPeriod() : 3;
        int ep = request.getEndPeriod() != null ? request.getEndPeriod() : 3;
        ZoneId zone = ZoneId.systemDefault();
        LocalDate start = request.getDayOffDate().toInstant().atZone(zone).toLocalDate();
        LocalDate end = endDate.toInstant().atZone(zone).toLocalDate();

        Map<YearMonth, BigDecimal> byMonth = new HashMap<>();
        for (LocalDate date = start; !date.isAfter(end); date = date.plusDays(1)) {
            double dayValue;
            if (date.equals(start) && date.equals(end)) {
                dayValue = sp == ep ? periodValue(sp) : Math.min(periodValue(sp) + periodValue(ep), 1.0);
            } else if (date.equals(start)) {
                dayValue = periodValue(sp);
            } else if (date.equals(end)) {
                dayValue = periodValue(ep);
            } else {
                dayValue = 1.0;
            }
            if (dayValue <= 0) continue;
            YearMonth ym = YearMonth.from(date);
            byMonth.merge(ym, BigDecimal.valueOf(dayValue), BigDecimal::add);
        }
        return byMonth;
    }

    private BigDecimal countNormalQuotaDays(YearMonth ym)
    {
        return BigDecimal.valueOf(Math.max(ym.lengthOfMonth() - 24, 0));
    }

    private BigDecimal countLegalHolidayQuotaDays(YearMonth ym)
    {
        return countHolidayDays(ym).max(BigDecimal.ZERO);
    }

    private BigDecimal countHolidayDays(YearMonth ym)
    {
        BigDecimal companyHolidayDays = legalHolidayConfigMapper.selectCompanyHolidayDays((long) ym.getYear(), ym.getMonthValue());
        if (companyHolidayDays != null) {
            return companyHolidayDays;
        }
        ZoneId zone = ZoneId.systemDefault();
        LocalDate start = ym.atDay(1);
        LocalDate end = ym.atEndOfMonth();
        Date startDate = Date.from(start.atStartOfDay(zone).toInstant());
        Date endDate = Date.from(end.atStartOfDay(zone).toInstant());
        return BigDecimal.valueOf(legalHolidayConfigMapper.countHolidaysBetweenDates(startDate, endDate));
    }

    private static class DayOffSegment {
        private final Long clockType;
        private final String remark;

        private DayOffSegment(Long clockType, String remark) {
            this.clockType = clockType;
            this.remark = remark;
        }
    }

    /**
     * 为审批人创建待办任务
     */
    private void createApprovalTodos(DayOffRequest request)
    {
        List<SysUser> approvers = userService.selectUserList(new SysUser());
        boolean routeToGeneralManager = requiresGeneralManagerApproval(request);
        for (SysUser user : approvers) {
            boolean hasApprovalRole = hasRouteRole(user, routeToGeneralManager);

            if (hasApprovalRole) {
                String title = String.format("%s提交了调休申请", request.getEmployeeName());
                String content = String.format("调休时间：%s 至 %s，调休天数：%s天",
                    DateUtils.parseDateToStr("yyyy-MM-dd", request.getDayOffDate()),
                    DateUtils.parseDateToStr("yyyy-MM-dd", request.getDayOffEndDate()),
                    request.getDayOffDays());
                todoTaskService.createApprovalTodo(user.getUserId(), user.getNickName(),
                    "dayoff", request.getId(), title, content);
                try {
                    pushNotificationService.sendApprovalPush(user.getUserId(), request.getEmployeeName(), "dayoff");
                } catch (Exception e) {
                    // push failure should not block application creation
                }
            }
        }
    }

    private boolean hasRouteRole(SysUser user, boolean routeToGeneralManager)
    {
        if (user == null || user.getUserId() == null) {
            return false;
        }
        SysUser roleUser = user.getRoles() != null && !user.getRoles().isEmpty()
            ? user
            : userService.selectUserById(user.getUserId());
        return roleUser != null && roleUser.getRoles() != null
            && roleUser.getRoles().stream()
                .anyMatch(role -> shouldRouteToRole(role.getRoleKey(), routeToGeneralManager));
    }

    private void fillApprovalRoute(DayOffRequest request)
    {
        if (request != null) {
            request.setNeedGeneralManagerApproval(requiresGeneralManagerApproval(request));
        }
    }

    private boolean requiresGeneralManagerApproval(DayOffRequest request)
    {
        if (request == null) {
            return false;
        }
        boolean longDayOff = request.getDayOffDays() != null
            && request.getDayOffDays().compareTo(new BigDecimal("3")) >= 0;
        return longDayOff || submittedAtOrAfterDeadline(request.getCreateTime());
    }

    private boolean submittedAtOrAfterDeadline(Date submitTime)
    {
        if (submitTime == null) {
            return false;
        }
        java.time.LocalTime submitLocalTime = submitTime.toInstant()
            .atZone(ZoneId.systemDefault())
            .toLocalTime();
        return !submitLocalTime.isBefore(java.time.LocalTime.of(17, 30));
    }

    private boolean shouldRouteToRole(String roleKey, boolean routeToGeneralManager)
    {
        return routeToGeneralManager
            ? "general_manager".equals(roleKey)
            : "admin_manager".equals(roleKey);
    }

    /**
     * 校验调休日期是否与已有请假/调休重叠
     * @param employeeId 员工ID
     * @param dayOffDate 调休开始日期
     * @param dayOffEndDate 调休结束日期
     * @param excludeId 排除的申请ID（修改时传入当前申请ID）
     * @throws ServiceException 如果日期重叠
     */
    private void validateDayOffDateOverlap(Long employeeId, Date dayOffDate, Date dayOffEndDate, Long excludeId) {
        Date endDate = dayOffEndDate != null ? dayOffEndDate : dayOffDate;

        // 1. 检查是否与已有调休重叠
        List<DayOffRequest> existingDayOffs = dayOffRequestMapper.selectApprovedDayOffByEmployeeAndRange(
            employeeId, dayOffDate, endDate, excludeId);

        if (!existingDayOffs.isEmpty()) {
            DayOffRequest conflict = existingDayOffs.get(0);
            String conflictRange = DateUtils.parseDateToStr("yyyy-MM-dd", conflict.getDayOffDate())
                + " 至 " + DateUtils.parseDateToStr("yyyy-MM-dd", conflict.getDayOffEndDate());
            throw new ServiceException("调休日期冲突：您在 " + conflictRange + " 已有调休申请（状态："
                + getStatusText(conflict.getStatus()) + "）");
        }

        // 2. 检查是否与已有请假重叠
        List<com.ruoyi.system.domain.LeaveApplication> existingLeaves =
            leaveApplicationMapper.selectLeaveByEmployeeAndRange(employeeId, dayOffDate, endDate, null);

        if (!existingLeaves.isEmpty()) {
            com.ruoyi.system.domain.LeaveApplication conflict = existingLeaves.get(0);
            String conflictRange = DateUtils.parseDateToStr("yyyy-MM-dd", conflict.getStartTime())
                + " 至 " + DateUtils.parseDateToStr("yyyy-MM-dd", conflict.getEndTime());
            throw new ServiceException("调休日期冲突：您在 " + conflictRange + " 已有请假申请（状态："
                + getStatusText(conflict.getStatus()) + "）");
        }
    }

    /**
     * 获取状态文本
     */
    private String getStatusText(Integer status) {
        if (status == null) return "未知";
        if (status == 0) return "待审批";
        if (status == 1) return "已通过";
        if (status == 2) return "已拒绝";
        if (status == 3) return "已撤销";
        return "未知";
    }

    /**
     * 获取状态文本（Long类型）
     */
    private String getStatusText(Long status) {
        if (status == null) return "未知";
        return getStatusText(status.intValue());
    }
}
