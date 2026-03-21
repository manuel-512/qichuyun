package com.ruoyi.system.domain;

import java.math.BigDecimal;
import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;

/**
 * 线索成交回流请求
 *
 * @author 阿然
 */
public class OperationLeadDealFeedbackRequest
{
    private Long id;

    private Long customerId;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date dealTime;

    private BigDecimal dealAmount;

    private String dealRemark;

    public Long getId()
    {
        return id;
    }

    public void setId(Long id)
    {
        this.id = id;
    }

    public Long getCustomerId()
    {
        return customerId;
    }

    public void setCustomerId(Long customerId)
    {
        this.customerId = customerId;
    }

    public Date getDealTime()
    {
        return dealTime;
    }

    public void setDealTime(Date dealTime)
    {
        this.dealTime = dealTime;
    }

    public BigDecimal getDealAmount()
    {
        return dealAmount;
    }

    public void setDealAmount(BigDecimal dealAmount)
    {
        this.dealAmount = dealAmount;
    }

    public String getDealRemark()
    {
        return dealRemark;
    }

    public void setDealRemark(String dealRemark)
    {
        this.dealRemark = dealRemark;
    }
}
