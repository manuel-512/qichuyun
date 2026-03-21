package com.ruoyi.system.domain;

/**
 * 企业主体识别执行摘要
 *
 * @author 阿然
 */
public class OperationCompanyProfileRunSummary
{
    private Integer scanCount;

    private Integer extractCount;

    private Integer upsertCount;

    public Integer getScanCount()
    {
        return scanCount;
    }

    public void setScanCount(Integer scanCount)
    {
        this.scanCount = scanCount;
    }

    public Integer getExtractCount()
    {
        return extractCount;
    }

    public void setExtractCount(Integer extractCount)
    {
        this.extractCount = extractCount;
    }

    public Integer getUpsertCount()
    {
        return upsertCount;
    }

    public void setUpsertCount(Integer upsertCount)
    {
        this.upsertCount = upsertCount;
    }
}
