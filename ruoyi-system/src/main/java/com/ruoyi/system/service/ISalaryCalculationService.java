package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.system.domain.salary.SalaryCalculation;

/**
 * 工资计算Service接口
 *
 * @author ruoyi
 */
public interface ISalaryCalculationService
{
    /** 查询工资详情 */
    SalaryCalculation selectSalaryCalculationById(Long id);

    /** 查询工资列表 */
    List<SalaryCalculation> selectSalaryCalculationList(SalaryCalculation query);

    /** 计算单个员工工资 */
    SalaryCalculation calculateSalary(Long employeeId, String month);

    /** 批量计算全公司工资 */
    int batchCalculateSalary(String month);

    /** 重新计算工资 */
    SalaryCalculation recalculateSalary(Long id);

    /** 删除工资记录 */
    int deleteSalaryCalculationByIds(Long[] ids);
}
