package com.ruoyi.system.service.impl;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.AttendanceUtils;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.SecurityUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.system.mapper.AttendanceRecordMapper;
import com.ruoyi.system.mapper.AttendanceConfigMapper;
import com.ruoyi.system.mapper.DayOffRequestMapper;
import com.ruoyi.system.mapper.LeaveApplicationMapper;
import com.ruoyi.system.domain.AttendanceRecord;
import com.ruoyi.system.domain.DayOffRequest;
import com.ruoyi.system.domain.LeaveApplication;
import com.ruoyi.system.domain.SysUserNotice;
import com.ruoyi.system.service.IAnnualLeaveQuotaService;
import com.ruoyi.system.service.IAttendanceParticipantService;
import com.ruoyi.system.service.ILeaveApplicationService;
import com.ruoyi.system.service.IPushNotificationService;
import com.ruoyi.system.service.ISysUserService;
import com.ruoyi.system.service.ISysUserNoticeService;
import com.ruoyi.system.service.ITodoTaskService;

/**
 * 请假申请Service业务层处理
 * 
 * @author 伊甸
 * @date 2026-02-20
 */
@Service
public class LeaveApplicationServiceImpl implements ILeaveApplicationService
{
    private static final Logger log = LoggerFactory.getLogger(LeaveApplicationServiceImpl.class);
    private static final int PERIOD_AM = 1;
    private static final int PERIOD_PM = 2;
    private static final int PERIOD_FULL_DAY = 3;

    @Autowired
    private LeaveApplicationMapper leaveApplicationMapper;

    @Autowired
    private DayOffRequestMapper dayOffRequestMapper;

    @Autowired
    private AttendanceRecordMapper attendanceRecordMapper;

    @Autowired
    private AttendanceConfigMapper attendanceConfigMapper;

    @Autowired
    private ISysUserService userService;

    @Autowired
    private ISysUserNoticeService userNoticeService;

    @Autowired
    private ITodoTaskService todoTaskService;

    @Autowired
    private IAnnualLeaveQuotaService annualLeaveQuotaService;

    @Autowired
    private IPushNotificationService pushNotificationService;

    @Autowired
    private IAttendanceParticipantService attendanceParticipantService;

    @Autowired
    private DepartmentAttendanceGuard departmentAttendanceGuard;

    /**
     * 查询请假申请
     * 
     * @param id 请假申请主键
     * @return 请假申请
     */
    @Override
    public LeaveApplication selectLeaveApplicationById(Long id)
    {
        LeaveApplication leave = leaveApplicationMapper.selectLeaveApplicationById(id);
        fillApprovalRoute(leave);
        return leave;
    }

    /**
     * 查询请假申请列表
     *
     * @param leaveApplication 请假申请
     * @return 请假申请
     */
    @Override
    public List<LeaveApplication> selectLeaveApplicationList(LeaveApplication leaveApplication)
    {
        // 获取当前登录用户
        SysUser currentUser = SecurityUtils.getLoginUser().getUser();

        boolean isAdmin = hasRole(currentUser, "admin");
        boolean isGeneralManager = hasRole(currentUser, "general_manager");
        boolean isAdminManager = hasRole(currentUser, "admin_manager");

        // 检查是否有全局查看权限（超级管理员、总经理、行政部）
        boolean hasGlobalView = isAdmin || isGeneralManager || isAdminManager;

        // 如果没有全局查看权限，只能查看自己的申请
        if (!hasGlobalView) {
            leaveApplication.setEmployeeId(currentUser.getUserId());
        }
        // 行政部不展示需要总经理审批的他人请假单，避免看到自己无权处理的待审批事项。
        if (isAdminManager && !isAdmin && !isGeneralManager) {
            leaveApplication.getParams().put("hideGeneralManagerApproval", true);
            leaveApplication.getParams().put("currentUserId", currentUser.getUserId());
        }

        List<LeaveApplication> list = leaveApplicationMapper.selectLeaveApplicationList(leaveApplication);
        for (LeaveApplication leave : list) {
            fillApprovalRoute(leave);
        }
        return list;
    }

    private boolean hasRole(SysUser user, String roleKey)
    {
        return user != null && user.getRoles() != null
            && user.getRoles().stream().anyMatch(role -> roleKey.equals(role.getRoleKey()));
    }

    /**
     * 新增请假申请
     *
     * @param leaveApplication 请假申请
     * @return 结果
     */
    @Override
    public int insertLeaveApplication(LeaveApplication leaveApplication)
    {
        // 获取当前登录用户ID
        Long userId = SecurityUtils.getUserId();
        leaveApplication.setEmployeeId(userId);

        SysUser user = userService.selectUserById(userId);
        if (user == null) {
            throw new ServiceException("用户不存在");
        }

        // 检查是否是总经理，总经理无需申请请假
        if (!attendanceParticipantService.isAttendanceParticipant(user)) {
            throw new ServiceException("总经理无需申请请假");
        }

        // 检查是否超过申请时间限制

        normalizeLeavePeriods(leaveApplication);
        leaveApplication.setLeaveDays(calculateLeaveDays(leaveApplication.getStartTime(),
            leaveApplication.getEndTime(), leaveApplication.getStartPeriod(), leaveApplication.getEndPeriod()));

        leaveApplication.setEmployeeName(user.getNickName());
        leaveApplication.setDeptId(user.getDeptId());
        if (user.getDept() != null) {
            leaveApplication.setDeptName(user.getDept().getDeptName());
        }
        leaveApplication.setApplyTime(DateUtils.getNowDate());

        // 校验日期是否与已有请假/调休重叠
        validateLeaveDateOverlap(userId, leaveApplication.getStartTime(), leaveApplication.getEndTime(), null);

        // 如果是年假，检查额度并设置带薪标识
        if (leaveApplication.getLeaveType() != null && leaveApplication.getLeaveType() == 3L) {
            int year = leaveApplication.getStartTime().toInstant().atZone(ZoneId.systemDefault()).toLocalDate().getYear();
            com.ruoyi.system.domain.AnnualLeaveQuota quota = annualLeaveQuotaService.getOrInitQuota(userId, user.getNickName(), year);
            if (quota.getRemainingDays().compareTo(leaveApplication.getLeaveDays()) < 0) {
                throw new ServiceException("年假余额不足，剩余：" + quota.getRemainingDays() + "天");
            }
            leaveApplication.setIsPaid(1L);
        } else {
            leaveApplication.setIsPaid(0L);
        }

        departmentAttendanceGuard.validateLeaveAvailable(leaveApplication, null);
        fillApprovalRoute(leaveApplication);
        leaveApplication.setStatus(0L);

        // 统一为单级审批，始终从0开始，由审批人权限控制
        leaveApplication.setApprovalLevel(0);

        leaveApplication.setCreateTime(DateUtils.getNowDate());
        int result = leaveApplicationMapper.insertLeaveApplication(leaveApplication);

        // 生成待办任务给所有审批人
        if (result > 0) {
            createApprovalTodos(leaveApplication);
        }

        return result;
    }

    /**
     * 修改请假申请
     * 
     * @param leaveApplication 请假申请
     * @return 结果
     */
    @Override
    public int updateLeaveApplication(LeaveApplication leaveApplication)
    {
        // 如果修改了日期或时段，需要重新计算天数并校验
        if (leaveApplication.getStartTime() != null || leaveApplication.getEndTime() != null
            || leaveApplication.getStartPeriod() != null || leaveApplication.getEndPeriod() != null) {
            LeaveApplication existing = leaveApplicationMapper.selectLeaveApplicationById(leaveApplication.getId());
            if (existing != null) {
                Date startTime = leaveApplication.getStartTime() != null ? leaveApplication.getStartTime() : existing.getStartTime();
                Date endTime = leaveApplication.getEndTime() != null ? leaveApplication.getEndTime() : existing.getEndTime();
                Integer startPeriod = normalizePeriod(leaveApplication.getStartPeriod(), existing.getStartPeriod());
                Integer endPeriod = normalizePeriod(leaveApplication.getEndPeriod(), existing.getEndPeriod());

                validateLeaveDateOverlap(existing.getEmployeeId(), startTime, endTime, leaveApplication.getId());

                LeaveApplication candidate = new LeaveApplication();
                candidate.setId(existing.getId());
                candidate.setEmployeeId(existing.getEmployeeId());
                candidate.setEmployeeName(existing.getEmployeeName());
                candidate.setDeptId(existing.getDeptId());
                candidate.setDeptName(existing.getDeptName());
                candidate.setStartTime(startTime);
                candidate.setEndTime(endTime);
                candidate.setStartPeriod(startPeriod);
                candidate.setEndPeriod(endPeriod);
                departmentAttendanceGuard.validateLeaveAvailable(candidate, existing.getId());

                leaveApplication.setStartPeriod(startPeriod);
                leaveApplication.setEndPeriod(endPeriod);
                leaveApplication.setLeaveDays(calculateLeaveDays(startTime, endTime, startPeriod, endPeriod));
            }
        }
        leaveApplication.setUpdateTime(DateUtils.getNowDate());
        return leaveApplicationMapper.updateLeaveApplication(leaveApplication);
    }

    /**
     * 批量删除请假申请
     * 
     * @param ids 需要删除的请假申请主键
     * @return 结果
     */
    @Override
    public int deleteLeaveApplicationByIds(Long[] ids)
    {
        return leaveApplicationMapper.deleteLeaveApplicationByIds(ids);
    }

    /**
     * 删除请假申请信息
     *
     * @param id 请假申请主键
     * @return 结果
     */
    @Override
    public int deleteLeaveApplicationById(Long id)
    {
        return leaveApplicationMapper.deleteLeaveApplicationById(id);
    }

    /**
     * 审批通过请假申请
     *
     * @param id 请假申请主键
     * @param approverId 审批人ID
     * @return 结果
     */
    @Override
    public int approveLeaveApplication(Long id, Long approverId, String approvalComment)
    {
        LeaveApplication leave = leaveApplicationMapper.selectLeaveApplicationById(id);
        if (leave == null) {
            throw new ServiceException("请假申请不存在");
        }

        SysUser approver = userService.selectUserById(approverId);
        if (!hasLeaveApprovalPermission(leave, approver)) {
            throw new ServiceException("无权限审批此请假申请");
        }

        // 单级审批：直接通过，生成考勤记录
        departmentAttendanceGuard.validateLeaveAvailable(leave, leave.getId());
        int result = leaveApplicationMapper.approveLeaveApplication(id, approverId, DateUtils.getNowDate(), approvalComment);

        if (result > 0) {
            // 生成请假考勤记录
            generateLeaveAttendanceRecords(leave);

            // 如果是年假，扣减额度
            if (leave.getLeaveType() != null && leave.getLeaveType() == 3L) {
                int year = leave.getStartTime().toInstant().atZone(ZoneId.systemDefault()).toLocalDate().getYear();
                annualLeaveQuotaService.deductQuota(leave.getEmployeeId(), year, leave.getLeaveDays());
            }

            // 删除待办任务
            todoTaskService.completeTodo(id, "leave");

            // 发送消息通知
            String noticeContent = String.format("您的请假申请已通过审批。审批人：%s，审批时间：%s",
                approver.getNickName(), DateUtils.getTime());
            SysUserNotice notice = new SysUserNotice();
            notice.setUserId(leave.getEmployeeId());
            notice.setTitle("请假申请审批通知");
            notice.setContent(noticeContent);
            notice.setType("2");
            notice.setStatus("0");
            userNoticeService.insertUserNotice(notice);

            // 获取通知ID用于推送跳转
            Long noticeId = notice.getNoticeId();

            // 发送推送通知
            try {
                pushNotificationService.sendApprovalResultPush(leave.getEmployeeId(), "通过", "leave", noticeId, id);
            } catch (Exception e) {
                log.error("[推送通知] 发送失败", e);
            }
        }

        return result;
    }

    /**
     * 请假审批通过后，为请假日期范围内的每个工作日生成考勤记录(status=5)
     */
    private void generateLeaveAttendanceRecords(LeaveApplication leave)
    {
        SysUser employee = userService.selectUserById(leave.getEmployeeId());
        LocalDate startDate = leave.getStartTime().toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        LocalDate endDate = leave.getEndTime().toInstant().atZone(ZoneId.systemDefault()).toLocalDate();

        int startPeriod = normalizePeriod(leave.getStartPeriod(), PERIOD_FULL_DAY);
        int endPeriod = normalizePeriod(leave.getEndPeriod(), PERIOD_FULL_DAY);
        for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1))
        {
            Date clockTime = Date.from(date.atStartOfDay(ZoneId.systemDefault()).toInstant());
            String dateStr = date.toString();
            List<Long> clockTypes = getLeaveClockTypes(date.equals(startDate), date.equals(endDate), startPeriod, endPeriod);
            for (Long clockType : clockTypes) {
                if (attendanceRecordMapper.selectRecordByEmployeeDateAndClockType(employee.getUserId(), clockType, dateStr) == null) {
                    createLeaveAttendanceRecord(employee, clockType, clockTime, leave.getIsPaid());
                }
            }
        }
    }

    /**
     * 创建请假考勤记录
     * 带薪年假status=0（正常），其他请假status=5（请假）
     */
    private void createLeaveAttendanceRecord(SysUser employee, Long clockType, Date clockTime, Long isPaid)
    {
        AttendanceRecord record = new AttendanceRecord();
        record.setEmployeeId(employee.getUserId());
        record.setEmployeeName(employee.getNickName());
        if (employee.getDept() != null) {
            record.setDeptId(employee.getDept().getDeptId());
            record.setDeptName(employee.getDept().getDeptName());
        }
        record.setClockType(clockType);
        record.setClockTime(clockTime);
        record.setAttendanceType(3L);
        record.setStatus(isPaid != null && isPaid == 1L ? 0L : 5L);
        record.setIsFieldWork(0L);
        record.setCreateTime(new Date());
        attendanceRecordMapper.insertAttendanceRecord(record);
    }

    /**
     * 审批拒绝请假申请
     *
     * @param id 请假申请主键
     * @param approverId 审批人ID
     * @param rejectReason 拒绝原因
     * @return 结果
     */
    @Override
    public int rejectLeaveApplication(Long id, Long approverId, String rejectReason)
    {
        LeaveApplication leave = leaveApplicationMapper.selectLeaveApplicationById(id);
        if (leave == null) {
            throw new ServiceException("请假申请不存在");
        }

        SysUser approver = userService.selectUserById(approverId);
        if (!hasLeaveApprovalPermission(leave, approver)) {
            throw new ServiceException("无权限审批此请假申请");
        }

        int result = leaveApplicationMapper.rejectLeaveApplication(id, approverId, DateUtils.getNowDate(), rejectReason);

        if (result > 0) {
            // 删除待办任务
            todoTaskService.completeTodo(id, "leave");

            // 发送消息通知
            SysUserNotice notice = new SysUserNotice();
            notice.setUserId(leave.getEmployeeId());
            notice.setTitle("请假申请审批通知");
            notice.setContent(String.format("您的请假申请已被拒绝。审批人：%s，拒绝原因：%s，审批时间：%s",
                approver.getNickName(), rejectReason, DateUtils.getTime()));
            notice.setType("2");
            notice.setStatus("0");
            userNoticeService.insertUserNotice(notice);

            // 获取通知ID用于推送跳转
            Long noticeId = notice.getNoticeId();

            // 发送推送通知
            try {
                pushNotificationService.sendApprovalResultPush(leave.getEmployeeId(), "拒绝", "leave", noticeId, id);
            } catch (Exception e) {
                log.error("[推送通知] 发送失败", e);
            }
        }

        return result;
    }

    /**
     * 撤销请假申请
     *
     * @param id 请假申请主键
     * @return 结果
     */
    @Override
    public int cancelLeaveApplication(Long id)
    {
        LeaveApplication leave = leaveApplicationMapper.selectLeaveApplicationById(id);
        if (leave != null && leave.getStatus() == 1L && leave.getLeaveType() != null && leave.getLeaveType() == 3L) {
            int year = leave.getStartTime().toInstant().atZone(ZoneId.systemDefault()).toLocalDate().getYear();
            annualLeaveQuotaService.restoreQuota(leave.getEmployeeId(), year, leave.getLeaveDays());
        }
        return leaveApplicationMapper.cancelLeaveApplication(id);
    }

    /**
     * 请假审批规则：<3天行政部审批，>=3天总经理审批；超级管理员保留审批权限。
     */
    private boolean hasLeaveApprovalPermission(LeaveApplication leave, SysUser approver)
    {
        if (leave == null || leave.getLeaveDays() == null || approver == null || approver.getRoles() == null) {
            return false;
        }
        boolean requiresGeneralManager = requiresGeneralManagerApproval(leave);
        return approver.getRoles().stream().anyMatch(role -> {
            String roleKey = role.getRoleKey();
            if ("admin".equals(roleKey)) {
                return true;
            }
            if (requiresGeneralManager) {
                return "general_manager".equals(roleKey);
            }
            return "admin_manager".equals(roleKey);
        });
    }

    private void fillApprovalRoute(LeaveApplication leave)
    {
        if (leave != null) {
            leave.setNeedGeneralManagerApproval(requiresGeneralManagerApproval(leave));
        }
    }

    private boolean requiresGeneralManagerApproval(LeaveApplication leave)
    {
        if (leave == null) {
            return false;
        }
        boolean longLeave = leave.getLeaveDays() != null
            && leave.getLeaveDays().compareTo(new BigDecimal("3")) >= 0;
        return longLeave || submittedAtOrAfterDeadline(leave.getApplyTime());
    }

    private boolean submittedAtOrAfterDeadline(Date submitTime)
    {
        if (submitTime == null) {
            return false;
        }
        LocalTime submitLocalTime = submitTime.toInstant()
            .atZone(ZoneId.systemDefault())
            .toLocalTime();
        return !submitLocalTime.isBefore(LocalTime.of(17, 30));
    }

    /**
     * 根据开始/结束日期和时段计算请假天数。
     * startPeriod/endPeriod: 1=上午(0.5天), 2=下午(0.5天), 3=全天(1天)
     */
    private BigDecimal calculateLeaveDays(java.util.Date startDate, java.util.Date endDate,
        Integer startPeriod, Integer endPeriod)
    {
        if (startDate == null || endDate == null) {
            return BigDecimal.ZERO;
        }
        LocalDate start = startDate.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        LocalDate end = endDate.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        if (end.isBefore(start)) {
            throw new ServiceException("请假结束时间不能早于开始时间");
        }
        int sp = normalizePeriod(startPeriod, PERIOD_FULL_DAY);
        int ep = normalizePeriod(endPeriod, PERIOD_FULL_DAY);
        if (start.equals(end)) {
            double dayValue = sp == ep ? periodValue(sp) : Math.min(periodValue(sp) + periodValue(ep), 1.0);
            return BigDecimal.valueOf(dayValue);
        }
        double days = periodValue(sp) + periodValue(ep);
        for (LocalDate date = start.plusDays(1); date.isBefore(end); date = date.plusDays(1)) {
            days += 1.0;
        }
        return BigDecimal.valueOf(days);
    }

    private void normalizeLeavePeriods(LeaveApplication leaveApplication)
    {
        leaveApplication.setStartPeriod(normalizePeriod(leaveApplication.getStartPeriod(), PERIOD_FULL_DAY));
        leaveApplication.setEndPeriod(normalizePeriod(leaveApplication.getEndPeriod(), PERIOD_FULL_DAY));
    }

    private int normalizePeriod(Integer period, Integer fallback)
    {
        int value = period != null ? period : (fallback != null ? fallback : PERIOD_FULL_DAY);
        return value == PERIOD_AM || value == PERIOD_PM || value == PERIOD_FULL_DAY ? value : PERIOD_FULL_DAY;
    }

    private double periodValue(int period)
    {
        return period == PERIOD_FULL_DAY ? 1.0 : 0.5;
    }

    private List<Long> getLeaveClockTypes(boolean isFirst, boolean isLast, int startPeriod, int endPeriod)
    {
        List<Long> clockTypes = new ArrayList<>();
        if (isFirst && isLast) {
            addClockTypesByPeriod(clockTypes, startPeriod);
            if (startPeriod != endPeriod) {
                addClockTypesByPeriod(clockTypes, endPeriod);
            }
            return clockTypes;
        }
        if (isFirst) {
            addClockTypesByPeriod(clockTypes, startPeriod);
            return clockTypes;
        }
        if (isLast) {
            addClockTypesByPeriod(clockTypes, endPeriod);
            return clockTypes;
        }
        clockTypes.add(1L);
        clockTypes.add(2L);
        return clockTypes;
    }

    private void addClockTypesByPeriod(List<Long> clockTypes, int period)
    {
        if (period == PERIOD_AM) {
            clockTypes.add(1L);
        } else if (period == PERIOD_PM) {
            clockTypes.add(2L);
        } else {
            clockTypes.add(1L);
            clockTypes.add(2L);
        }
    }

    @Override
    public List<java.util.Date> selectHolidaysByYear(Long year)
    {
        return leaveApplicationMapper.selectHolidaysByYear(year);
    }

    /**
     * 为审批人创建待办任务
     */
    private void createApprovalTodos(LeaveApplication leave)
    {
        // 查询所有具有审批权限的用户（超级管理员、总经理、行政部）
        List<SysUser> approvers = userService.selectUserList(new SysUser());
        boolean routeToGeneralManager = requiresGeneralManagerApproval(leave);
        for (SysUser user : approvers) {
            boolean hasApprovalRole = hasRouteRole(user, routeToGeneralManager);

            if (hasApprovalRole) {
                String title = String.format("%s提交了请假申请", leave.getEmployeeName());
                String content = String.format("请假时间：%s 至 %s，请假天数：%s天",
                    DateUtils.parseDateToStr("yyyy-MM-dd", leave.getStartTime()),
                    DateUtils.parseDateToStr("yyyy-MM-dd", leave.getEndTime()),
                    leave.getLeaveDays());
                todoTaskService.createApprovalTodo(user.getUserId(), user.getNickName(),
                    "leave", leave.getId(), title, content);

                // 发送推送通知
                try {
                    pushNotificationService.sendApprovalPush(user.getUserId(), leave.getEmployeeName(), "leave");
                } catch (Exception e) {
                    log.error("[推送通知] 发送失败", e);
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

    private boolean shouldRouteToRole(String roleKey, boolean routeToGeneralManager)
    {
        return routeToGeneralManager
            ? "general_manager".equals(roleKey)
            : "admin_manager".equals(roleKey);
    }

    /**
     * 检查员工当前是否在请假/调休期间
     */
    @Override
    public boolean isEmployeeOnLeave(Long employeeId)
    {
        Date now = new Date();

        LeaveApplication query = new LeaveApplication();
        query.setEmployeeId(employeeId);
        query.setStatus(1L); // 已审批通过
        List<LeaveApplication> leaves = leaveApplicationMapper.selectLeaveApplicationList(query);

        LocalDate today = now.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        LocalTime currentTime = AttendanceUtils.toMinute(
            now.toInstant().atZone(ZoneId.systemDefault()).toLocalTime());
        LocalTime morningEnd = parseConfigTime("am_end_time", "11:30:00");
        LocalTime afternoonStart = parseConfigTime("pm_start_time", "13:30:00");

        for (LeaveApplication leave : leaves) {
            if (leave.getStartTime() != null && leave.getEndTime() != null) {
                LocalDate start = leave.getStartTime().toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
                LocalDate end = leave.getEndTime().toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
                int sp = normalizePeriod(leave.getStartPeriod(), PERIOD_FULL_DAY);
                int ep = normalizePeriod(leave.getEndPeriod(), PERIOD_FULL_DAY);
                if (!today.isBefore(start) && !today.isAfter(end)
                    && isInLeaveSegment(today, currentTime, start, end, sp, ep, morningEnd, afternoonStart)) {
                    return true;
                }
            }
        }

        List<DayOffRequest> dayOffs = dayOffRequestMapper.selectApprovedDayOffByEmployeeAndRange(employeeId, now, now, null);
        if (dayOffs == null || dayOffs.isEmpty()) {
            return false;
        }

        for (DayOffRequest dayOff : dayOffs) {
            if (dayOff.getDayOffDate() == null) {
                continue;
            }
            LocalDate start = dayOff.getDayOffDate().toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
            LocalDate end = (dayOff.getDayOffEndDate() != null ? dayOff.getDayOffEndDate() : dayOff.getDayOffDate())
                .toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
            if (today.isBefore(start) || today.isAfter(end)) {
                continue;
            }
            int sp = dayOff.getStartPeriod() != null ? dayOff.getStartPeriod() : 3;
            int ep = dayOff.getEndPeriod() != null ? dayOff.getEndPeriod() : sp;
            if (isInDayOffSegment(today, currentTime, start, end, sp, ep, morningEnd, afternoonStart)) {
                return true;
            }
        }

        return false;
    }

    private boolean isInLeaveSegment(LocalDate today, LocalTime nowTime, LocalDate start, LocalDate end,
        int sp, int ep, LocalTime morningEnd, LocalTime afternoonStart)
    {
        return isInDayOffSegment(today, nowTime, start, end, sp, ep, morningEnd, afternoonStart);
    }

    private boolean isInDayOffSegment(LocalDate today, LocalTime nowTime, LocalDate start, LocalDate end,
        int sp, int ep, LocalTime morningEnd, LocalTime afternoonStart)
    {
        boolean isFirst = today.equals(start);
        boolean isLast = today.equals(end);

        if (isFirst && isLast) {
            return periodCoversCurrentTime(sp, nowTime, morningEnd, afternoonStart)
                || periodCoversCurrentTime(ep, nowTime, morningEnd, afternoonStart);
        }

        if (isFirst) {
            return periodCoversCurrentTime(sp, nowTime, morningEnd, afternoonStart);
        }
        if (isLast) {
            return periodCoversCurrentTime(ep, nowTime, morningEnd, afternoonStart);
        }
        return true;
    }

    private boolean periodCoversCurrentTime(int period, LocalTime nowTime, LocalTime morningEnd, LocalTime afternoonStart)
    {
        return period == 3
            || (period == 1 && !nowTime.isAfter(morningEnd))
            || (period == 2 && !nowTime.isBefore(afternoonStart));
    }

    private LocalTime parseConfigTime(String key, String fallback)
    {
        String timeStr = attendanceConfigMapper.selectConfigValueByKey(key);
        if (timeStr == null || timeStr.trim().isEmpty()) {
            timeStr = fallback;
        } else {
            timeStr = timeStr.trim().replaceAll("^\"|\"$", "");
        }
        if (timeStr.length() == 5) {
            timeStr = timeStr + ":00";
        }
        return LocalTime.parse(timeStr);
    }

    /**
     * 校验请假日期是否与已有请假/调休重叠
     * @param employeeId 员工ID
     * @param startTime 请假开始时间
     * @param endTime 请假结束时间
     * @param excludeId 排除的申请ID（修改时传入当前申请ID）
     * @throws ServiceException 如果日期重叠
     */
    private void validateLeaveDateOverlap(Long employeeId, Date startTime, Date endTime, Long excludeId) {
        // 1. 检查是否与已有请假重叠
        List<LeaveApplication> existingLeaves = leaveApplicationMapper.selectLeaveByEmployeeAndRange(
            employeeId, startTime, endTime, excludeId);

        if (!existingLeaves.isEmpty()) {
            LeaveApplication conflict = existingLeaves.get(0);
            String conflictRange = DateUtils.parseDateToStr("yyyy-MM-dd", conflict.getStartTime())
                + " 至 " + DateUtils.parseDateToStr("yyyy-MM-dd", conflict.getEndTime());
            throw new ServiceException("请假日期冲突：您在" + conflictRange + " 已有请假申请（状态："
                + getStatusText(conflict.getStatus()) + "）。");
        }

        // 2. 检查是否与已有调休重叠
        List<DayOffRequest> existingDayOffs = dayOffRequestMapper.selectApprovedDayOffByEmployeeAndRange(
            employeeId, startTime, endTime, null);

        if (!existingDayOffs.isEmpty()) {
            DayOffRequest conflict = existingDayOffs.get(0);
            String conflictRange = DateUtils.parseDateToStr("yyyy-MM-dd", conflict.getDayOffDate())
                + " 至 " + DateUtils.parseDateToStr("yyyy-MM-dd", conflict.getDayOffEndDate());
            throw new ServiceException("请假日期冲突：您在" + conflictRange + " 已有调休申请（状态："
                + getStatusText(conflict.getStatus()) + "）。");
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

    /**
     * 获取员工已占用的日期列表（待审批+已审批的请假和调休）
     * 在服务端做日期展开，避免前端时间格式问题，结果直接用于日历组件禁用
     */
    @Override
    public List<String> getOccupiedDates(Long employeeId, Long excludeLeaveId) {
        Set<String> dates = new HashSet<>();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd");

        // 1. 查询该员工待审批(0)和已审批通过(1)的请假记录
        LeaveApplication leaveQuery = new LeaveApplication();
        leaveQuery.setEmployeeId(employeeId);
        leaveQuery.setStatus(0L);
        List<LeaveApplication> pendingLeaves = leaveApplicationMapper.selectLeaveApplicationList(leaveQuery);
        leaveQuery.setStatus(1L);
        List<LeaveApplication> approvedLeaves = leaveApplicationMapper.selectLeaveApplicationList(leaveQuery);

        for (LeaveApplication leave : pendingLeaves) {
            if (excludeLeaveId != null && excludeLeaveId.equals(leave.getId())) continue;
            expandDateRange(leave.getStartTime(), leave.getEndTime(), dates, fmt);
        }
        for (LeaveApplication leave : approvedLeaves) {
            if (excludeLeaveId != null && excludeLeaveId.equals(leave.getId())) continue;
            expandDateRange(leave.getStartTime(), leave.getEndTime(), dates, fmt);
        }

        // 2. 查询该员工待审批(0)和已审批通过(1)的调休记录
        DayOffRequest dayOffQuery = new DayOffRequest();
        dayOffQuery.setEmployeeId(employeeId);
        dayOffQuery.setStatus(0);
        List<DayOffRequest> pendingDayOffs = dayOffRequestMapper.selectDayOffRequestList(dayOffQuery);
        dayOffQuery.setStatus(1);
        List<DayOffRequest> approvedDayOffs = dayOffRequestMapper.selectDayOffRequestList(dayOffQuery);

        for (DayOffRequest dayOff : pendingDayOffs) {
            expandDateRange(dayOff.getDayOffDate(), dayOff.getDayOffEndDate() != null ? dayOff.getDayOffEndDate() : dayOff.getDayOffDate(), dates, fmt);
        }
        for (DayOffRequest dayOff : approvedDayOffs) {
            expandDateRange(dayOff.getDayOffDate(), dayOff.getDayOffEndDate() != null ? dayOff.getDayOffEndDate() : dayOff.getDayOffDate(), dates, fmt);
        }

        return new ArrayList<>(dates);
    }

    /**
     * 将日期区间展开为逐日列表，添加到 dates 集合
     */
    private void expandDateRange(Date start, Date end, Set<String> dates, DateTimeFormatter fmt) {
        if (start == null) return;
        Date endDate = end != null ? end : start;
        LocalDate startLocal = start.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        LocalDate endLocal = endDate.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        for (LocalDate d = startLocal; !d.isAfter(endLocal); d = d.plusDays(1)) {
            dates.add(d.format(fmt));
        }
    }
}
