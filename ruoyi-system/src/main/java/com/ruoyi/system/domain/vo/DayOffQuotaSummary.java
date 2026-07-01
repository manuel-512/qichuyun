package com.ruoyi.system.domain.vo;

import java.math.BigDecimal;

public class DayOffQuotaSummary {
    private String month;
    private BigDecimal quotaDays;
    private BigDecimal usedDays;
    private BigDecimal adjustDays;
    private BigDecimal remainingDays;
    private BigDecimal normalQuotaDays;
    private BigDecimal normalUsedDays;
    private BigDecimal normalAdjustDays;
    private BigDecimal normalRemainingDays;
    private BigDecimal legalHolidayQuotaDays;
    private BigDecimal legalHolidayUsedDays;
    private BigDecimal legalHolidayRemainingDays;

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

    public BigDecimal getNormalQuotaDays() {
        return normalQuotaDays;
    }

    public void setNormalQuotaDays(BigDecimal normalQuotaDays) {
        this.normalQuotaDays = normalQuotaDays;
    }

    public BigDecimal getNormalUsedDays() {
        return normalUsedDays;
    }

    public void setNormalUsedDays(BigDecimal normalUsedDays) {
        this.normalUsedDays = normalUsedDays;
    }

    public BigDecimal getNormalAdjustDays() {
        return normalAdjustDays;
    }

    public void setNormalAdjustDays(BigDecimal normalAdjustDays) {
        this.normalAdjustDays = normalAdjustDays;
    }

    public BigDecimal getNormalRemainingDays() {
        return normalRemainingDays;
    }

    public void setNormalRemainingDays(BigDecimal normalRemainingDays) {
        this.normalRemainingDays = normalRemainingDays;
    }

    public BigDecimal getLegalHolidayQuotaDays() {
        return legalHolidayQuotaDays;
    }

    public void setLegalHolidayQuotaDays(BigDecimal legalHolidayQuotaDays) {
        this.legalHolidayQuotaDays = legalHolidayQuotaDays;
    }

    public BigDecimal getLegalHolidayUsedDays() {
        return legalHolidayUsedDays;
    }

    public void setLegalHolidayUsedDays(BigDecimal legalHolidayUsedDays) {
        this.legalHolidayUsedDays = legalHolidayUsedDays;
    }

    public BigDecimal getLegalHolidayRemainingDays() {
        return legalHolidayRemainingDays;
    }

    public void setLegalHolidayRemainingDays(BigDecimal legalHolidayRemainingDays) {
        this.legalHolidayRemainingDays = legalHolidayRemainingDays;
    }
}
