package com.ruoyi.system.domain.agent;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 沉默客户唤醒推荐。
 */
public class SalesSilentCustomerRecommendation
{
    private Long customerId;
    private String customerName;
    private String contactPerson;
    private String contactPhone;
    private String intention;
    private Integer customerStatus;
    private String ownerName;
    private Date lastFollowTime;
    private Long silentDays;
    private Integer aiScore;
    private String aiLevel;
    private String riskLevel;
    private Integer valueScore;
    private String urgencyLevel;
    private String silentReason;
    private String wakeupMethod;
    private String suggestedScript;
    private String nextAction;
    private String recommendationSource;
    private List<String> reasons = new ArrayList<>();
    private List<String> risks = new ArrayList<>();
    private List<String> evidenceFields = new ArrayList<>();

    public Long getCustomerId() { return customerId; }
    public void setCustomerId(Long customerId) { this.customerId = customerId; }
    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }
    public String getContactPerson() { return contactPerson; }
    public void setContactPerson(String contactPerson) { this.contactPerson = contactPerson; }
    public String getContactPhone() { return contactPhone; }
    public void setContactPhone(String contactPhone) { this.contactPhone = contactPhone; }
    public String getIntention() { return intention; }
    public void setIntention(String intention) { this.intention = intention; }
    public Integer getCustomerStatus() { return customerStatus; }
    public void setCustomerStatus(Integer customerStatus) { this.customerStatus = customerStatus; }
    public String getOwnerName() { return ownerName; }
    public void setOwnerName(String ownerName) { this.ownerName = ownerName; }
    public Date getLastFollowTime() { return lastFollowTime; }
    public void setLastFollowTime(Date lastFollowTime) { this.lastFollowTime = lastFollowTime; }
    public Long getSilentDays() { return silentDays; }
    public void setSilentDays(Long silentDays) { this.silentDays = silentDays; }
    public Integer getAiScore() { return aiScore; }
    public void setAiScore(Integer aiScore) { this.aiScore = aiScore; }
    public String getAiLevel() { return aiLevel; }
    public void setAiLevel(String aiLevel) { this.aiLevel = aiLevel; }
    public String getRiskLevel() { return riskLevel; }
    public void setRiskLevel(String riskLevel) { this.riskLevel = riskLevel; }
    public Integer getValueScore() { return valueScore; }
    public void setValueScore(Integer valueScore) { this.valueScore = valueScore; }
    public String getUrgencyLevel() { return urgencyLevel; }
    public void setUrgencyLevel(String urgencyLevel) { this.urgencyLevel = urgencyLevel; }
    public String getSilentReason() { return silentReason; }
    public void setSilentReason(String silentReason) { this.silentReason = silentReason; }
    public String getWakeupMethod() { return wakeupMethod; }
    public void setWakeupMethod(String wakeupMethod) { this.wakeupMethod = wakeupMethod; }
    public String getSuggestedScript() { return suggestedScript; }
    public void setSuggestedScript(String suggestedScript) { this.suggestedScript = suggestedScript; }
    public String getNextAction() { return nextAction; }
    public void setNextAction(String nextAction) { this.nextAction = nextAction; }
    public String getRecommendationSource() { return recommendationSource; }
    public void setRecommendationSource(String recommendationSource) { this.recommendationSource = recommendationSource; }
    public List<String> getReasons() { return reasons; }
    public void setReasons(List<String> reasons) { this.reasons = reasons; }
    public List<String> getRisks() { return risks; }
    public void setRisks(List<String> risks) { this.risks = risks; }
    public List<String> getEvidenceFields() { return evidenceFields; }
    public void setEvidenceFields(List<String> evidenceFields) { this.evidenceFields = evidenceFields; }
}
