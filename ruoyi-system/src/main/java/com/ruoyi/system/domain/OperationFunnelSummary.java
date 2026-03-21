package com.ruoyi.system.domain;

/**
 * 运营漏斗汇总对象
 *
 * @author 阿然
 */
public class OperationFunnelSummary
{
    /** 渠道触达量（曝光） */
    private Long touchCount;

    /** 互动量 */
    private Long interactionCount;

    /** 线索量（有效互动） */
    private Long leadCount;

    /** 转化量（高意向） */
    private Long convertCount;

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
}
