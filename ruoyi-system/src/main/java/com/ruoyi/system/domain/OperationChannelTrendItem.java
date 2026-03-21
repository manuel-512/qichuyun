package com.ruoyi.system.domain;

/**
 * 渠道趋势数据项
 *
 * @author 阿然
 */
public class OperationChannelTrendItem
{
    private String statDate;

    private String channelType;

    private Long interactionCount;

    public String getStatDate()
    {
        return statDate;
    }

    public void setStatDate(String statDate)
    {
        this.statDate = statDate;
    }

    public String getChannelType()
    {
        return channelType;
    }

    public void setChannelType(String channelType)
    {
        this.channelType = channelType;
    }

    public Long getInteractionCount()
    {
        return interactionCount;
    }

    public void setInteractionCount(Long interactionCount)
    {
        this.interactionCount = interactionCount;
    }
}
