package com.ruoyi.system.domain;

import com.ruoyi.common.core.domain.BaseEntity;

/**
 * Enterprise profile filled from official pages, public search pages, or pasted text.
 */
public class FactoryLeadProfile extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long id;
    private Long leadId;
    private String companyName;
    private String unifiedCreditCode;
    private String legalPerson;
    private String registeredCapital;
    private String establishedDate;
    private String businessStatus;
    private String registeredAddress;
    private String businessScope;
    private String confirmedIndustry;
    private String companyType;
    private String contactPerson;
    private String contactPhone;
    private String website;
    private String email;
    private String sourceUrl;
    private String rawText;
    private String aiParseResult;
    private Integer confirmed;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getLeadId() { return leadId; }
    public void setLeadId(Long leadId) { this.leadId = leadId; }
    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }
    public String getUnifiedCreditCode() { return unifiedCreditCode; }
    public void setUnifiedCreditCode(String unifiedCreditCode) { this.unifiedCreditCode = unifiedCreditCode; }
    public String getLegalPerson() { return legalPerson; }
    public void setLegalPerson(String legalPerson) { this.legalPerson = legalPerson; }
    public String getRegisteredCapital() { return registeredCapital; }
    public void setRegisteredCapital(String registeredCapital) { this.registeredCapital = registeredCapital; }
    public String getEstablishedDate() { return establishedDate; }
    public void setEstablishedDate(String establishedDate) { this.establishedDate = establishedDate; }
    public String getBusinessStatus() { return businessStatus; }
    public void setBusinessStatus(String businessStatus) { this.businessStatus = businessStatus; }
    public String getRegisteredAddress() { return registeredAddress; }
    public void setRegisteredAddress(String registeredAddress) { this.registeredAddress = registeredAddress; }
    public String getBusinessScope() { return businessScope; }
    public void setBusinessScope(String businessScope) { this.businessScope = businessScope; }
    public String getConfirmedIndustry() { return confirmedIndustry; }
    public void setConfirmedIndustry(String confirmedIndustry) { this.confirmedIndustry = confirmedIndustry; }
    public String getCompanyType() { return companyType; }
    public void setCompanyType(String companyType) { this.companyType = companyType; }
    public String getContactPerson() { return contactPerson; }
    public void setContactPerson(String contactPerson) { this.contactPerson = contactPerson; }
    public String getContactPhone() { return contactPhone; }
    public void setContactPhone(String contactPhone) { this.contactPhone = contactPhone; }
    public String getWebsite() { return website; }
    public void setWebsite(String website) { this.website = website; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getSourceUrl() { return sourceUrl; }
    public void setSourceUrl(String sourceUrl) { this.sourceUrl = sourceUrl; }
    public String getRawText() { return rawText; }
    public void setRawText(String rawText) { this.rawText = rawText; }
    public String getAiParseResult() { return aiParseResult; }
    public void setAiParseResult(String aiParseResult) { this.aiParseResult = aiParseResult; }
    public Integer getConfirmed() { return confirmed; }
    public void setConfirmed(Integer confirmed) { this.confirmed = confirmed; }
}
