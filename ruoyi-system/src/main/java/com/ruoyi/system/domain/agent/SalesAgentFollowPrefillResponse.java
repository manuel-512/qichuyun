package com.ruoyi.system.domain.agent;

/**
 * Prefill data for completing an Agent follow todo as a customer follow record.
 */
public class SalesAgentFollowPrefillResponse
{
    private boolean success;
    private Long customerId;
    private String customerName;
    private Long todoId;
    private Long actionLogId;
    private Integer followType;
    private String followContent;
    private String todoContent;
    private String errorCode;
    private String errorMessage;

    public boolean isSuccess() { return success; }
    public void setSuccess(boolean success) { this.success = success; }
    public Long getCustomerId() { return customerId; }
    public void setCustomerId(Long customerId) { this.customerId = customerId; }
    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }
    public Long getTodoId() { return todoId; }
    public void setTodoId(Long todoId) { this.todoId = todoId; }
    public Long getActionLogId() { return actionLogId; }
    public void setActionLogId(Long actionLogId) { this.actionLogId = actionLogId; }
    public Integer getFollowType() { return followType; }
    public void setFollowType(Integer followType) { this.followType = followType; }
    public String getFollowContent() { return followContent; }
    public void setFollowContent(String followContent) { this.followContent = followContent; }
    public String getTodoContent() { return todoContent; }
    public void setTodoContent(String todoContent) { this.todoContent = todoContent; }
    public String getErrorCode() { return errorCode; }
    public void setErrorCode(String errorCode) { this.errorCode = errorCode; }
    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
}
