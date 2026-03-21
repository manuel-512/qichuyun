package com.ruoyi.system.domain;

/**
 * 评分执行结果
 *
 * @author 阿然
 */
public class OperationScoreRunSummary
{
    private Integer totalCount;

    private Integer successCount;

    private Integer failCount;

    public Integer getTotalCount()
    {
        return totalCount;
    }

    public void setTotalCount(Integer totalCount)
    {
        this.totalCount = totalCount;
    }

    public Integer getSuccessCount()
    {
        return successCount;
    }

    public void setSuccessCount(Integer successCount)
    {
        this.successCount = successCount;
    }

    public Integer getFailCount()
    {
        return failCount;
    }

    public void setFailCount(Integer failCount)
    {
        this.failCount = failCount;
    }
}
