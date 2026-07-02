package com.ruoyi.system.domain;

import com.ruoyi.common.core.domain.BaseEntity;

public class SalesControlImportBatch extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long batchId;
    private Long projectId;
    private String fileName;
    private Integer totalBuildings;
    private Integer totalSpaces;
    private Integer issueCount;
    private Long operatorId;
    private String operatorName;
    private String status;
    private byte[] templateSnapshot;
    private String templateContentType;

    public Long getBatchId() { return batchId; }
    public void setBatchId(Long batchId) { this.batchId = batchId; }
    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public Integer getTotalBuildings() { return totalBuildings; }
    public void setTotalBuildings(Integer totalBuildings) { this.totalBuildings = totalBuildings; }
    public Integer getTotalSpaces() { return totalSpaces; }
    public void setTotalSpaces(Integer totalSpaces) { this.totalSpaces = totalSpaces; }
    public Integer getIssueCount() { return issueCount; }
    public void setIssueCount(Integer issueCount) { this.issueCount = issueCount; }
    public Long getOperatorId() { return operatorId; }
    public void setOperatorId(Long operatorId) { this.operatorId = operatorId; }
    public String getOperatorName() { return operatorName; }
    public void setOperatorName(String operatorName) { this.operatorName = operatorName; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public byte[] getTemplateSnapshot() { return templateSnapshot; }
    public void setTemplateSnapshot(byte[] templateSnapshot) { this.templateSnapshot = templateSnapshot; }
    public String getTemplateContentType() { return templateContentType; }
    public void setTemplateContentType(String templateContentType) { this.templateContentType = templateContentType; }
}
