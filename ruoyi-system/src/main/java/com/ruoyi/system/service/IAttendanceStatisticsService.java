package com.ruoyi.system.service;

import java.util.Date;
import java.util.Map;
import com.ruoyi.system.domain.dto.MonthlyReportDayDetailDTO;
import com.ruoyi.system.domain.dto.MonthlyReportEditRequest;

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
     * 查询全公司单日考勤统计
     *
     * @param date 日期(格式: yyyy-MM-dd)
     * @return 单日考勤统计数据
     */
    public Map<String, Object> getCompanyDailyStatistics(String date);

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
     * 查询考勤月报表数据
     *
     * @param deptId 部门ID(可选)
     * @param month 月份(格式: yyyy-MM)
     * @return 月报表数据
     */
    public Map<String, Object> getMonthlyReport(Long deptId, String month);

    /**
     * 查询单个员工的考勤月报行，用作工资计算的考勤数据源
     *
     * @param employeeId 员工ID
     * @param month 月份(格式: yyyy-MM)
     * @return 月报行数据
     */
    public Map<String, Object> getMonthlyReportRow(Long employeeId, String month);

    /**
     * 查询月报单日详情
     *
     * @param employeeId 员工ID
     * @param date 日期(格式: yyyy-MM-dd)
     * @return 单日详情
     */
    public MonthlyReportDayDetailDTO getMonthlyReportDayDetail(Long employeeId, String date);

    /**
     * 编辑月报单日数据
     *
     * @param request 编辑请求
     * @return 编辑后的结果
     */
    public Map<String, Object> editMonthlyReport(MonthlyReportEditRequest request);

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
