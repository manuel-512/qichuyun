package com.ruoyi.system.domain.agent;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * Sales priority customer recommendation.
 */
public class SalesPriorityRecommendation
{
    private Long customerId;
    private String customerName;
    private Integer priorityScore;
    private String priorityLevel;
    private List<String> reasons = new ArrayList<>();
    private List<String> risks = new ArrayList<>();
    private String conclusion;
    private String actionType;
    private String actionDeadlineText;
    private String nextAction;
    private String suggestedScript;
    private List<String> manualCheckItems = new ArrayList<>();
    private String recommendationSource;
    private String llmReason;
    private List<String> evidenceFields = new ArrayList<>();
    private List<String> missingInfo = new ArrayList<>();
    private String confidenceLevel;
    private Integer aiScore;
    private String aiLevel;
    private String riskLevel;
    private Integer ruleScore;
    private Long silentDays;
    private Long daysSinceLastFollow;
    private Date lastFollowTime;
    private Date latestAdoptedTime;
    private Date latestIgnoredTime;
    private String adoptionFeedbackStatus;
    private Long ownerId;
    private String ownerName;
    private Integer customerStatus;
    private Integer isInPool;

    public Long getCustomerId() { return customerId; }
    public void setCustomerId(Long customerId) { this.customerId = customerId; }
    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }
    public Integer getPriorityScore() { return priorityScore; }
    public void setPriorityScore(Integer priorityScore) { this.priorityScore = priorityScore; }
    public String getPriorityLevel() { return priorityLevel; }
    public void setPriorityLevel(String priorityLevel) { this.priorityLevel = priorityLevel; }
    public List<String> getReasons() { return reasons; }
    public void setReasons(List<String> reasons) { this.reasons = reasons; }
    public List<String> getRisks() { return risks; }
    public void setRisks(List<String> risks) { this.risks = risks; }
    public String getConclusion() { return conclusion; }
    public void setConclusion(String conclusion) { this.conclusion = conclusion; }
    public String getActionType() { return actionType; }
    public void setActionType(String actionType) { this.actionType = actionType; }
    public String getActionDeadlineText() { return actionDeadlineText; }
    public void setActionDeadlineText(String actionDeadlineText) { this.actionDeadlineText = actionDeadlineText; }
    public String getNextAction() { return nextAction; }
    public void setNextAction(String nextAction) { this.nextAction = nextAction; }
    public String getSuggestedScript() { return suggestedScript; }
    public void setSuggestedScript(String suggestedScript) { this.suggestedScript = suggestedScript; }
    public List<String> getManualCheckItems() { return manualCheckItems; }
    public void setManualCheckItems(List<String> manualCheckItems) { this.manualCheckItems = manualCheckItems; }
    public String getRecommendationSource() { return recommendationSource; }
    public void setRecommendationSource(String recommendationSource) { this.recommendationSource = recommendationSource; }
    public String getLlmReason() { return llmReason; }
    public void setLlmReason(String llmReason) { this.llmReason = llmReason; }
    public List<String> getEvidenceFields() { return evidenceFields; }
    public void setEvidenceFields(List<String> evidenceFields) { this.evidenceFields = evidenceFields; }
    public List<String> getMissingInfo() { return missingInfo; }
    public void setMissingInfo(List<String> missingInfo) { this.missingInfo = missingInfo; }
    public String getConfidenceLevel() { return confidenceLevel; }
    public void setConfidenceLevel(String confidenceLevel) { this.confidenceLevel = confidenceLevel; }
    public Integer getAiScore() { return aiScore; }
    public void setAiScore(Integer aiScore) { this.aiScore = aiScore; }
    public String getAiLevel() { return aiLevel; }
    public void setAiLevel(String aiLevel) { this.aiLevel = aiLevel; }
    public String getRiskLevel() { return riskLevel; }
    public void setRiskLevel(String riskLevel) { this.riskLevel = riskLevel; }
    public Integer getRuleScore() { return ruleScore; }
    public void setRuleScore(Integer ruleScore) { this.ruleScore = ruleScore; }
    public Long getSilentDays() { return silentDays; }
    public void setSilentDays(Long silentDays) { this.silentDays = silentDays; }
    public Long getDaysSinceLastFollow() { return daysSinceLastFollow; }
    public void setDaysSinceLastFollow(Long daysSinceLastFollow) { this.daysSinceLastFollow = daysSinceLastFollow; }
    public Date getLastFollowTime() { return lastFollowTime; }
    public void setLastFollowTime(Date lastFollowTime) { this.lastFollowTime = lastFollowTime; }
    public Date getLatestAdoptedTime() { return latestAdoptedTime; }
    public void setLatestAdoptedTime(Date latestAdoptedTime) { this.latestAdoptedTime = latestAdoptedTime; }
    public Date getLatestIgnoredTime() { return latestIgnoredTime; }
    public void setLatestIgnoredTime(Date latestIgnoredTime) { this.latestIgnoredTime = latestIgnoredTime; }
    public String getAdoptionFeedbackStatus() { return adoptionFeedbackStatus; }
    public void setAdoptionFeedbackStatus(String adoptionFeedbackStatus) { this.adoptionFeedbackStatus = adoptionFeedbackStatus; }
    public Long getOwnerId() { return ownerId; }
    public void setOwnerId(Long ownerId) { this.ownerId = ownerId; }
    public String getOwnerName() { return ownerName; }
    public void setOwnerName(String ownerName) { this.ownerName = ownerName; }
    public Integer getCustomerStatus() { return customerStatus; }
    public void setCustomerStatus(Integer customerStatus) { this.customerStatus = customerStatus; }
    public Integer getIsInPool() { return isInPool; }
    public void setIsInPool(Integer isInPool) { this.isInPool = isInPool; }
}
