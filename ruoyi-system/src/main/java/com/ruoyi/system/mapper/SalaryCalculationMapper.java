package com.ruoyi.system.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.salary.SalaryCalculation;
import com.ruoyi.system.domain.salary.SalaryStatisticsVo;

/**
 * 工资计算Mapper接口
 *
 * @author ruoyi
 */
public interface SalaryCalculationMapper
{
    SalaryCalculation selectSalaryCalculationById(Long id);

    List<SalaryCalculation> selectSalaryCalculationList(SalaryCalculation query);

    SalaryCalculation selectByEmployeeAndMonth(SalaryCalculation query);

    int insertSalaryCalculation(SalaryCalculation salaryCalculation);

    int updateSalaryCalculation(SalaryCalculation salaryCalculation);

    int deleteSalaryCalculationByIds(Long[] ids);

    /** 按月份统计全公司工资 */
    SalaryStatisticsVo selectCompanyStatistics(@Param("month") String month);

    /** 按月份+部门统计工资 */
    List<SalaryStatisticsVo> selectDeptStatistics(@Param("month") String month);

    /** 查询个人工资历史 */
    List<SalaryCalculation> selectByEmployeeId(@Param("employeeId") Long employeeId);
}
