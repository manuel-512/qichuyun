package com.ruoyi.system.domain.dto;

/**
 * Request for parsing enterprise profile text copied from a public page.
 */
public class FactoryLeadProfileParseRequest
{
    private Long leadId;
    private String sourceUrl;
    private String rawText;

    public Long getLeadId() { return leadId; }
    public void setLeadId(Long leadId) { this.leadId = leadId; }
    public String getSourceUrl() { return sourceUrl; }
    public void setSourceUrl(String sourceUrl) { this.sourceUrl = sourceUrl; }
    public String getRawText() { return rawText; }
    public void setRawText(String rawText) { this.rawText = rawText; }
}
