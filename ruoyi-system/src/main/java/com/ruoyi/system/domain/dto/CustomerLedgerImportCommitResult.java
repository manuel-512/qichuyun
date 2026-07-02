package com.ruoyi.system.domain.dto;

public class CustomerLedgerImportCommitResult
{
    private Long batchId;
    private String token;
    private String status;
    private Integer issueCount;
    private Integer warningCount;
    private Integer errorCount;
    private Integer estimatedFollowRecords;
    private Integer estimatedVisitRecords;
    private Boolean customerWriteEnabled;
    private Integer successCount;
    private Integer insertCount;
    private Integer updateCount;
    private Integer failureCount;
    private String message;

    public Long getBatchId() { return batchId; }
    public void setBatchId(Long batchId) { this.batchId = batchId; }
    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Integer getIssueCount() { return issueCount; }
    public void setIssueCount(Integer issueCount) { this.issueCount = issueCount; }
    public Integer getWarningCount() { return warningCount; }
    public void setWarningCount(Integer warningCount) { this.warningCount = warningCount; }
    public Integer getErrorCount() { return errorCount; }
    public void setErrorCount(Integer errorCount) { this.errorCount = errorCount; }
    public Integer getEstimatedFollowRecords() { return estimatedFollowRecords; }
    public void setEstimatedFollowRecords(Integer estimatedFollowRecords) { this.estimatedFollowRecords = estimatedFollowRecords; }
    public Integer getEstimatedVisitRecords() { return estimatedVisitRecords; }
    public void setEstimatedVisitRecords(Integer estimatedVisitRecords) { this.estimatedVisitRecords = estimatedVisitRecords; }
    public Boolean getCustomerWriteEnabled() { return customerWriteEnabled; }
    public void setCustomerWriteEnabled(Boolean customerWriteEnabled) { this.customerWriteEnabled = customerWriteEnabled; }
    public Integer getSuccessCount() { return successCount; }
    public void setSuccessCount(Integer successCount) { this.successCount = successCount; }
    public Integer getInsertCount() { return insertCount; }
    public void setInsertCount(Integer insertCount) { this.insertCount = insertCount; }
    public Integer getUpdateCount() { return updateCount; }
    public void setUpdateCount(Integer updateCount) { this.updateCount = updateCount; }
    public Integer getFailureCount() { return failureCount; }
    public void setFailureCount(Integer failureCount) { this.failureCount = failureCount; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
}
