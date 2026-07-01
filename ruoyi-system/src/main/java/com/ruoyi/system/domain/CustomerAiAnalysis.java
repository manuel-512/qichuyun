package com.ruoyi.system.domain;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 客户AI智能分析结果
 *
 * @author 伊甸
 * @date 2026-03-05
 */
public class CustomerAiAnalysis extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 主键 */
    private Long id;

    /** 客户ID */
    private Long customerId;

    /** 意向评分(0-100) */
    private Integer aiScore;

    /** 推荐等级(A/B/C/D) */
    private String aiLevel;

    /** 当前等级已持续天数 */
    private Integer currentLevelDays;

    /** 等级判断依据 */
    private String levelReason;

    /** 风险等级(high/medium/low) */
    private String riskLevel;

    /** 风险原因 */
    private String riskReason;

    /** 标签(JSON数组字符串) */
    private String tags;

    /** AI综合建议 */
    private String suggestion;

    /** 每条跟进分析(JSON数组字符串) */
    private String followAnalyses;

    /** 产业链位置描述 */
    private String industryChain;

    /** 等级变化因子(JSON数组) */
    private String levelFactors;

    /** 是否来自LLM(true=LLM, false=规则引擎) */
    private Boolean fromLlm;

    /** 分析时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date analyzedAt;

    /** ===== 非数据库字段：辅助前端展示 ===== */

    /** 是否过期(有新跟进但未重新分析) */
    private transient Boolean stale;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getCustomerId() { return customerId; }
    public void setCustomerId(Long customerId) { this.customerId = customerId; }

    public Integer getAiScore() { return aiScore; }
    public void setAiScore(Integer aiScore) { this.aiScore = aiScore; }

    public String getAiLevel() { return aiLevel; }
    public void setAiLevel(String aiLevel) { this.aiLevel = aiLevel; }

    public Integer getCurrentLevelDays() { return currentLevelDays; }
    public void setCurrentLevelDays(Integer currentLevelDays) { this.currentLevelDays = currentLevelDays; }

    public String getLevelReason() { return levelReason; }
    public void setLevelReason(String levelReason) { this.levelReason = levelReason; }

    public String getRiskLevel() { return riskLevel; }
    public void setRiskLevel(String riskLevel) { this.riskLevel = riskLevel; }

    public String getRiskReason() { return riskReason; }
    public void setRiskReason(String riskReason) { this.riskReason = riskReason; }

    public String getTags() { return tags; }
    public void setTags(String tags) { this.tags = tags; }

    public String getSuggestion() { return suggestion; }
    public void setSuggestion(String suggestion) { this.suggestion = suggestion; }

    public String getFollowAnalyses() { return followAnalyses; }
    public void setFollowAnalyses(String followAnalyses) { this.followAnalyses = followAnalyses; }

    public String getIndustryChain() { return industryChain; }
    public void setIndustryChain(String industryChain) { this.industryChain = industryChain; }

    public String getLevelFactors() { return levelFactors; }
    public void setLevelFactors(String levelFactors) { this.levelFactors = levelFactors; }

    public Boolean getFromLlm() { return fromLlm; }
    public void setFromLlm(Boolean fromLlm) { this.fromLlm = fromLlm; }

    public Date getAnalyzedAt() { return analyzedAt; }
    public void setAnalyzedAt(Date analyzedAt) { this.analyzedAt = analyzedAt; }

    public Boolean getStale() { return stale; }
    public void setStale(Boolean stale) { this.stale = stale; }
}
