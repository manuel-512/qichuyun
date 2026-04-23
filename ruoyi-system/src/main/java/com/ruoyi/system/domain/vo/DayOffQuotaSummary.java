package com.ruoyi.system.domain.vo;

import java.math.BigDecimal;

public class DayOffQuotaSummary {
    private String month;
    private BigDecimal quotaDays;
    private BigDecimal usedDays;
    private BigDecimal adjustDays;
    private BigDecimal remainingDays;

    public String getMonth() {
        return month;
    }

    public void setMonth(String month) {
        this.month = month;
    }

    public BigDecimal getQuotaDays() {
        return quotaDays;
    }

    public void setQuotaDays(BigDecimal quotaDays) {
        this.quotaDays = quotaDays;
    }

    public BigDecimal getUsedDays() {
        return usedDays;
    }

    public void setUsedDays(BigDecimal usedDays) {
        this.usedDays = usedDays;
    }

    public BigDecimal getAdjustDays() {
        return adjustDays;
    }

    public void setAdjustDays(BigDecimal adjustDays) {
        this.adjustDays = adjustDays;
    }

    public BigDecimal getRemainingDays() {
        return remainingDays;
    }

    public void setRemainingDays(BigDecimal remainingDays) {
        this.remainingDays = remainingDays;
    }
}
