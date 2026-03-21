package com.ruoyi.system.service;

import java.util.Date;
import java.util.Map;

/**
 * 考勤统计Service接口
 *
 * @author 伊甸
 * @date 2026-02-21
 */
public interface IAttendanceStatisticsService
{
    /**
     * 查询个人考勤统计
     *
     * @param employeeId 员工ID
     * @param month 月份(格式: yyyy-MM)
     * @return 考勤统计数据
     */
    public Map<String, Object> getPersonalStatistics(Long employeeId, String month);

    /**
     * 查询部门考勤统计
     *
     * @param deptId 部门ID
     * @param month 月份(格式: yyyy-MM)
     * @return 考勤统计数据列表
     */
    public Map<String, Object> getDepartmentStatistics(Long deptId, String month);

    /**
     * 查询全公司考勤统计
     *
     * @param month 月份(格式: yyyy-MM)
     * @return 考勤统计数据列表
     */
    public Map<String, Object> getCompanyStatistics(String month);

    /**
     * 查询考勤异常统计
     *
     * @param month 月份(格式: yyyy-MM)
     * @return 考勤异常统计数据
     */
    public Map<String, Object> getAbnormalStatistics(String month);

    /**
     * 查询月度考勤汇总
     *
     * @param employeeId 员工ID
     * @param month 月份(格式: yyyy-MM)
     * @return 月度考勤汇总数据
     */
    public Map<String, Object> getMonthlySummary(Long employeeId, String month);

    /**
     * 导出考勤月报表
     *
     * @param deptId 部门ID(可选)
     * @param month 月份(格式: yyyy-MM)
     * @return Excel文件字节数组
     */
    public byte[] exportMonthlyReport(Long deptId, String month);

    /**
     * 导出考勤明细
     *
     * @param deptId 部门ID(可选)
     * @param month 月份(格式: yyyy-MM)
     * @return Excel文件字节数组
     */
    public byte[] exportAttendanceDetails(Long deptId, String month);

    /**
     * 导出考勤异常记录
     *
     * @param month 月份(格式: yyyy-MM)
     * @return Excel文件字节数组
     */
    public byte[] exportAbnormalRecords(String month);
}
