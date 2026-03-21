package com.ruoyi.system.domain;

import java.math.BigDecimal;

/**
 * 渠道成本与ROI对比对象
 *
 * @author 阿然
 */
public class OperationChannelRoiItem
{
    /** 渠道类型 */
    private String channelType;

    /** 渠道触达量（曝光） */
    private Long touchCount;

    /** 互动量 */
    private Long interactionCount;

    /** 线索量 */
    private Long leadCount;

    /** 转化量（高意向） */
    private Long convertCount;

    /** 渠道贡献占比（%） */
    private BigDecimal contributionRate;

    /** 成本指数（一期口径） */
    private BigDecimal costIndex;

    /** ROI值（一期口径） */
    private BigDecimal roiValue;

    public String getChannelType()
    {
        return channelType;
    }

    public void setChannelType(String channelType)
    {
        this.channelType = channelType;
    }

    public Long getTouchCount()
    {
        return touchCount;
    }

    public void setTouchCount(Long touchCount)
    {
        this.touchCount = touchCount;
    }

    public Long getInteractionCount()
    {
        return interactionCount;
    }

    public void setInteractionCount(Long interactionCount)
    {
        this.interactionCount = interactionCount;
    }

    public Long getLeadCount()
    {
        return leadCount;
    }

    public void setLeadCount(Long leadCount)
    {
        this.leadCount = leadCount;
    }

    public Long getConvertCount()
    {
        return convertCount;
    }

    public void setConvertCount(Long convertCount)
    {
        this.convertCount = convertCount;
    }

    public BigDecimal getContributionRate()
    {
        return contributionRate;
    }

    public void setContributionRate(BigDecimal contributionRate)
    {
        this.contributionRate = contributionRate;
    }

    public BigDecimal getCostIndex()
    {
        return costIndex;
    }

    public void setCostIndex(BigDecimal costIndex)
    {
        this.costIndex = costIndex;
    }

    public BigDecimal getRoiValue()
    {
        return roiValue;
    }

    public void setRoiValue(BigDecimal roiValue)
    {
        this.roiValue = roiValue;
    }
}
