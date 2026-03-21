package com.ruoyi.system.domain;

import java.math.BigDecimal;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 企业画像对象 operation_company_profile
 *
 * @author 阿然
 */
public class OperationCompanyProfile extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long id;

    private String companyName;

    private String companyNameStd;

    private String regionHint;

    private String industryHint;

    private String disambiguationStatus;

    private Integer sourceCount;

    private Long latestInteractionId;

    private BigDecimal confidenceScore;

    private String thirdSource;

    private String thirdSyncStatus;

    private java.util.Date thirdSyncTime;

    private String creditCode;

    private String legalPerson;

    private java.util.Date establishDate;

    private String registerStatus;

    private String registeredCapital;

    private String enterpriseType;

    private String riskLevel;

    private String riskTags;

    public Long getId()
    {
        return id;
    }

    public void setId(Long id)
    {
        this.id = id;
    }

    public String getCompanyName()
    {
        return companyName;
    }

    public void setCompanyName(String companyName)
    {
        this.companyName = companyName;
    }

    public String getCompanyNameStd()
    {
        return companyNameStd;
    }

    public void setCompanyNameStd(String companyNameStd)
    {
        this.companyNameStd = companyNameStd;
    }

    public String getRegionHint()
    {
        return regionHint;
    }

    public void setRegionHint(String regionHint)
    {
        this.regionHint = regionHint;
    }

    public String getIndustryHint()
    {
        return industryHint;
    }

    public void setIndustryHint(String industryHint)
    {
        this.industryHint = industryHint;
    }

    public String getDisambiguationStatus()
    {
        return disambiguationStatus;
    }

    public void setDisambiguationStatus(String disambiguationStatus)
    {
        this.disambiguationStatus = disambiguationStatus;
    }

    public Integer getSourceCount()
    {
        return sourceCount;
    }

    public void setSourceCount(Integer sourceCount)
    {
        this.sourceCount = sourceCount;
    }

    public Long getLatestInteractionId()
    {
        return latestInteractionId;
    }

    public void setLatestInteractionId(Long latestInteractionId)
    {
        this.latestInteractionId = latestInteractionId;
    }

    public BigDecimal getConfidenceScore()
    {
        return confidenceScore;
    }

    public void setConfidenceScore(BigDecimal confidenceScore)
    {
        this.confidenceScore = confidenceScore;
    }

    public String getThirdSource()
    {
        return thirdSource;
    }

    public void setThirdSource(String thirdSource)
    {
        this.thirdSource = thirdSource;
    }

    public String getThirdSyncStatus()
    {
        return thirdSyncStatus;
    }

    public void setThirdSyncStatus(String thirdSyncStatus)
    {
        this.thirdSyncStatus = thirdSyncStatus;
    }

    public java.util.Date getThirdSyncTime()
    {
        return thirdSyncTime;
    }

    public void setThirdSyncTime(java.util.Date thirdSyncTime)
    {
        this.thirdSyncTime = thirdSyncTime;
    }

    public String getCreditCode()
    {
        return creditCode;
    }

    public void setCreditCode(String creditCode)
    {
        this.creditCode = creditCode;
    }

    public String getLegalPerson()
    {
        return legalPerson;
    }

    public void setLegalPerson(String legalPerson)
    {
        this.legalPerson = legalPerson;
    }

    public java.util.Date getEstablishDate()
    {
        return establishDate;
    }

    public void setEstablishDate(java.util.Date establishDate)
    {
        this.establishDate = establishDate;
    }

    public String getRegisterStatus()
    {
        return registerStatus;
    }

    public void setRegisterStatus(String registerStatus)
    {
        this.registerStatus = registerStatus;
    }

    public String getRegisteredCapital()
    {
        return registeredCapital;
    }

    public void setRegisteredCapital(String registeredCapital)
    {
        this.registeredCapital = registeredCapital;
    }

    public String getEnterpriseType()
    {
        return enterpriseType;
    }

    public void setEnterpriseType(String enterpriseType)
    {
        this.enterpriseType = enterpriseType;
    }

    public String getRiskLevel()
    {
        return riskLevel;
    }

    public void setRiskLevel(String riskLevel)
    {
        this.riskLevel = riskLevel;
    }

    public String getRiskTags()
    {
        return riskTags;
    }

    public void setRiskTags(String riskTags)
    {
        this.riskTags = riskTags;
    }
}
