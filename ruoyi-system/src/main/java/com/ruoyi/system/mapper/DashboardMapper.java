package com.ruoyi.system.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Param;

/**
 * 仪表盘数据 Mapper
 */
public interface DashboardMapper
{
    /** 统计本月出勤天数（按employee_id） */
    double selectAttendanceDays(@Param("employeeId") Long employeeId, @Param("month") String month);

    /** 统计客户总数 - 全部 */
    int selectCustomerCountAll();

    /** 统计客户总数 - 按负责人 */
    int selectCustomerCountByOwner(@Param("ownerId") Long ownerId);

    /** 统计客户总数 - 按部门 */
    int selectCustomerCountByDept(@Param("deptId") Long deptId);

    /** 查询本月应发工资 */
    Double selectSalary(@Param("employeeId") Long employeeId, @Param("month") String month);

    /** 统计待审批数量 - 全部（排除自己） */
    int selectPendingCountAll(@Param("excludeUserId") Long excludeUserId,
                              @Param("hideGeneralManagerApproval") boolean hideGeneralManagerApproval);

    /** 统计待审批数量 - 按部门（排除自己） */
    int selectPendingCountByDept(@Param("deptId") Long deptId, @Param("excludeUserId") Long excludeUserId);

    /** 统计个人审批结果通知数量 */
    int selectMyNotifyCount(@Param("employeeId") Long employeeId);

    /** 查询待审批列表 - 全部（排除自己） */
    List<Map<String, Object>> selectPendingListAll(@Param("excludeUserId") Long excludeUserId,
                                                   @Param("hideGeneralManagerApproval") boolean hideGeneralManagerApproval);

    /** 查询待审批列表 - 按部门（排除自己） */
    List<Map<String, Object>> selectPendingListByDept(@Param("deptId") Long deptId, @Param("excludeUserId") Long excludeUserId);

    /** 查询个人审批结果通知列表 */
    List<Map<String, Object>> selectMyNotifyList(@Param("employeeId") Long employeeId);

    /** 统计本月客户数 - 全部 */
    int selectMonthlyCustomerCountAll(@Param("month") String month);

    /** 统计本月客户数 - 按负责人 */
    int selectMonthlyCustomerCountByOwner(@Param("ownerId") Long ownerId, @Param("month") String month);

    /** 统计本月客户数 - 按部门 */
    int selectMonthlyCustomerCountByDept(@Param("deptId") Long deptId, @Param("month") String month);

    /** 统计成交客户数 - 按负责人 */
    int selectDealCustomerCount(@Param("ownerId") Long ownerId);

    /** 统计成交客户数 - 全部 */
    int selectDealCustomerCountAll();

    /** 统计成交客户数 - 按部门 */
    int selectDealCustomerCountByDept(@Param("deptId") Long deptId);

    /** 统计成交客户总面积 - 按负责人 */
    Double selectDealCustomerArea(@Param("ownerId") Long ownerId);

    /** 统计成交客户总面积 - 全部 */
    Double selectDealCustomerAreaAll();

    /** 统计成交客户总面积 - 按部门 */
    Double selectDealCustomerAreaByDept(@Param("deptId") Long deptId);

    /** 标记请假申请已读 */
    void markLeaveRead(@Param("id") Long id, @Param("employeeId") Long employeeId);

    /** 标记补卡申请已读 */
    void markMakeupRead(@Param("id") Long id, @Param("employeeId") Long employeeId);

    /** 标记调休申请已读 */
    void markDayoffRead(@Param("id") Long id, @Param("employeeId") Long employeeId);

    /** 标记当前用户所有请假申请已读 */
    void markAllLeaveRead(@Param("employeeId") Long employeeId);

    /** 标记当前用户所有补卡申请已读 */
    void markAllMakeupRead(@Param("employeeId") Long employeeId);

    /** 标记当前用户所有调休申请已读 */
    void markAllDayoffRead(@Param("employeeId") Long employeeId);
}
