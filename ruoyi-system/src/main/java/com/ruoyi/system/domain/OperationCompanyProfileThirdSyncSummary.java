package com.ruoyi.system.domain;

/**
 * 企业第三方信息同步结果
 *
 * @author 阿然
 */
public class OperationCompanyProfileThirdSyncSummary
{
    private Integer scanCount;

    private Integer successCount;

    private Integer failCount;

    private Boolean includeRisk;

    private String message;

    public Integer getScanCount()
    {
        return scanCount;
    }

    public void setScanCount(Integer scanCount)
    {
        this.scanCount = scanCount;
    }

    public Integer getSuccessCount()
    {
        return successCount;
    }

    public void setSuccessCount(Integer successCount)
    {
        this.successCount = successCount;
    }

    public Integer getFailCount()
    {
        return failCount;
    }

    public void setFailCount(Integer failCount)
    {
        this.failCount = failCount;
    }

    public Boolean getIncludeRisk()
    {
        return includeRisk;
    }

    public void setIncludeRisk(Boolean includeRisk)
    {
        this.includeRisk = includeRisk;
    }

    public String getMessage()
    {
        return message;
    }

    public void setMessage(String message)
    {
        this.message = message;
    }
}
