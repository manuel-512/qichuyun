package com.ruoyi.system.service.impl;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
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
import com.ruoyi.system.service.ILeaveApplicationService;
import com.ruoyi.system.service.IPushNotificationService;
import com.ruoyi.system.service.ISysUserService;
import com.ruoyi.system.service.ISysUserNoticeService;
import com.ruoyi.system.service.ITodoTaskService;

/**
 * 请假申请Service业务层处�?
 * 
 * @author 伊甸
 * @date 2026-02-20
 */
@Service
public class LeaveApplicationServiceImpl implements ILeaveApplicationService
{
    private static final Logger log = LoggerFactory.getLogger(LeaveApplicationServiceImpl.class);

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

    /**
     * 查询请假申请
     * 
     * @param id 请假申请主键
     * @return 请假申请
     */
    @Override
    public LeaveApplication selectLeaveApplicationById(Long id)
    {
        return leaveApplicationMapper.selectLeaveApplicationById(id);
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

        // 检查是否有全局查看权限（超级管理员、总经理、行政部�?
        boolean hasGlobalView = currentUser.getRoles().stream()
            .anyMatch(role -> "admin".equals(role.getRoleKey())
                || "general_manager".equals(role.getRoleKey())
                || "admin_manager".equals(role.getRoleKey())
                || "admin_staff".equals(role.getRoleKey()));

        // 如果没有全局查看权限，只能查看自己的申请
        if (!hasGlobalView) {
            leaveApplication.setEmployeeId(currentUser.getUserId());
        }

        return leaveApplicationMapper.selectLeaveApplicationList(leaveApplication);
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
        boolean isGeneralManager = user.getRoles().stream()
            .anyMatch(role -> "general_manager".equals(role.getRoleKey()));
        if (isGeneralManager) {
            throw new ServiceException("总经理无需申请请假");
        }

        // 检查是否超过申请时间限�?
        boolean isOverdue = isLeaveApplicationOverdue(leaveApplication.getStartTime());

        // 自动计算请假天数（排除法定节假日�?
        int totalDays = calculateDaysBetween(leaveApplication.getStartTime(), leaveApplication.getEndTime());
        leaveApplication.setLeaveDays(new BigDecimal(totalDays));

        // 校验日期是否与已有请�?调休重叠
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

        leaveApplication.setEmployeeName(user.getNickName());
        leaveApplication.setDeptId(user.getDeptId());
        if (user.getDept() != null) {
            leaveApplication.setDeptName(user.getDept().getDeptName());
        }
        leaveApplication.setApplyTime(DateUtils.getNowDate());
        leaveApplication.setStatus(0L);

        // 统一为单级审批，始终�?开始，由审批人权限控制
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
        // 如果修改了日期，需要重新校�?
        if (leaveApplication.getStartTime() != null && leaveApplication.getEndTime() != null) {
            LeaveApplication existing = leaveApplicationMapper.selectLeaveApplicationById(leaveApplication.getId());
            if (existing != null) {
                validateLeaveDateOverlap(existing.getEmployeeId(),
                    leaveApplication.getStartTime(),
                    leaveApplication.getEndTime(),
                    leaveApplication.getId());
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
        int leaveDays = leave.getLeaveDays().intValue();

        // 统一为单级审批：�?天行政部可批�?3天仅总经理可�?
        boolean hasPermission = false;
        if (leaveDays <= 3) {
            // �?天：行政部可审批
            hasPermission = approver.getRoles().stream().anyMatch(role ->
                "admin".equals(role.getRoleKey())
                || "admin_manager".equals(role.getRoleKey())
                || "admin_staff".equals(role.getRoleKey()));
        } else {
            // >3天：仅总经理可审批
            hasPermission = approver.getRoles().stream().anyMatch(role ->
                "admin".equals(role.getRoleKey())
                || "general_manager".equals(role.getRoleKey()));
        }

        if (!hasPermission) {
            throw new ServiceException("无权限审批此请假申请");
        }

        // 单级审批：直接通过，生成考勤记录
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

            // 获取通知ID用于推送跳�?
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

        for (LocalDate date = startDate; !date.isAfter(endDate); date = date.plusDays(1))
        {
            if (com.ruoyi.common.utils.AttendanceUtils.isWeekend(date)) continue;
            Date clockTime = Date.from(date.atStartOfDay(ZoneId.systemDefault()).toInstant());
            String dateStr = date.toString();
            if (attendanceRecordMapper.selectRecordByEmployeeDateAndClockType(employee.getUserId(), 1L, dateStr) == null)
                createLeaveAttendanceRecord(employee, 1L, clockTime, leave.getIsPaid());
            if (attendanceRecordMapper.selectRecordByEmployeeDateAndClockType(employee.getUserId(), 2L, dateStr) == null)
                createLeaveAttendanceRecord(employee, 2L, clockTime, leave.getIsPaid());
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
        Integer approvalLevel = leave.getApprovalLevel();

        boolean hasPermission = false;
        if (approvalLevel == 0) {
            hasPermission = approver.getRoles().stream().anyMatch(role -> "admin_manager".equals(role.getRoleKey()));
        } else if (approvalLevel == 1) {
            hasPermission = approver.getRoles().stream().anyMatch(role -> "general_manager".equals(role.getRoleKey()));
        }

        if (!hasPermission) {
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

            // 获取通知ID用于推送跳�?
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
     * 判断请假申请是否超过时间限制
     * 规则：必须在请假开始日期前一天的17:30前申�?
     *
     * @param startTime 请假开始时�?
     * @return true=超过时间限制，需要总经理特批；false=在时间限制内
     */
    private boolean isLeaveApplicationOverdue(java.util.Date startTime)
    {
        if (startTime == null) {
            throw new ServiceException("请假开始时间不能为空");
        }

        LocalDateTime now = LocalDateTime.now();
        LocalDate startDate = new java.sql.Date(startTime.getTime()).toLocalDate();

        // 计算请假开始日期前一天的17:30截止时间
        LocalDateTime deadline = startDate.minusDays(1).atTime(17, 30);

        // 返回是否超过截止时间
        return now.isAfter(deadline);
    }

    /**
     * 计算两个日期之间的天数（包括开始和结束日期�?
     */
    private int calculateDaysBetween(java.util.Date startDate, java.util.Date endDate)
    {
        LocalDate start = new java.sql.Date(startDate.getTime()).toLocalDate();
        LocalDate end = new java.sql.Date(endDate.getTime()).toLocalDate();
        return (int) java.time.temporal.ChronoUnit.DAYS.between(start, end) + 1;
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
        // 查询所有具有审批权限的用户（超级管理员、总经理、行政部�?
        List<SysUser> approvers = userService.selectUserList(new SysUser());
        for (SysUser user : approvers) {
            boolean hasApprovalRole = user.getRoles().stream()
                .anyMatch(role -> "admin".equals(role.getRoleKey())
                    || "general_manager".equals(role.getRoleKey())
                    || "admin_manager".equals(role.getRoleKey())
                    || "admin_staff".equals(role.getRoleKey()));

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

        for (LeaveApplication leave : leaves) {
            if (leave.getStartTime() != null && leave.getEndTime() != null) {
                if (!now.before(leave.getStartTime()) && !now.after(leave.getEndTime())) {
                    return true;
                }
            }
        }

        List<DayOffRequest> dayOffs = dayOffRequestMapper.selectApprovedDayOffByEmployeeAndRange(employeeId, now, now, null);
        if (dayOffs == null || dayOffs.isEmpty()) {
            return false;
        }

        LocalDate today = now.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        LocalTime currentTime = now.toInstant().atZone(ZoneId.systemDefault()).toLocalTime();
        LocalTime morningEnd = parseConfigTime("am_end_time", "11:30:00");
        LocalTime afternoonStart = parseConfigTime("pm_start_time", "13:30:00");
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
            int sp = dayOff.getStartPeriod() != null ? dayOff.getStartPeriod() : 1;
            int ep = dayOff.getEndPeriod() != null ? dayOff.getEndPeriod() : 1;
            if (isInDayOffSegment(today, currentTime, start, end, sp, ep, morningEnd, afternoonStart)) {
                return true;
            }
        }

        return false;
    }

    private boolean isInDayOffSegment(LocalDate today, LocalTime nowTime, LocalDate start, LocalDate end,
        int sp, int ep, LocalTime morningEnd, LocalTime afternoonStart)
    {
        boolean isFirst = today.equals(start);
        boolean isLast = today.equals(end);

        if (isFirst && isLast) {
            if (sp == 2 && ep == 2) {
                return false;
            }
            if (sp == 2) {
                return !nowTime.isBefore(afternoonStart);
            }
            if (ep == 2) {
                return nowTime.isBefore(morningEnd) || nowTime.equals(morningEnd);
            }
            return true;
        }

        if (isFirst && sp == 2) {
            return !nowTime.isBefore(afternoonStart);
        }
        if (isLast && ep == 2) {
            return nowTime.isBefore(morningEnd) || nowTime.equals(morningEnd);
        }
        return true;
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
     * 校验请假日期是否与已有请�?调休重叠
     * @param employeeId 员工ID
     * @param startTime 请假开始时�?
     * @param endTime 请假结束时间
     * @param excludeId 排除的申请ID（修改时传入当前申请ID�?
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
     * 获取状态文�?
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
     * 获取状态文本（Long类型�?
     */
    private String getStatusText(Long status) {
        if (status == null) return "未知";
        return getStatusText(status.intValue());
    }

    /**
     * 获取员工已占用的日期列表（待审批+已审批的请假和调休）
     * 在服务端做日期展开，避免前端时�?格式问题，结果直接用于日历组件禁�?
     */
    @Override
    public List<String> getOccupiedDates(Long employeeId, Long excludeLeaveId) {
        Set<String> dates = new HashSet<>();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd");

        // 1. 查询该员工待审批(0)和已审批通过(1)的请假记�?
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

        // 2. 查询该员工待审批(0)和已审批通过(1)的调休记�?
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









