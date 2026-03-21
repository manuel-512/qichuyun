package com.ruoyi.system.domain;

import java.math.BigDecimal;

/**
 * 运营驾驶舱总览指标对象
 *
 * @author 阿然
 */
public class OperationDashboardOverview
{
    /** 今日曝光 */
    private Long todayImpression;

    /** 本周曝光 */
    private Long weekImpression;

    /** 本月曝光 */
    private Long monthImpression;

    /** 评论与私信总量（本月） */
    private Long interactionTotal;

    /** 线索总量（本月有效互动） */
    private Long leadTotal;

    /** 高意向线索量（本月） */
    private Long highIntentLeadTotal;

    /** 转化率（高意向/线索总量） */
    private BigDecimal conversionRate;

    /** 高意向线索环比（本月较上月） */
    private BigDecimal highIntentMomRate;

    public Long getTodayImpression()
    {
        return todayImpression;
    }

    public void setTodayImpression(Long todayImpression)
    {
        this.todayImpression = todayImpression;
    }

    public Long getWeekImpression()
    {
        return weekImpression;
    }

    public void setWeekImpression(Long weekImpression)
    {
        this.weekImpression = weekImpression;
    }

    public Long getMonthImpression()
    {
        return monthImpression;
    }

    public void setMonthImpression(Long monthImpression)
    {
        this.monthImpression = monthImpression;
    }

    public Long getInteractionTotal()
    {
        return interactionTotal;
    }

    public void setInteractionTotal(Long interactionTotal)
    {
        this.interactionTotal = interactionTotal;
    }

    public Long getLeadTotal()
    {
        return leadTotal;
    }

    public void setLeadTotal(Long leadTotal)
    {
        this.leadTotal = leadTotal;
    }

    public Long getHighIntentLeadTotal()
    {
        return highIntentLeadTotal;
    }

    public void setHighIntentLeadTotal(Long highIntentLeadTotal)
    {
        this.highIntentLeadTotal = highIntentLeadTotal;
    }

    public BigDecimal getConversionRate()
    {
        return conversionRate;
    }

    public void setConversionRate(BigDecimal conversionRate)
    {
        this.conversionRate = conversionRate;
    }

    public BigDecimal getHighIntentMomRate()
    {
        return highIntentMomRate;
    }

    public void setHighIntentMomRate(BigDecimal highIntentMomRate)
    {
        this.highIntentMomRate = highIntentMomRate;
    }
}
