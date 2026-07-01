package com.ruoyi.system.domain;

import java.math.BigDecimal;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 销售目标对象 sales_target
 */
public class SalesTarget extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long targetId;
    private Long userId;
    private String userName;
    private Integer year;

    // 面积目标
    private BigDecimal q1AreaTarget;
    private BigDecimal q2AreaTarget;
    private BigDecimal q3AreaTarget;
    private BigDecimal q4AreaTarget;
    private BigDecimal annualAreaTarget;

    // 金额目标
    private BigDecimal q1AmountTarget;
    private BigDecimal q2AmountTarget;
    private BigDecimal q3AmountTarget;
    private BigDecimal q4AmountTarget;
    private BigDecimal annualAmountTarget;

    public Long getTargetId() { return targetId; }
    public void setTargetId(Long targetId) { this.targetId = targetId; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }
    public Integer getYear() { return year; }
    public void setYear(Integer year) { this.year = year; }

    public BigDecimal getQ1AreaTarget() { return q1AreaTarget; }
    public void setQ1AreaTarget(BigDecimal q1AreaTarget) { this.q1AreaTarget = q1AreaTarget; }
    public BigDecimal getQ2AreaTarget() { return q2AreaTarget; }
    public void setQ2AreaTarget(BigDecimal q2AreaTarget) { this.q2AreaTarget = q2AreaTarget; }
    public BigDecimal getQ3AreaTarget() { return q3AreaTarget; }
    public void setQ3AreaTarget(BigDecimal q3AreaTarget) { this.q3AreaTarget = q3AreaTarget; }
    public BigDecimal getQ4AreaTarget() { return q4AreaTarget; }
    public void setQ4AreaTarget(BigDecimal q4AreaTarget) { this.q4AreaTarget = q4AreaTarget; }
    public BigDecimal getAnnualAreaTarget() { return annualAreaTarget; }
    public void setAnnualAreaTarget(BigDecimal annualAreaTarget) { this.annualAreaTarget = annualAreaTarget; }

    public BigDecimal getQ1AmountTarget() { return q1AmountTarget; }
    public void setQ1AmountTarget(BigDecimal q1AmountTarget) { this.q1AmountTarget = q1AmountTarget; }
    public BigDecimal getQ2AmountTarget() { return q2AmountTarget; }
    public void setQ2AmountTarget(BigDecimal q2AmountTarget) { this.q2AmountTarget = q2AmountTarget; }
    public BigDecimal getQ3AmountTarget() { return q3AmountTarget; }
    public void setQ3AmountTarget(BigDecimal q3AmountTarget) { this.q3AmountTarget = q3AmountTarget; }
    public BigDecimal getQ4AmountTarget() { return q4AmountTarget; }
    public void setQ4AmountTarget(BigDecimal q4AmountTarget) { this.q4AmountTarget = q4AmountTarget; }
    public BigDecimal getAnnualAmountTarget() { return annualAmountTarget; }
    public void setAnnualAmountTarget(BigDecimal annualAmountTarget) { this.annualAmountTarget = annualAmountTarget; }
}
