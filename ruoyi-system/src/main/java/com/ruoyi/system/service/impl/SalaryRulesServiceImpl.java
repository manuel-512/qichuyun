package com.ruoyi.system.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.system.domain.salary.SalaryRules;
import com.ruoyi.system.mapper.SalaryRulesMapper;
import com.ruoyi.system.service.ISalaryRulesService;

/**
 * 工资规则配置Service实现
 *
 * @author ruoyi
 */
@Service
public class SalaryRulesServiceImpl implements ISalaryRulesService
{
    @Autowired
    private SalaryRulesMapper salaryRulesMapper;

    @Override
    public SalaryRules selectSalaryRulesById(Long id)
    {
        return salaryRulesMapper.selectSalaryRulesById(id);
    }

    @Override
    public List<SalaryRules> selectSalaryRulesList(SalaryRules salaryRules)
    {
        return salaryRulesMapper.selectSalaryRulesList(salaryRules);
    }

    @Override
    public SalaryRules selectDefaultRules()
    {
        return salaryRulesMapper.selectDefaultRules();
    }

    @Override
    @Transactional
    public int insertSalaryRules(SalaryRules salaryRules)
    {
        if ("1".equals(salaryRules.getIsDefault()))
        {
            salaryRulesMapper.resetDefault();
        }
        return salaryRulesMapper.insertSalaryRules(salaryRules);
    }

    @Override
    @Transactional
    public int updateSalaryRules(SalaryRules salaryRules)
    {
        if ("1".equals(salaryRules.getIsDefault()))
        {
            salaryRulesMapper.resetDefault();
        }
        return salaryRulesMapper.updateSalaryRules(salaryRules);
    }

    @Override
    public int deleteSalaryRulesByIds(Long[] ids)
    {
        return salaryRulesMapper.deleteSalaryRulesByIds(ids);
    }
}
