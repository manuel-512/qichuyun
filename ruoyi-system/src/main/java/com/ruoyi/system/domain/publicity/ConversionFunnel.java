package com.ruoyi.system.domain.publicity;

import java.math.BigDecimal;
import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * Conversion funnel statistics.
 */
public class ConversionFunnel extends BaseEntity {
    private static final long serialVersionUID = 1L;

    private Long id;
    private String accountId;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date statDate;

    private Long viewCount;
    private Long interactionCount;
    private Integer commentCount;
    private Integer highIntentionCount;
    private Integer leadCount;
    private Integer convertedCount;
    private BigDecimal viewToInteractionRate;
    private BigDecimal interactionToCommentRate;
    private BigDecimal commentToLeadRate;
    private BigDecimal leadToConvertedRate;
    private BigDecimal overallConversionRate;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getAccountId() {
        return accountId;
    }

    public void setAccountId(String accountId) {
        this.accountId = accountId;
    }

    public Date getStatDate() {
        return statDate;
    }

    public void setStatDate(Date statDate) {
        this.statDate = statDate;
    }

    public Long getViewCount() {
        return viewCount;
    }

    public void setViewCount(Long viewCount) {
        this.viewCount = viewCount;
    }

    public Long getInteractionCount() {
        return interactionCount;
    }

    public void setInteractionCount(Long interactionCount) {
        this.interactionCount = interactionCount;
    }

    public Integer getCommentCount() {
        return commentCount;
    }

    public void setCommentCount(Integer commentCount) {
        this.commentCount = commentCount;
    }

    public Integer getHighIntentionCount() {
        return highIntentionCount;
    }

    public void setHighIntentionCount(Integer highIntentionCount) {
        this.highIntentionCount = highIntentionCount;
    }

    public Integer getLeadCount() {
        return leadCount;
    }

    public void setLeadCount(Integer leadCount) {
        this.leadCount = leadCount;
    }

    public Integer getConvertedCount() {
        return convertedCount;
    }

    public void setConvertedCount(Integer convertedCount) {
        this.convertedCount = convertedCount;
    }

    public BigDecimal getViewToInteractionRate() {
        return viewToInteractionRate;
    }

    public void setViewToInteractionRate(BigDecimal viewToInteractionRate) {
        this.viewToInteractionRate = viewToInteractionRate;
    }

    public BigDecimal getInteractionToCommentRate() {
        return interactionToCommentRate;
    }

    public void setInteractionToCommentRate(BigDecimal interactionToCommentRate) {
        this.interactionToCommentRate = interactionToCommentRate;
    }

    public BigDecimal getCommentToLeadRate() {
        return commentToLeadRate;
    }

    public void setCommentToLeadRate(BigDecimal commentToLeadRate) {
        this.commentToLeadRate = commentToLeadRate;
    }

    public BigDecimal getLeadToConvertedRate() {
        return leadToConvertedRate;
    }

    public void setLeadToConvertedRate(BigDecimal leadToConvertedRate) {
        this.leadToConvertedRate = leadToConvertedRate;
    }

    public BigDecimal getOverallConversionRate() {
        return overallConversionRate;
    }

    public void setOverallConversionRate(BigDecimal overallConversionRate) {
        this.overallConversionRate = overallConversionRate;
    }
}
