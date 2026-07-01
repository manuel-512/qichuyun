package com.ruoyi.system.domain;

import com.ruoyi.common.core.domain.BaseEntity;

public class CustomerLedgerImportSource extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long sourceId;
    private Long batchId;
    private Long customerId;
    private Long followRecordId;
    private String sourceFileHash;
    private String sourceSheet;
    private Integer sourceRow;
    private String sourceSegmentHash;
    private String sourceType;

    public Long getSourceId() { return sourceId; }
    public void setSourceId(Long sourceId) { this.sourceId = sourceId; }
    public Long getBatchId() { return batchId; }
    public void setBatchId(Long batchId) { this.batchId = batchId; }
    public Long getCustomerId() { return customerId; }
    public void setCustomerId(Long customerId) { this.customerId = customerId; }
    public Long getFollowRecordId() { return followRecordId; }
    public void setFollowRecordId(Long followRecordId) { this.followRecordId = followRecordId; }
    public String getSourceFileHash() { return sourceFileHash; }
    public void setSourceFileHash(String sourceFileHash) { this.sourceFileHash = sourceFileHash; }
    public String getSourceSheet() { return sourceSheet; }
    public void setSourceSheet(String sourceSheet) { this.sourceSheet = sourceSheet; }
    public Integer getSourceRow() { return sourceRow; }
    public void setSourceRow(Integer sourceRow) { this.sourceRow = sourceRow; }
    public String getSourceSegmentHash() { return sourceSegmentHash; }
    public void setSourceSegmentHash(String sourceSegmentHash) { this.sourceSegmentHash = sourceSegmentHash; }
    public String getSourceType() { return sourceType; }
    public void setSourceType(String sourceType) { this.sourceType = sourceType; }
}
