package com.ruoyi.system.domain.dto;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.ruoyi.system.domain.SalesControlBuilding;
import com.ruoyi.system.domain.SalesControlImportIssue;
import com.ruoyi.system.domain.SalesControlSpace;

public class SalesControlImportPreview
{
    private String fileName;
    private String importType;
    private List<SalesControlBuilding> buildings = new ArrayList<>();
    private List<SalesControlSpace> spaces = new ArrayList<>();
    private List<SalesControlImportIssue> issues = new ArrayList<>();
    private Map<String, Object> summary = new HashMap<>();
    private byte[] templateSnapshot;
    private String templateContentType;

    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public String getImportType() { return importType; }
    public void setImportType(String importType) { this.importType = importType; }
    public List<SalesControlBuilding> getBuildings() { return buildings; }
    public void setBuildings(List<SalesControlBuilding> buildings) { this.buildings = buildings; }
    public List<SalesControlSpace> getSpaces() { return spaces; }
    public void setSpaces(List<SalesControlSpace> spaces) { this.spaces = spaces; }
    public List<SalesControlImportIssue> getIssues() { return issues; }
    public void setIssues(List<SalesControlImportIssue> issues) { this.issues = issues; }
    public Map<String, Object> getSummary() { return summary; }
    public void setSummary(Map<String, Object> summary) { this.summary = summary; }
    public byte[] getTemplateSnapshot() { return templateSnapshot; }
    public void setTemplateSnapshot(byte[] templateSnapshot) { this.templateSnapshot = templateSnapshot; }
    public String getTemplateContentType() { return templateContentType; }
    public void setTemplateContentType(String templateContentType) { this.templateContentType = templateContentType; }
}
