package com.ruoyi.system.domain;

/**
 * 意向评分结果
 *
 * @author 阿然
 */
public class OperationIntentScoreResult
{
    private Integer intentScore;

    private String intentLevel;

    private String reasonTags;

    public Integer getIntentScore()
    {
        return intentScore;
    }

    public void setIntentScore(Integer intentScore)
    {
        this.intentScore = intentScore;
    }

    public String getIntentLevel()
    {
        return intentLevel;
    }

    public void setIntentLevel(String intentLevel)
    {
        this.intentLevel = intentLevel;
    }

    public String getReasonTags()
    {
        return reasonTags;
    }

    public void setReasonTags(String reasonTags)
    {
        this.reasonTags = reasonTags;
    }
}
