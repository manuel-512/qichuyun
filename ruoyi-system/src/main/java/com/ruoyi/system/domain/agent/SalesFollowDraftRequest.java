package com.ruoyi.system.domain.agent;

/**
 * Sales follow draft request.
 */
public class SalesFollowDraftRequest
{
    private Long conversationId;
    private Long customerId;
    private String userRequirement;
    private String scenario;
    private Long audioRecordId;

    public Long getConversationId() { return conversationId; }
    public void setConversationId(Long conversationId) { this.conversationId = conversationId; }
    public Long getCustomerId() { return customerId; }
    public void setCustomerId(Long customerId) { this.customerId = customerId; }
    public String getUserRequirement() { return userRequirement; }
    public void setUserRequirement(String userRequirement) { this.userRequirement = userRequirement; }
    public String getScenario() { return scenario; }
    public void setScenario(String scenario) { this.scenario = scenario; }
    public Long getAudioRecordId() { return audioRecordId; }
    public void setAudioRecordId(Long audioRecordId) { this.audioRecordId = audioRecordId; }
}
