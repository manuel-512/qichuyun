package com.ruoyi.system.domain;

/**
 * AI评论预处理执行结果
 *
 * @author 阿然
 */
public class OperationPreprocessSummary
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
