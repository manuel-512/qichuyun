package com.ruoyi.system.mapper;

import java.util.Date;
import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.LeaveApplication;

/**
 * 请假申请Mapper接口
 * 
 * @author 伊甸
 * @date 2026-02-20
 */
public interface LeaveApplicationMapper 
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
     * 删除请假申请
     * 
     * @param id 请假申请主键
     * @return 结果
     */
    public int deleteLeaveApplicationById(Long id);

    /**
     * 批量删除请假申请
     *
     * @param ids 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteLeaveApplicationByIds(Long[] ids);

    /**
     * 审批通过请假申请
     *
     * @param id 请假申请主键
     * @param approverId 审批人ID
     * @param approveTime 审批时间
     * @param approvalComment 审批意见
     * @return 结果
     */
    public int approveLeaveApplication(Long id, Long approverId, Date approveTime, String approvalComment);

    /**
     * 审批拒绝请假申请
     *
     * @param id 请假申请主键
     * @param approverId 审批人ID
     * @param approveTime 审批时间
     * @param rejectReason 拒绝原因
     * @return 结果
     */
    public int rejectLeaveApplication(Long id, Long approverId, Date approveTime, String rejectReason);

    /**
     * 撤销请假申请
     *
     * @param id 请假申请主键
     * @return 结果
     */
    public int cancelLeaveApplication(Long id);

    /**
     * 统计日期范围内的法定节假日天数
     *
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @return 节假日天数
     */
    public int countHolidaysBetweenDates(Date startDate, Date endDate);

    /**
     * 获取指定年份的法定节假日列表
     *
     * @param year 年份
     * @return 节假日日期列表
     */
    public List<Date> selectHolidaysByYear(Long year);

    /**
     * 查询员工在指定日期是否有已审批通过的请假
     */
    public int countApprovedLeaveByEmployeeAndDate(Long employeeId, String dateStr);

    public List<LeaveApplication> selectApprovedLeaveByEmployeeAndDate(Long employeeId, String dateStr);

    /**
     * 判断指定日期是否为法定节假日（非工作日）
     */
    public int isLegalHoliday(String dateStr);

    /**
     * 查询员工在指定时间范围内已批准或待审批的请假申请
     * @param employeeId 员工ID
     * @param startDate 开始日期
     * @param endDate 结束日期
     * @param excludeId 排除的申请ID（修改时使用）
     * @return 请假申请列表
     */
    public List<LeaveApplication> selectLeaveByEmployeeAndRange(
        @Param("employeeId") Long employeeId,
        @Param("startDate") Date startDate,
        @Param("endDate") Date endDate,
        @Param("excludeId") Long excludeId
    );
}

