package com.ruoyi.system.domain;

/**
 * 内容热度排行数据项
 *
 * @author 阿然
 */
public class OperationContentHotItem
{
    private String channelType;

    private String platformPostId;

    private String title;

    private Long heatScore;

    public String getChannelType()
    {
        return channelType;
    }

    public void setChannelType(String channelType)
    {
        this.channelType = channelType;
    }

    public String getPlatformPostId()
    {
        return platformPostId;
    }

    public void setPlatformPostId(String platformPostId)
    {
        this.platformPostId = platformPostId;
    }

    public String getTitle()
    {
        return title;
    }

    public void setTitle(String title)
    {
        this.title = title;
    }

    public Long getHeatScore()
    {
        return heatScore;
    }

    public void setHeatScore(Long heatScore)
    {
        this.heatScore = heatScore;
    }
}
