package com.ruoyi.system.domain;

import com.ruoyi.common.core.domain.BaseEntity;

public class CustomerLedgerImportBatch extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long batchId;
    private String previewToken;
    private String fileName;
    private String fileHash;
    private Integer totalRows;
    private Integer masterRows;
    private Integer personRows;
    private Integer validRows;
    private Integer skippedRows;
    private Integer warningCount;
    private Integer errorCount;
    private Integer successCount;
    private Integer insertCount;
    private Integer updateCount;
    private Integer failureCount;
    private Integer followRecordCount;
    private Integer visitRecordCount;
    private Long operatorId;
    private String operatorName;
    private String status;

    public Long getBatchId() { return batchId; }
    public void setBatchId(Long batchId) { this.batchId = batchId; }
    public String getPreviewToken() { return previewToken; }
    public void setPreviewToken(String previewToken) { this.previewToken = previewToken; }
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public String getFileHash() { return fileHash; }
    public void setFileHash(String fileHash) { this.fileHash = fileHash; }
    public Integer getTotalRows() { return totalRows; }
    public void setTotalRows(Integer totalRows) { this.totalRows = totalRows; }
    public Integer getMasterRows() { return masterRows; }
    public void setMasterRows(Integer masterRows) { this.masterRows = masterRows; }
    public Integer getPersonRows() { return personRows; }
    public void setPersonRows(Integer personRows) { this.personRows = personRows; }
    public Integer getValidRows() { return validRows; }
    public void setValidRows(Integer validRows) { this.validRows = validRows; }
    public Integer getSkippedRows() { return skippedRows; }
    public void setSkippedRows(Integer skippedRows) { this.skippedRows = skippedRows; }
    public Integer getWarningCount() { return warningCount; }
    public void setWarningCount(Integer warningCount) { this.warningCount = warningCount; }
    public Integer getErrorCount() { return errorCount; }
    public void setErrorCount(Integer errorCount) { this.errorCount = errorCount; }
    public Integer getSuccessCount() { return successCount; }
    public void setSuccessCount(Integer successCount) { this.successCount = successCount; }
    public Integer getInsertCount() { return insertCount; }
    public void setInsertCount(Integer insertCount) { this.insertCount = insertCount; }
    public Integer getUpdateCount() { return updateCount; }
    public void setUpdateCount(Integer updateCount) { this.updateCount = updateCount; }
    public Integer getFailureCount() { return failureCount; }
    public void setFailureCount(Integer failureCount) { this.failureCount = failureCount; }
    public Integer getFollowRecordCount() { return followRecordCount; }
    public void setFollowRecordCount(Integer followRecordCount) { this.followRecordCount = followRecordCount; }
    public Integer getVisitRecordCount() { return visitRecordCount; }
    public void setVisitRecordCount(Integer visitRecordCount) { this.visitRecordCount = visitRecordCount; }
    public Long getOperatorId() { return operatorId; }
    public void setOperatorId(Long operatorId) { this.operatorId = operatorId; }
    public String getOperatorName() { return operatorName; }
    public void setOperatorName(String operatorName) { this.operatorName = operatorName; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
