package com.ruoyi.system.domain.dto;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class CustomerLedgerImportPreview
{
    private String token;
    private String fileName;
    private String fileHash;
    private Integer sheetCount;
    private Integer sourceSheetCount;
    private Integer skippedSheetCount;
    private Integer masterRows;
    private Integer personRows;
    private Integer validCustomerRows;
    private Integer skippedInstructionRows;
    private Integer blankKeyRows;
    private Integer roughMatchedPersonRows;
    private Integer roughUnmatchedPersonRows;
    private Integer roughAmbiguousPersonRows;
    private Integer mergeMatchedPersonRows;
    private Integer mergeUnmatchedPersonRows;
    private Integer mergeAmbiguousPersonRows;
    private Integer fillableFieldCount;
    private Integer sameFieldCount;
    private Integer conflictFieldCount;
    private Integer estimatedFollowRecords;
    private Integer estimatedVisitRecords;
    private Integer estimatedPhoneFollowRecords;
    private Integer estimatedSituationVisitRecords;
    private Integer estimatedOtherFollowRecords;
    private Integer followSegmentsWithDate;
    private Integer rowsWithLastFollowTime;
    private Integer rowsWithUncertainFollowDate;
    private Integer uniqueFollowSegmentCount;
    private Integer duplicateFollowSegmentCount;
    private String latestFollowDate;
    private Integer warningCount;
    private Integer errorCount;
    private Boolean issuesTruncated;
    private Map<String, Integer> fieldCoverage = new LinkedHashMap<>();
    private Map<String, Integer> fillableFields = new LinkedHashMap<>();
    private Map<String, Integer> sameFields = new LinkedHashMap<>();
    private Map<String, Integer> conflictFields = new LinkedHashMap<>();
    private Map<String, Integer> matchStrategies = new LinkedHashMap<>();
    private Map<String, Map<String, Integer>> domains = new LinkedHashMap<>();
    private List<CustomerLedgerSheetSummary> sheets = new ArrayList<>();
    private List<CustomerLedgerImportPreviewIssue> issues = new ArrayList<>();
    private Map<String, Object> summary = new LinkedHashMap<>();

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public String getFileHash() { return fileHash; }
    public void setFileHash(String fileHash) { this.fileHash = fileHash; }
    public Integer getSheetCount() { return sheetCount; }
    public void setSheetCount(Integer sheetCount) { this.sheetCount = sheetCount; }
    public Integer getSourceSheetCount() { return sourceSheetCount; }
    public void setSourceSheetCount(Integer sourceSheetCount) { this.sourceSheetCount = sourceSheetCount; }
    public Integer getSkippedSheetCount() { return skippedSheetCount; }
    public void setSkippedSheetCount(Integer skippedSheetCount) { this.skippedSheetCount = skippedSheetCount; }
    public Integer getMasterRows() { return masterRows; }
    public void setMasterRows(Integer masterRows) { this.masterRows = masterRows; }
    public Integer getPersonRows() { return personRows; }
    public void setPersonRows(Integer personRows) { this.personRows = personRows; }
    public Integer getValidCustomerRows() { return validCustomerRows; }
    public void setValidCustomerRows(Integer validCustomerRows) { this.validCustomerRows = validCustomerRows; }
    public Integer getSkippedInstructionRows() { return skippedInstructionRows; }
    public void setSkippedInstructionRows(Integer skippedInstructionRows) { this.skippedInstructionRows = skippedInstructionRows; }
    public Integer getBlankKeyRows() { return blankKeyRows; }
    public void setBlankKeyRows(Integer blankKeyRows) { this.blankKeyRows = blankKeyRows; }
    public Integer getRoughMatchedPersonRows() { return roughMatchedPersonRows; }
    public void setRoughMatchedPersonRows(Integer roughMatchedPersonRows) { this.roughMatchedPersonRows = roughMatchedPersonRows; }
    public Integer getRoughUnmatchedPersonRows() { return roughUnmatchedPersonRows; }
    public void setRoughUnmatchedPersonRows(Integer roughUnmatchedPersonRows) { this.roughUnmatchedPersonRows = roughUnmatchedPersonRows; }
    public Integer getRoughAmbiguousPersonRows() { return roughAmbiguousPersonRows; }
    public void setRoughAmbiguousPersonRows(Integer roughAmbiguousPersonRows) { this.roughAmbiguousPersonRows = roughAmbiguousPersonRows; }
    public Integer getMergeMatchedPersonRows() { return mergeMatchedPersonRows; }
    public void setMergeMatchedPersonRows(Integer mergeMatchedPersonRows) { this.mergeMatchedPersonRows = mergeMatchedPersonRows; }
    public Integer getMergeUnmatchedPersonRows() { return mergeUnmatchedPersonRows; }
    public void setMergeUnmatchedPersonRows(Integer mergeUnmatchedPersonRows) { this.mergeUnmatchedPersonRows = mergeUnmatchedPersonRows; }
    public Integer getMergeAmbiguousPersonRows() { return mergeAmbiguousPersonRows; }
    public void setMergeAmbiguousPersonRows(Integer mergeAmbiguousPersonRows) { this.mergeAmbiguousPersonRows = mergeAmbiguousPersonRows; }
    public Integer getFillableFieldCount() { return fillableFieldCount; }
    public void setFillableFieldCount(Integer fillableFieldCount) { this.fillableFieldCount = fillableFieldCount; }
    public Integer getSameFieldCount() { return sameFieldCount; }
    public void setSameFieldCount(Integer sameFieldCount) { this.sameFieldCount = sameFieldCount; }
    public Integer getConflictFieldCount() { return conflictFieldCount; }
    public void setConflictFieldCount(Integer conflictFieldCount) { this.conflictFieldCount = conflictFieldCount; }
    public Integer getEstimatedFollowRecords() { return estimatedFollowRecords; }
    public void setEstimatedFollowRecords(Integer estimatedFollowRecords) { this.estimatedFollowRecords = estimatedFollowRecords; }
    public Integer getEstimatedVisitRecords() { return estimatedVisitRecords; }
    public void setEstimatedVisitRecords(Integer estimatedVisitRecords) { this.estimatedVisitRecords = estimatedVisitRecords; }
    public Integer getEstimatedPhoneFollowRecords() { return estimatedPhoneFollowRecords; }
    public void setEstimatedPhoneFollowRecords(Integer estimatedPhoneFollowRecords) { this.estimatedPhoneFollowRecords = estimatedPhoneFollowRecords; }
    public Integer getEstimatedSituationVisitRecords() { return estimatedSituationVisitRecords; }
    public void setEstimatedSituationVisitRecords(Integer estimatedSituationVisitRecords) { this.estimatedSituationVisitRecords = estimatedSituationVisitRecords; }
    public Integer getEstimatedOtherFollowRecords() { return estimatedOtherFollowRecords; }
    public void setEstimatedOtherFollowRecords(Integer estimatedOtherFollowRecords) { this.estimatedOtherFollowRecords = estimatedOtherFollowRecords; }
    public Integer getFollowSegmentsWithDate() { return followSegmentsWithDate; }
    public void setFollowSegmentsWithDate(Integer followSegmentsWithDate) { this.followSegmentsWithDate = followSegmentsWithDate; }
    public Integer getRowsWithLastFollowTime() { return rowsWithLastFollowTime; }
    public void setRowsWithLastFollowTime(Integer rowsWithLastFollowTime) { this.rowsWithLastFollowTime = rowsWithLastFollowTime; }
    public Integer getRowsWithUncertainFollowDate() { return rowsWithUncertainFollowDate; }
    public void setRowsWithUncertainFollowDate(Integer rowsWithUncertainFollowDate) { this.rowsWithUncertainFollowDate = rowsWithUncertainFollowDate; }
    public Integer getUniqueFollowSegmentCount() { return uniqueFollowSegmentCount; }
    public void setUniqueFollowSegmentCount(Integer uniqueFollowSegmentCount) { this.uniqueFollowSegmentCount = uniqueFollowSegmentCount; }
    public Integer getDuplicateFollowSegmentCount() { return duplicateFollowSegmentCount; }
    public void setDuplicateFollowSegmentCount(Integer duplicateFollowSegmentCount) { this.duplicateFollowSegmentCount = duplicateFollowSegmentCount; }
    public String getLatestFollowDate() { return latestFollowDate; }
    public void setLatestFollowDate(String latestFollowDate) { this.latestFollowDate = latestFollowDate; }
    public Integer getWarningCount() { return warningCount; }
    public void setWarningCount(Integer warningCount) { this.warningCount = warningCount; }
    public Integer getErrorCount() { return errorCount; }
    public void setErrorCount(Integer errorCount) { this.errorCount = errorCount; }
    public Boolean getIssuesTruncated() { return issuesTruncated; }
    public void setIssuesTruncated(Boolean issuesTruncated) { this.issuesTruncated = issuesTruncated; }
    public Map<String, Integer> getFieldCoverage() { return fieldCoverage; }
    public void setFieldCoverage(Map<String, Integer> fieldCoverage) { this.fieldCoverage = fieldCoverage; }
    public Map<String, Integer> getFillableFields() { return fillableFields; }
    public void setFillableFields(Map<String, Integer> fillableFields) { this.fillableFields = fillableFields; }
    public Map<String, Integer> getSameFields() { return sameFields; }
    public void setSameFields(Map<String, Integer> sameFields) { this.sameFields = sameFields; }
    public Map<String, Integer> getConflictFields() { return conflictFields; }
    public void setConflictFields(Map<String, Integer> conflictFields) { this.conflictFields = conflictFields; }
    public Map<String, Integer> getMatchStrategies() { return matchStrategies; }
    public void setMatchStrategies(Map<String, Integer> matchStrategies) { this.matchStrategies = matchStrategies; }
    public Map<String, Map<String, Integer>> getDomains() { return domains; }
    public void setDomains(Map<String, Map<String, Integer>> domains) { this.domains = domains; }
    public List<CustomerLedgerSheetSummary> getSheets() { return sheets; }
    public void setSheets(List<CustomerLedgerSheetSummary> sheets) { this.sheets = sheets; }
    public List<CustomerLedgerImportPreviewIssue> getIssues() { return issues; }
    public void setIssues(List<CustomerLedgerImportPreviewIssue> issues) { this.issues = issues; }
    public Map<String, Object> getSummary() { return summary; }
    public void setSummary(Map<String, Object> summary) { this.summary = summary; }
}
