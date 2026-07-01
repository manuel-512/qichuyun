package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.system.domain.LeaveApplication;

/**
 * 请假申请Service接口
 * 
 * @author 伊甸
 * @date 2026-02-20
 */
public interface ILeaveApplicationService 
{
    /**
     * 查询请假申请
     * 
     * @param id 请假申请主键
     * @return 请假申请
     */
    public LeaveApplication selectLeaveApplicationById(Long id);

    /**
     * 查询请假申请列表
     * 
     * @param leaveApplication 请假申请
     * @return 请假申请集合
     */
    public List<LeaveApplication> selectLeaveApplicationList(LeaveApplication leaveApplication);

    /**
     * 新增请假申请
     * 
     * @param leaveApplication 请假申请
     * @return 结果
     */
    public int insertLeaveApplication(LeaveApplication leaveApplication);

    /**
     * 修改请假申请
     * 
     * @param leaveApplication 请假申请
     * @return 结果
     */
    public int updateLeaveApplication(LeaveApplication leaveApplication);

    /**
     * 批量删除请假申请
     * 
     * @param ids 需要删除的请假申请主键集合
     * @return 结果
     */
    public int deleteLeaveApplicationByIds(Long[] ids);

    /**
     * 删除请假申请信息
     *
     * @param id 请假申请主键
     * @return 结果
     */
    public int deleteLeaveApplicationById(Long id);

    /**
     * 审批通过请假申请
     *
     * @param id 请假申请主键
     * @param approverId 审批人ID
     * @param approvalComment 审批意见
     * @return 结果
     */
    public int approveLeaveApplication(Long id, Long approverId, String approvalComment);

    /**
     * 审批拒绝请假申请
     *
     * @param id 请假申请主键
     * @param approverId 审批人ID
     * @param rejectReason 拒绝原因
     * @return 结果
     */
    public int rejectLeaveApplication(Long id, Long approverId, String rejectReason);

    /**
     * 撤销请假申请
     *
     * @param id 请假申请主键
     * @return 结果
     */
    public int cancelLeaveApplication(Long id);

    /**
     * 获取指定年份的法定节假日列表
     *
     * @param year 年份
     * @return 节假日日期列表
     */
    public List<java.util.Date> selectHolidaysByYear(Long year);

    /**
     * 检查员工当前是否在请假/调休期间
     *
     * @param employeeId 员工ID
     * @return true=在请假/调休期间, false=不在
     */
    public boolean isEmployeeOnLeave(Long employeeId);

    /**
     * 获取员工已占用的日期列表（待审批+已审批的请假和调休）
     * 用于前端日历组件的日期禁用
     *
     * @param employeeId     员工ID
     * @param excludeLeaveId 排除的请假ID（修改请假时传入当前记录ID，避免自身日期被禁用）
     * @return 占用日期列表，格式为 yyyy-MM-dd 字符串
     */
    public List<String> getOccupiedDates(Long employeeId, Long excludeLeaveId);
}
