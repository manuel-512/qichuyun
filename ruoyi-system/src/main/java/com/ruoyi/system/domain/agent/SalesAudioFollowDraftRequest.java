package com.ruoyi.system.domain.agent;

/**
 * 通话后跟进草稿请求。
 */
public class SalesAudioFollowDraftRequest
{
    private Long conversationId;
    private Long audioRecordId;
    private Long customerId;
    private String userRequirement;

    public Long getConversationId() { return conversationId; }
    public void setConversationId(Long conversationId) { this.conversationId = conversationId; }
    public Long getAudioRecordId() { return audioRecordId; }
    public void setAudioRecordId(Long audioRecordId) { this.audioRecordId = audioRecordId; }
    public Long getCustomerId() { return customerId; }
    public void setCustomerId(Long customerId) { this.customerId = customerId; }
    public String getUserRequirement() { return userRequirement; }
    public void setUserRequirement(String userRequirement) { this.userRequirement = userRequirement; }
}
