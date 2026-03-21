package com.ruoyi.system.domain;

/**
 * 线索转客户执行结果
 *
 * @author 阿然
 */
public class OperationLeadTransferSummary
{
    private Integer scanCount;

    private Integer newCustomerCount;

    private Integer mergedCustomerCount;

    private Integer followRecordCount;

    private String message;

    public Integer getScanCount()
    {
        return scanCount;
    }

    public void setScanCount(Integer scanCount)
    {
        this.scanCount = scanCount;
    }

    public Integer getNewCustomerCount()
    {
        return newCustomerCount;
    }

    public void setNewCustomerCount(Integer newCustomerCount)
    {
        this.newCustomerCount = newCustomerCount;
    }

    public Integer getMergedCustomerCount()
    {
        return mergedCustomerCount;
    }

    public void setMergedCustomerCount(Integer mergedCustomerCount)
    {
        this.mergedCustomerCount = mergedCustomerCount;
    }

    public Integer getFollowRecordCount()
    {
        return followRecordCount;
    }

    public void setFollowRecordCount(Integer followRecordCount)
    {
        this.followRecordCount = followRecordCount;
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
