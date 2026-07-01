package com.ruoyi.system.domain;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 客户AI等级变化历史
 *
 * @author 伊甸
 * @date 2026-03-05
 */
public class CustomerAiLevelHistory extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long id;

    private Long customerId;

    /** 本次等级(A/B/C/D) */
    private String aiLevel;

    /** 在该等级停留天数 */
    private Integer daysInLevel;

    /** 本次综合评分(0-100) */
    private Integer aiScore;

    /** 跟进频率得分(满分25) */
    private Integer freqScore;

    /** 跟进多样性得分(满分10) */
    private Integer diversityScore;

    /** 数据完整度得分(满分20) */
    private Integer dataScore;

    /** 时效性得分(满分15) */
    private Integer recencyScore;

    /** 客户状态得分(满分15) */
    private Integer statusScore;

    /** 产值指标得分(满分15) */
    private Integer outputScore;

    /** 是否来自LLM */
    private Boolean fromLlm;

    /** 分析时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date analyzedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getCustomerId() { return customerId; }
    public void setCustomerId(Long customerId) { this.customerId = customerId; }

    public String getAiLevel() { return aiLevel; }
    public void setAiLevel(String aiLevel) { this.aiLevel = aiLevel; }

    public Integer getDaysInLevel() { return daysInLevel; }
    public void setDaysInLevel(Integer daysInLevel) { this.daysInLevel = daysInLevel; }

    public Integer getAiScore() { return aiScore; }
    public void setAiScore(Integer aiScore) { this.aiScore = aiScore; }

    public Integer getFreqScore() { return freqScore; }
    public void setFreqScore(Integer freqScore) { this.freqScore = freqScore; }

    public Integer getDiversityScore() { return diversityScore; }
    public void setDiversityScore(Integer diversityScore) { this.diversityScore = diversityScore; }

    public Integer getDataScore() { return dataScore; }
    public void setDataScore(Integer dataScore) { this.dataScore = dataScore; }

    public Integer getRecencyScore() { return recencyScore; }
    public void setRecencyScore(Integer recencyScore) { this.recencyScore = recencyScore; }

    public Integer getStatusScore() { return statusScore; }
    public void setStatusScore(Integer statusScore) { this.statusScore = statusScore; }

    public Integer getOutputScore() { return outputScore; }
    public void setOutputScore(Integer outputScore) { this.outputScore = outputScore; }

    public Boolean getFromLlm() { return fromLlm; }
    public void setFromLlm(Boolean fromLlm) { this.fromLlm = fromLlm; }

    public Date getAnalyzedAt() { return analyzedAt; }
    public void setAnalyzedAt(Date analyzedAt) { this.analyzedAt = analyzedAt; }
}
