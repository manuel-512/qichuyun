package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.system.domain.salary.SalaryRules;

/**
 * 工资规则配置Service接口
 *
 * @author ruoyi
 */
public interface ISalaryRulesService
{
    SalaryRules selectSalaryRulesById(Long id);

    List<SalaryRules> selectSalaryRulesList(SalaryRules salaryRules);

    SalaryRules selectDefaultRules();

    int insertSalaryRules(SalaryRules salaryRules);

    int updateSalaryRules(SalaryRules salaryRules);

    int deleteSalaryRulesByIds(Long[] ids);
}
