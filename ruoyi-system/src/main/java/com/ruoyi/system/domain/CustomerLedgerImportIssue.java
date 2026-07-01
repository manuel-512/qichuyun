package com.ruoyi.system.domain;

import com.ruoyi.common.core.domain.BaseEntity;

public class CustomerLedgerImportIssue extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long issueId;
    private Long batchId;
    private String sourceSheet;
    private Integer sourceRow;
    private String fieldName;
    private String issueType;
    private String severity;
    private String sourceValueSummary;
    private String message;
    private String handlingSuggestion;
    private Integer resolved;

    public Long getIssueId() { return issueId; }
    public void setIssueId(Long issueId) { this.issueId = issueId; }
    public Long getBatchId() { return batchId; }
    public void setBatchId(Long batchId) { this.batchId = batchId; }
    public String getSourceSheet() { return sourceSheet; }
    public void setSourceSheet(String sourceSheet) { this.sourceSheet = sourceSheet; }
    public Integer getSourceRow() { return sourceRow; }
    public void setSourceRow(Integer sourceRow) { this.sourceRow = sourceRow; }
    public String getFieldName() { return fieldName; }
    public void setFieldName(String fieldName) { this.fieldName = fieldName; }
    public String getIssueType() { return issueType; }
    public void setIssueType(String issueType) { this.issueType = issueType; }
    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }
    public String getSourceValueSummary() { return sourceValueSummary; }
    public void setSourceValueSummary(String sourceValueSummary) { this.sourceValueSummary = sourceValueSummary; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public String getHandlingSuggestion() { return handlingSuggestion; }
    public void setHandlingSuggestion(String handlingSuggestion) { this.handlingSuggestion = handlingSuggestion; }
    public Integer getResolved() { return resolved; }
    public void setResolved(Integer resolved) { this.resolved = resolved; }
}
