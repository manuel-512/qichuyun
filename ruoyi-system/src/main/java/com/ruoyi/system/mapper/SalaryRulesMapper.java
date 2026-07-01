package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.salary.SalaryRules;

/**
 * 工资规则配置Mapper接口
 *
 * @author ruoyi
 */
public interface SalaryRulesMapper
{
    SalaryRules selectSalaryRulesById(Long id);

    List<SalaryRules> selectSalaryRulesList(SalaryRules salaryRules);

    SalaryRules selectDefaultRules();

    int insertSalaryRules(SalaryRules salaryRules);

    int updateSalaryRules(SalaryRules salaryRules);

    int deleteSalaryRulesById(Long id);

    int deleteSalaryRulesByIds(Long[] ids);

    int resetDefault();
}
