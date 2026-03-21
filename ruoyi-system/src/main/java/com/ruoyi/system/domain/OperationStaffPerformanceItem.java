package com.ruoyi.system.domain;

import java.math.BigDecimal;

/**
 * 人员绩效看板项
 *
 * @author 阿然
 */
public class OperationStaffPerformanceItem
{
    /** 人员名称 */
    private String operatorName;

    /** 处理总量 */
    private Long processTotal;

    /** 时效达标量 */
    private Long timelyCount;

    /** 时效达标率 */
    private BigDecimal timelyRate;

    /** 跟进总量 */
    private Long followupCount;

    /** 跟进转化量 */
    private Long convertCount;

    /** 跟进转化率 */
    private BigDecimal followupConvertRate;

    /** 有效线索贡献量 */
    private Long effectiveLeadCount;

    public String getOperatorName()
    {
        return operatorName;
    }

    public void setOperatorName(String operatorName)
    {
        this.operatorName = operatorName;
    }

    public Long getProcessTotal()
    {
        return processTotal;
    }

    public void setProcessTotal(Long processTotal)
    {
        this.processTotal = processTotal;
    }

    public Long getTimelyCount()
    {
        return timelyCount;
    }

    public void setTimelyCount(Long timelyCount)
    {
        this.timelyCount = timelyCount;
    }

    public BigDecimal getTimelyRate()
    {
        return timelyRate;
    }

    public void setTimelyRate(BigDecimal timelyRate)
    {
        this.timelyRate = timelyRate;
    }

    public Long getFollowupCount()
    {
        return followupCount;
    }

    public void setFollowupCount(Long followupCount)
    {
        this.followupCount = followupCount;
    }

    public Long getConvertCount()
    {
        return convertCount;
    }

    public void setConvertCount(Long convertCount)
    {
        this.convertCount = convertCount;
    }

    public BigDecimal getFollowupConvertRate()
    {
        return followupConvertRate;
    }

    public void setFollowupConvertRate(BigDecimal followupConvertRate)
    {
        this.followupConvertRate = followupConvertRate;
    }

    public Long getEffectiveLeadCount()
    {
        return effectiveLeadCount;
    }

    public void setEffectiveLeadCount(Long effectiveLeadCount)
    {
        this.effectiveLeadCount = effectiveLeadCount;
    }
}
