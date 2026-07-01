package com.ruoyi.system.domain.agent;

/**
 * Sales Agent closure metrics response.
 */
public class SalesAgentClosureMetricsResponse
{
    private boolean success;
    private Integer days;
    private Integer adoptedCount;
    private Integer adoptedCustomerCount;
    private Integer todoCreatedCount;
    private Integer todoCompletedCount;
    private Integer openTodoCount;
    private Integer todoCompletionRate;
    private Integer agentRunCount;
    private Integer agentRunSuccessCount;
    private Integer agentRunFailedCount;
    private Integer agentRunDisabledCount;
    private Integer agentRunSuccessRate;
    private Integer agentRunFailureRate;
    private Long averageLatencyMs;
    private String errorCode;
    private String errorMessage;

    public boolean isSuccess() { return success; }
    public void setSuccess(boolean success) { this.success = success; }
    public Integer getDays() { return days; }
    public void setDays(Integer days) { this.days = days; }
    public Integer getAdoptedCount() { return adoptedCount; }
    public void setAdoptedCount(Integer adoptedCount) { this.adoptedCount = adoptedCount; }
    public Integer getAdoptedCustomerCount() { return adoptedCustomerCount; }
    public void setAdoptedCustomerCount(Integer adoptedCustomerCount) { this.adoptedCustomerCount = adoptedCustomerCount; }
    public Integer getTodoCreatedCount() { return todoCreatedCount; }
    public void setTodoCreatedCount(Integer todoCreatedCount) { this.todoCreatedCount = todoCreatedCount; }
    public Integer getTodoCompletedCount() { return todoCompletedCount; }
    public void setTodoCompletedCount(Integer todoCompletedCount) { this.todoCompletedCount = todoCompletedCount; }
    public Integer getOpenTodoCount() { return openTodoCount; }
    public void setOpenTodoCount(Integer openTodoCount) { this.openTodoCount = openTodoCount; }
    public Integer getTodoCompletionRate() { return todoCompletionRate; }
    public void setTodoCompletionRate(Integer todoCompletionRate) { this.todoCompletionRate = todoCompletionRate; }
    public Integer getAgentRunCount() { return agentRunCount; }
    public void setAgentRunCount(Integer agentRunCount) { this.agentRunCount = agentRunCount; }
    public Integer getAgentRunSuccessCount() { return agentRunSuccessCount; }
    public void setAgentRunSuccessCount(Integer agentRunSuccessCount) { this.agentRunSuccessCount = agentRunSuccessCount; }
    public Integer getAgentRunFailedCount() { return agentRunFailedCount; }
    public void setAgentRunFailedCount(Integer agentRunFailedCount) { this.agentRunFailedCount = agentRunFailedCount; }
    public Integer getAgentRunDisabledCount() { return agentRunDisabledCount; }
    public void setAgentRunDisabledCount(Integer agentRunDisabledCount) { this.agentRunDisabledCount = agentRunDisabledCount; }
    public Integer getAgentRunSuccessRate() { return agentRunSuccessRate; }
    public void setAgentRunSuccessRate(Integer agentRunSuccessRate) { this.agentRunSuccessRate = agentRunSuccessRate; }
    public Integer getAgentRunFailureRate() { return agentRunFailureRate; }
    public void setAgentRunFailureRate(Integer agentRunFailureRate) { this.agentRunFailureRate = agentRunFailureRate; }
    public Long getAverageLatencyMs() { return averageLatencyMs; }
    public void setAverageLatencyMs(Long averageLatencyMs) { this.averageLatencyMs = averageLatencyMs; }
    public String getErrorCode() { return errorCode; }
    public void setErrorCode(String errorCode) { this.errorCode = errorCode; }
    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
}
