package com.ruoyi.system.domain.dto;

import java.util.LinkedHashMap;
import java.util.Map;

public class CustomerLedgerImportCommitRequest
{
    private String token;
    private Boolean auditOnly = true;
    private String remark;
    private String mergeConflictStrategy = "KEEP_MASTER";
    private Map<String, String> fieldConflictStrategies = new LinkedHashMap<>();

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }
    public Boolean getAuditOnly() { return auditOnly; }
    public void setAuditOnly(Boolean auditOnly) { this.auditOnly = auditOnly; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
    public String getMergeConflictStrategy() { return mergeConflictStrategy; }
    public void setMergeConflictStrategy(String mergeConflictStrategy) { this.mergeConflictStrategy = mergeConflictStrategy; }
    public Map<String, String> getFieldConflictStrategies() { return fieldConflictStrategies; }
    public void setFieldConflictStrategies(Map<String, String> fieldConflictStrategies) { this.fieldConflictStrategies = fieldConflictStrategies; }
}
