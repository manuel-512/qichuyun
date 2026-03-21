package com.ruoyi.system.domain;

/**
 * 线索预警汇总
 *
 * @author 阿然
 */
public class OperationLeadAlertSummary
{
    /** 近24小时高意向待处理 */
    private Long highIntentPendingCount;

    /** 超时未处理（超过24小时） */
    private Long timeoutPendingCount;

    public Long getHighIntentPendingCount()
    {
        return highIntentPendingCount;
    }

    public void setHighIntentPendingCount(Long highIntentPendingCount)
    {
        this.highIntentPendingCount = highIntentPendingCount;
    }

    public Long getTimeoutPendingCount()
    {
        return timeoutPendingCount;
    }

    public void setTimeoutPendingCount(Long timeoutPendingCount)
    {
        this.timeoutPendingCount = timeoutPendingCount;
    }
}
