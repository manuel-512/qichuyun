package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.OperationAiRuleWeight;

/**
 * AI规则权重Mapper
 *
 * @author 阿然
 */
public interface OperationAiRuleWeightMapper
{
    public List<OperationAiRuleWeight> selectRuleWeightList();

    public OperationAiRuleWeight selectByRuleKey(String ruleKey);

    public int insertRuleWeight(OperationAiRuleWeight weight);

    public int updateRuleWeight(OperationAiRuleWeight weight);
}
