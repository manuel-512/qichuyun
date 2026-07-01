package com.ruoyi.system.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.system.domain.salary.SalaryCalculation;
import com.ruoyi.system.domain.salary.SalaryStatisticsVo;
import com.ruoyi.system.mapper.SalaryCalculationMapper;
import com.ruoyi.system.service.ISalaryCalculationService;
import com.ruoyi.system.service.ISalaryReportService;

/**
 * 工资报表Service实现
 *
 * @author ruoyi
 */
@Service
public class SalaryReportServiceImpl implements ISalaryReportService
{
    @Autowired
    private SalaryCalculationMapper salaryCalculationMapper;

    @Autowired
    private ISalaryCalculationService salaryCalculationService;

    @Override
    public List<SalaryCalculation> personalReport(Long employeeId)
    {
        return salaryCalculationMapper.selectByEmployeeId(employeeId);
    }

    @Override
    public List<SalaryCalculation> deptReport(String deptName, String month)
    {
        salaryCalculationService.syncCalculationsByMonth(month);
        SalaryCalculation query = new SalaryCalculation();
        query.setDeptName(deptName);
        query.setMonth(month);
        query.setStatus("0");
        return salaryCalculationMapper.selectSalaryCalculationList(query);
    }

    @Override
    public List<SalaryCalculation> companyReport(String month)
    {
        salaryCalculationService.syncCalculationsByMonth(month);
        SalaryCalculation query = new SalaryCalculation();
        query.setMonth(month);
        query.setStatus("0");
        return salaryCalculationMapper.selectSalaryCalculationList(query);
    }

    @Override
    public SalaryStatisticsVo companyStatistics(String month)
    {
        salaryCalculationService.syncCalculationsByMonth(month);
        return salaryCalculationMapper.selectCompanyStatistics(month);
    }

    @Override
    public List<SalaryStatisticsVo> deptStatistics(String month)
    {
        salaryCalculationService.syncCalculationsByMonth(month);
        return salaryCalculationMapper.selectDeptStatistics(month);
    }
}
