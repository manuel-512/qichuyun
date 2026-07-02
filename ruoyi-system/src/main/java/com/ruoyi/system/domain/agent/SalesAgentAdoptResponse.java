package com.ruoyi.system.domain.agent;

/**
 * Sales Agent adoption response.
 */
public class SalesAgentAdoptResponse
{
    private boolean success;
    private Long runId;
    private String runNo;
    private Long actionLogId;
    private Long approvalId;
    private String approvalStatus;
    private Long todoId;
    private boolean todoCreated;
    private boolean todoUpdated;
    private String feedbackReason;
    private String feedbackReasonText;
    private String errorCode;
    private String errorMessage;

    public boolean isSuccess() { return success; }
    public void setSuccess(boolean success) { this.success = success; }
    public Long getRunId() { return runId; }
    public void setRunId(Long runId) { this.runId = runId; }
    public String getRunNo() { return runNo; }
    public void setRunNo(String runNo) { this.runNo = runNo; }
    public Long getActionLogId() { return actionLogId; }
    public void setActionLogId(Long actionLogId) { this.actionLogId = actionLogId; }
    public Long getApprovalId() { return approvalId; }
    public void setApprovalId(Long approvalId) { this.approvalId = approvalId; }
    public String getApprovalStatus() { return approvalStatus; }
    public void setApprovalStatus(String approvalStatus) { this.approvalStatus = approvalStatus; }
    public Long getTodoId() { return todoId; }
    public void setTodoId(Long todoId) { this.todoId = todoId; }
    public boolean isTodoCreated() { return todoCreated; }
    public void setTodoCreated(boolean todoCreated) { this.todoCreated = todoCreated; }
    public boolean isTodoUpdated() { return todoUpdated; }
    public void setTodoUpdated(boolean todoUpdated) { this.todoUpdated = todoUpdated; }
    public String getFeedbackReason() { return feedbackReason; }
    public void setFeedbackReason(String feedbackReason) { this.feedbackReason = feedbackReason; }
    public String getFeedbackReasonText() { return feedbackReasonText; }
    public void setFeedbackReasonText(String feedbackReasonText) { this.feedbackReasonText = feedbackReasonText; }
    public String getErrorCode() { return errorCode; }
    public void setErrorCode(String errorCode) { this.errorCode = errorCode; }
    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
}
