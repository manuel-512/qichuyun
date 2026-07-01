package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.system.domain.salary.SalaryCalculation;
import com.ruoyi.system.domain.salary.SalaryStatisticsVo;

/**
 * 工资报表Service接口
 *
 * @author ruoyi
 */
public interface ISalaryReportService
{
    /** 个人工资报表（历史记录） */
    List<SalaryCalculation> personalReport(Long employeeId);

    /** 部门工资报表 */
    List<SalaryCalculation> deptReport(String deptName, String month);

    /** 全公司工资报表 */
    List<SalaryCalculation> companyReport(String month);

    /** 全公司工资统计 */
    SalaryStatisticsVo companyStatistics(String month);

    /** 部门工资统计 */
    List<SalaryStatisticsVo> deptStatistics(String month);
}
