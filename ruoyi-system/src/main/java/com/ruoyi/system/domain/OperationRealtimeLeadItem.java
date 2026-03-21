package com.ruoyi.system.domain;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;

/**
 * 线索实时看板项
 *
 * @author 阿然
 */
public class OperationRealtimeLeadItem
{
    private Long interactionId;

    private String channelType;

    private String interactionType;

    private String userName;

    private String interactionContent;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date interactionTime;

    private String aiStatus;

    private String highIntentFlag;

    public Long getInteractionId()
    {
        return interactionId;
    }

    public void setInteractionId(Long interactionId)
    {
        this.interactionId = interactionId;
    }

    public String getChannelType()
    {
        return channelType;
    }

    public void setChannelType(String channelType)
    {
        this.channelType = channelType;
    }

    public String getInteractionType()
    {
        return interactionType;
    }

    public void setInteractionType(String interactionType)
    {
        this.interactionType = interactionType;
    }

    public String getUserName()
    {
        return userName;
    }

    public void setUserName(String userName)
    {
        this.userName = userName;
    }

    public String getInteractionContent()
    {
        return interactionContent;
    }

    public void setInteractionContent(String interactionContent)
    {
        this.interactionContent = interactionContent;
    }

    public Date getInteractionTime()
    {
        return interactionTime;
    }

    public void setInteractionTime(Date interactionTime)
    {
        this.interactionTime = interactionTime;
    }

    public String getAiStatus()
    {
        return aiStatus;
    }

    public void setAiStatus(String aiStatus)
    {
        this.aiStatus = aiStatus;
    }

    public String getHighIntentFlag()
    {
        return highIntentFlag;
    }

    public void setHighIntentFlag(String highIntentFlag)
    {
        this.highIntentFlag = highIntentFlag;
    }
}
