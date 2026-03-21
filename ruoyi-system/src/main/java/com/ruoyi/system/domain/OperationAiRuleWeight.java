package com.ruoyi.system.domain;

/**
 * AI规则权重配置
 *
 * @author 阿然
 */
public class OperationAiRuleWeight
{
    private Long id;

    private String ruleKey;

    private String ruleName;

    private Integer weightValue;

    private String status;

    public Long getId()
    {
        return id;
    }

    public void setId(Long id)
    {
        this.id = id;
    }

    public String getRuleKey()
    {
        return ruleKey;
    }

    public void setRuleKey(String ruleKey)
    {
        this.ruleKey = ruleKey;
    }

    public String getRuleName()
    {
        return ruleName;
    }

    public void setRuleName(String ruleName)
    {
        this.ruleName = ruleName;
    }

    public Integer getWeightValue()
    {
        return weightValue;
    }

    public void setWeightValue(Integer weightValue)
    {
        this.weightValue = weightValue;
    }

    public String getStatus()
    {
        return status;
    }

    public void setStatus(String status)
    {
        this.status = status;
    }
}
