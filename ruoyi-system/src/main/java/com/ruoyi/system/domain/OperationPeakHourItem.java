package com.ruoyi.system.domain;

/**
 * 互动峰值时段数据项
 *
 * @author 阿然
 */
public class OperationPeakHourItem
{
    private Integer hourNo;

    private Long interactionCount;

    public Integer getHourNo()
    {
        return hourNo;
    }

    public void setHourNo(Integer hourNo)
    {
        this.hourNo = hourNo;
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
