package com.ruoyi.system.service.impl;

import java.math.BigDecimal;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.system.domain.AttendanceRecord;
import com.ruoyi.system.domain.DayOffRequest;
import com.ruoyi.system.mapper.AttendanceRecordMapper;
import com.ruoyi.system.mapper.DayOffRequestMapper;
import com.ruoyi.system.domain.SysUserNotice;
import com.ruoyi.system.service.IDayOffRequestService;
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
    @Autowired
    private DayOffRequestMapper dayOffRequestMapper;

    @Autowired
    private AttendanceRecordMapper attendanceRecordMapper;

    @Autowired
    private ISysUserNoticeService userNoticeService;

    @Autowired
    private ITodoTaskService todoTaskService;

    @Autowired
    private ISysUserService userService;

    @Override
    public DayOffRequest selectDayOffRequestById(Long id)
    {
        return dayOffRequestMapper.selectDayOffRequestById(id);
    }

    @Override
    public List<DayOffRequest> selectDayOffRequestList(DayOffRequest dayOffRequest)
    {
        return dayOffRequestMapper.selectDayOffRequestList(dayOffRequest);
    }

    @Override
    public int insertDayOffRequest(DayOffRequest dayOffRequest)
    {
        calcDayOffDays(dayOffRequest);

        // 检查部门出勤人数
        validateDepartmentAttendance(dayOffRequest);

        dayOffRequest.setCreateBy(SecurityUtils.getUsername());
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
        calcDayOffDays(dayOffRequest);
        dayOffRequest.setApplyType(2);
        dayOffRequest.setStatus(1);
        dayOffRequest.setApproverId(SecurityUtils.getUserId());
        dayOffRequest.setApproverName(SecurityUtils.getLoginUser().getUser().getNickName());
        dayOffRequest.setApproveTime(new Date());
        dayOffRequest.setCreateBy(SecurityUtils.getUsername());
        int rows = dayOffRequestMapper.insertDayOffRequest(dayOffRequest);

        // 自动生成考勤记录
        generateDayOffAttendanceRecord(dayOffRequest);
        return rows;
    }

    /**
     * 根据开始/结束日期和时段自动计算dayOffDays
     */
    private void calcDayOffDays(DayOffRequest req)
    {
        if (req.getDayOffDate() == null || req.getDayOffEndDate() == null) return;
        long diffMs = req.getDayOffEndDate().getTime() - req.getDayOffDate().getTime();
        int totalDays = (int)(diffMs / (1000 * 60 * 60 * 24)) + 1;
        double days = totalDays;
        if (req.getStartPeriod() != null && req.getStartPeriod() == 2) days -= 0.5;
        if (req.getEndPeriod() != null && req.getEndPeriod() == 2) days -= 0.5;
        req.setDayOffDays(new BigDecimal(String.valueOf(days)));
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
        int sp = request.getStartPeriod() != null ? request.getStartPeriod() : 1;
        int ep = request.getEndPeriod() != null ? request.getEndPeriod() : 1;

        Calendar cal = Calendar.getInstance();
        cal.setTime(request.getDayOffDate());
        Calendar endCal = Calendar.getInstance();
        endCal.setTime(endDate);

        while (!cal.after(endCal))
        {
            boolean isFirst = isSameDay(cal, request.getDayOffDate());
            boolean isLast = isSameDay(cal, endDate);
            String remark = getDayRemark(isFirst, isLast, sp, ep);
            insertDayOffRecord(request, cal.getTime(), remark);
            cal.add(Calendar.DAY_OF_MONTH, 1);
        }
    }

    private String getDayRemark(boolean isFirst, boolean isLast, int sp, int ep)
    {
        if (isFirst && sp == 2) return "调休半天（下午）";
        if (isLast && ep == 2) return "调休半天（上午）";
        return "调休全天";
    }

    private boolean isSameDay(Calendar cal, Date date)
    {
        Calendar c2 = Calendar.getInstance();
        c2.setTime(date);
        return cal.get(Calendar.YEAR) == c2.get(Calendar.YEAR)
            && cal.get(Calendar.DAY_OF_YEAR) == c2.get(Calendar.DAY_OF_YEAR);
    }

    private void insertDayOffRecord(DayOffRequest request, Date clockTime, String remark)
    {
        AttendanceRecord record = new AttendanceRecord();
        record.setEmployeeId(request.getEmployeeId());
        record.setEmployeeName(request.getEmployeeName());
        record.setDeptId(request.getDeptId());
        record.setDeptName(request.getDeptName());
        record.setClockType(1L);
        record.setAttendanceType(3L);
        record.setClockTime(clockTime);
        record.setIsFieldWork(0L);
        record.setStatus(6L);
        record.setRemark(remark);
        attendanceRecordMapper.insertAttendanceRecord(record);
    }

    /**
     * 为审批人创建待办任务
     */
    private void createApprovalTodos(DayOffRequest request)
    {
        List<SysUser> approvers = userService.selectUserList(new SysUser());
        for (SysUser user : approvers) {
            boolean hasApprovalRole = user.getRoles().stream()
                .anyMatch(role -> "admin".equals(role.getRoleKey())
                    || "general_manager".equals(role.getRoleKey())
                    || "admin_manager".equals(role.getRoleKey()));

            if (hasApprovalRole) {
                String title = String.format("%s提交了调休申请", request.getEmployeeName());
                String content = String.format("调休时间：%s 至 %s，调休天数：%s天",
                    DateUtils.parseDateToStr("yyyy-MM-dd", request.getDayOffDate()),
                    DateUtils.parseDateToStr("yyyy-MM-dd", request.getDayOffEndDate()),
                    request.getDayOffDays());
                todoTaskService.createApprovalTodo(user.getUserId(), user.getNickName(),
                    "dayoff", request.getId(), title, content);
            }
        }
    }
}
