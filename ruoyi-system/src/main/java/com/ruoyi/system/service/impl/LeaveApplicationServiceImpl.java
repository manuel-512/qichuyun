package com.ruoyi.system.service.impl;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.AttendanceUtils;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.SecurityUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.system.mapper.AttendanceRecordMapper;
import com.ruoyi.system.mapper.LeaveApplicationMapper;
import com.ruoyi.system.domain.AttendanceRecord;
import com.ruoyi.system.domain.LeaveApplication;
import com.ruoyi.system.domain.SysUserNotice;
import com.ruoyi.system.service.IAnnualLeaveQuotaService;
import com.ruoyi.system.service.ILeaveApplicationService;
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
    @Autowired
    private LeaveApplicationMapper leaveApplicationMapper;

    @Autowired
    private AttendanceRecordMapper attendanceRecordMapper;

    @Autowired
    private ISysUserService userService;

    @Autowired
    private ISysUserNoticeService userNoticeService;

    @Autowired
    private ITodoTaskService todoTaskService;

    @Autowired
    private IAnnualLeaveQuotaService annualLeaveQuotaService;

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

        // 检查是否有全局查看权限（超级管理员、总经理、行政部）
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

        // 检查是否是总经理,总经理无需申请请假
        boolean isGeneralManager = user.getRoles().stream()
            .anyMatch(role -> "general_manager".equals(role.getRoleKey()));
        if (isGeneralManager) {
            throw new ServiceException("总经理无需申请请假");
        }

        // 检查是否超过申请时间限制
        boolean isOverdue = isLeaveApplicationOverdue(leaveApplication.getStartTime());

        // 自动计算请假天数（排除法定节假日）
        int totalDays = calculateDaysBetween(leaveApplication.getStartTime(), leaveApplication.getEndTime());
        int holidayDays = leaveApplicationMapper.countHolidaysBetweenDates(leaveApplication.getStartTime(), leaveApplication.getEndTime());
        int actualLeaveDays = totalDays - holidayDays;
        leaveApplication.setLeaveDays(new BigDecimal(actualLeaveDays));

        // 如果是年假，检查额度并设置带薪标识
        if (leaveApplication.getLeaveType() != null && leaveApplication.getLeaveType() == 3L) {
            int year = leaveApplication.getStartTime().toInstant().atZone(ZoneId.systemDefault()).toLocalDate().getYear();
            com.ruoyi.system.domain.AnnualLeaveQuota quota = annualLeaveQuotaService.getOrInitQuota(userId, user.getNickName(), year);
            if (quota.getRemainingDays().compareTo(leaveApplication.getLeaveDays()) < 0) {
                throw new ServiceException("年假余额不足，剩余" + quota.getRemainingDays() + "天");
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

        // 请假天数>=3天或超过申请时间限制，需要总经理审批
        leaveApplication.setApprovalLevel((actualLeaveDays >= 3 || isOverdue) ? 1 : 0);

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
        Integer approvalLevel = leave.getApprovalLevel();

        boolean hasPermission = false;
        String noticeContent = "";

        if (approvalLevel == 0) {
            hasPermission = approver.getRoles().stream().anyMatch(role ->
                "admin".equals(role.getRoleKey())
                || "admin_manager".equals(role.getRoleKey())
                || "admin_staff".equals(role.getRoleKey()));
            noticeContent = String.format("您的请假申请已通过部门主管审批，等待总经理审批。审批人：%s，审批时间：%s",
                approver.getNickName(), DateUtils.getTime());
        } else if (approvalLevel == 1) {
            hasPermission = approver.getRoles().stream().anyMatch(role ->
                "admin".equals(role.getRoleKey())
                || "general_manager".equals(role.getRoleKey())
                || "admin_manager".equals(role.getRoleKey())
                || "admin_staff".equals(role.getRoleKey()));
            noticeContent = String.format("您的请假申请已通过总经理审批。审批人：%s，审批时间：%s",
                approver.getNickName(), DateUtils.getTime());
        }

        if (!hasPermission) {
            throw new ServiceException("无权限审批此请假申请");
        }

        int result = leaveApplicationMapper.approveLeaveApplication(id, approverId, DateUtils.getNowDate(), approvalComment);

        if (result > 0) {
            // 总经理最终审批通过后，生成请假考勤记录(status=5)
            if (approvalLevel == 1) {
                generateLeaveAttendanceRecords(leave);

                // 如果是年假，扣减额度
                if (leave.getLeaveType() != null && leave.getLeaveType() == 3L) {
                    int year = leave.getStartTime().toInstant().atZone(ZoneId.systemDefault()).toLocalDate().getYear();
                    annualLeaveQuotaService.deductQuota(leave.getEmployeeId(), year, leave.getLeaveDays());
                }
            }

            // 删除待办任务
            todoTaskService.completeTodo(id, "leave");

            // 发送消息通知
            SysUserNotice notice = new SysUserNotice();
            notice.setUserId(leave.getEmployeeId());
            notice.setTitle("请假申请审批通知");
            notice.setContent(noticeContent);
            notice.setType("2");
            notice.setStatus("0");
            userNoticeService.insertUserNotice(notice);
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
            // 跳过周末
            if (AttendanceUtils.isWeekend(date)) {
                continue;
            }
            // 跳过法定节假日
            String dateStr = date.toString();
            int holidayCount = leaveApplicationMapper.isLegalHoliday(dateStr);
            if (holidayCount > 0) {
                continue;
            }

            // 为上班和下班各生成一条请假记录
            Date clockTime = Date.from(date.atStartOfDay(ZoneId.systemDefault()).toInstant());
            createLeaveAttendanceRecord(employee, 1L, clockTime, leave.getIsPaid());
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
     * 规则：必须在请假开始日期前一天的17:30前申请
     *
     * @param startTime 请假开始时间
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
     * 计算两个日期之间的天数（包括开始和结束日期）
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
        // 查询所有具有审批权限的用户（超级管理员、总经理、行政部）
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
            }
        }
    }

    /**
     * 检查员工当前是否在请假/调休期间
     */
    @Override
    public boolean isEmployeeOnLeave(Long employeeId)
    {
        LeaveApplication query = new LeaveApplication();
        query.setEmployeeId(employeeId);
        query.setStatus(1L); // 只查询已通过的请假
        List<LeaveApplication> leaves = leaveApplicationMapper.selectLeaveApplicationList(query);

        Date now = new Date();
        for (LeaveApplication leave : leaves) {
            if (leave.getStartTime() != null && leave.getEndTime() != null) {
                if (!now.before(leave.getStartTime()) && !now.after(leave.getEndTime())) {
                    return true;
                }
            }
        }
        return false;
    }
}
