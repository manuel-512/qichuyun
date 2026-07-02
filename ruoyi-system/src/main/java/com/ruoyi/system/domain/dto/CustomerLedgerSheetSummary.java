package com.ruoyi.system.domain.dto;

import java.util.ArrayList;
import java.util.List;

public class CustomerLedgerSheetSummary
{
    private String sheetName;
    private Boolean sourceSheet;
    private Boolean masterSheet;
    private Integer headerRow;
    private Integer headerCount;
    private Integer dataRows;
    private Integer validRows;
    private Integer skippedInstructionRows;
    private Integer blankKeyRows;
    private List<String> unknownHeaders = new ArrayList<>();

    public String getSheetName() { return sheetName; }
    public void setSheetName(String sheetName) { this.sheetName = sheetName; }
    public Boolean getSourceSheet() { return sourceSheet; }
    public void setSourceSheet(Boolean sourceSheet) { this.sourceSheet = sourceSheet; }
    public Boolean getMasterSheet() { return masterSheet; }
    public void setMasterSheet(Boolean masterSheet) { this.masterSheet = masterSheet; }
    public Integer getHeaderRow() { return headerRow; }
    public void setHeaderRow(Integer headerRow) { this.headerRow = headerRow; }
    public Integer getHeaderCount() { return headerCount; }
    public void setHeaderCount(Integer headerCount) { this.headerCount = headerCount; }
    public Integer getDataRows() { return dataRows; }
    public void setDataRows(Integer dataRows) { this.dataRows = dataRows; }
    public Integer getValidRows() { return validRows; }
    public void setValidRows(Integer validRows) { this.validRows = validRows; }
    public Integer getSkippedInstructionRows() { return skippedInstructionRows; }
    public void setSkippedInstructionRows(Integer skippedInstructionRows) { this.skippedInstructionRows = skippedInstructionRows; }
    public Integer getBlankKeyRows() { return blankKeyRows; }
    public void setBlankKeyRows(Integer blankKeyRows) { this.blankKeyRows = blankKeyRows; }
    public List<String> getUnknownHeaders() { return unknownHeaders; }
    public void setUnknownHeaders(List<String> unknownHeaders) { this.unknownHeaders = unknownHeaders; }
}
