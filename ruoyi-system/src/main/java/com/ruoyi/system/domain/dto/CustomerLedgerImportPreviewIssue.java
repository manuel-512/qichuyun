package com.ruoyi.system.domain.dto;

public class CustomerLedgerImportPreviewIssue
{
    private String sheetName;
    private Integer rowNumber;
    private String fieldName;
    private String level;
    private String issueType;
    private String message;
    private String valueSummary;

    public CustomerLedgerImportPreviewIssue()
    {
    }

    public CustomerLedgerImportPreviewIssue(String sheetName, Integer rowNumber, String fieldName, String level,
                                            String issueType, String message, String valueSummary)
    {
        this.sheetName = sheetName;
        this.rowNumber = rowNumber;
        this.fieldName = fieldName;
        this.level = level;
        this.issueType = issueType;
        this.message = message;
        this.valueSummary = valueSummary;
    }

    public String getSheetName() { return sheetName; }
    public void setSheetName(String sheetName) { this.sheetName = sheetName; }
    public Integer getRowNumber() { return rowNumber; }
    public void setRowNumber(Integer rowNumber) { this.rowNumber = rowNumber; }
    public String getFieldName() { return fieldName; }
    public void setFieldName(String fieldName) { this.fieldName = fieldName; }
    public String getLevel() { return level; }
    public void setLevel(String level) { this.level = level; }
    public String getIssueType() { return issueType; }
    public void setIssueType(String issueType) { this.issueType = issueType; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public String getValueSummary() { return valueSummary; }
    public void setValueSummary(String valueSummary) { this.valueSummary = valueSummary; }
}
