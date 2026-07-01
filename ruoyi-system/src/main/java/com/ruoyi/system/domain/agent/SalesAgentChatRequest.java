package com.ruoyi.system.domain.agent;

/**
 * Sales Agent chat request.
 */
public class SalesAgentChatRequest
{
    private Long conversationId;
    private String message;
    private Long customerId;
    private String scenario;
    private Long audioRecordId;

    public Long getConversationId() { return conversationId; }
    public void setConversationId(Long conversationId) { this.conversationId = conversationId; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public Long getCustomerId() { return customerId; }
    public void setCustomerId(Long customerId) { this.customerId = customerId; }
    public String getScenario() { return scenario; }
    public void setScenario(String scenario) { this.scenario = scenario; }
    public Long getAudioRecordId() { return audioRecordId; }
    public void setAudioRecordId(Long audioRecordId) { this.audioRecordId = audioRecordId; }
}
