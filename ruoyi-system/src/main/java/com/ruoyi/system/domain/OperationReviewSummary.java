package com.ruoyi.system.domain;

/**
 * 人工复核执行结果
 *
 * @author 阿然
 */
public class OperationReviewSummary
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
