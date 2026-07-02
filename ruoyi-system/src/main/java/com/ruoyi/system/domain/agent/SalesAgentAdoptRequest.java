package com.ruoyi.system.domain.agent;

/**
 * Sales Agent adoption request.
 */
public class SalesAgentAdoptRequest
{
    private Long runId;
    private Long conversationId;
    private Long customerId;
    private String actionType;
    private String title;
    private String content;
    private String feedbackReason;
    private String feedbackReasonText;
    private String sourceType;
    private String sourcePayload;
    private boolean createTodo;

    public Long getRunId() { return runId; }
    public void setRunId(Long runId) { this.runId = runId; }
    public Long getConversationId() { return conversationId; }
    public void setConversationId(Long conversationId) { this.conversationId = conversationId; }
    public Long getCustomerId() { return customerId; }
    public void setCustomerId(Long customerId) { this.customerId = customerId; }
    public String getActionType() { return actionType; }
    public void setActionType(String actionType) { this.actionType = actionType; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getFeedbackReason() { return feedbackReason; }
    public void setFeedbackReason(String feedbackReason) { this.feedbackReason = feedbackReason; }
    public String getFeedbackReasonText() { return feedbackReasonText; }
    public void setFeedbackReasonText(String feedbackReasonText) { this.feedbackReasonText = feedbackReasonText; }
    public String getSourceType() { return sourceType; }
    public void setSourceType(String sourceType) { this.sourceType = sourceType; }
    public String getSourcePayload() { return sourcePayload; }
    public void setSourcePayload(String sourcePayload) { this.sourcePayload = sourcePayload; }
    public boolean isCreateTodo() { return createTodo; }
    public void setCreateTodo(boolean createTodo) { this.createTodo = createTodo; }
}
