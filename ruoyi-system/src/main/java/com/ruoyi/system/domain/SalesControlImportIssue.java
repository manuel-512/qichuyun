package com.ruoyi.system.domain;

import com.ruoyi.common.core.domain.BaseEntity;

public class SalesControlImportIssue extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long issueId;
    private Long batchId;
    private String issueType;
    private String severity;
    private String sourceCell;
    private String rawText;
    private String message;

    public Long getIssueId() { return issueId; }
    public void setIssueId(Long issueId) { this.issueId = issueId; }
    public Long getBatchId() { return batchId; }
    public void setBatchId(Long batchId) { this.batchId = batchId; }
    public String getIssueType() { return issueType; }
    public void setIssueType(String issueType) { this.issueType = issueType; }
    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }
    public String getSourceCell() { return sourceCell; }
    public void setSourceCell(String sourceCell) { this.sourceCell = sourceCell; }
    public String getRawText() { return rawText; }
    public void setRawText(String rawText) { this.rawText = rawText; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
}
