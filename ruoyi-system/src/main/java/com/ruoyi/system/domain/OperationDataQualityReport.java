package com.ruoyi.system.domain;

import java.math.BigDecimal;
import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 运营数据质量日报对象
 *
 * @author 阿然
 */
public class OperationDataQualityReport extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long id;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date reportDate;

    private Long channelAccountId;

    private String syncScope;

    private Integer totalCount;

    private Integer invalidCount;

    private Integer emptyFieldCount;

    private Integer abnormalCount;

    private Integer illegalCharCount;

    private Integer missingRequiredCount;

    private BigDecimal qualityRate;

    private String detailMsg;

    public Long getId()
    {
        return id;
    }

    public void setId(Long id)
    {
        this.id = id;
    }

    public Date getReportDate()
    {
        return reportDate;
    }

    public void setReportDate(Date reportDate)
    {
        this.reportDate = reportDate;
    }

    public Long getChannelAccountId()
    {
        return channelAccountId;
    }

    public void setChannelAccountId(Long channelAccountId)
    {
        this.channelAccountId = channelAccountId;
    }

    public String getSyncScope()
    {
        return syncScope;
    }

    public void setSyncScope(String syncScope)
    {
        this.syncScope = syncScope;
    }

    public Integer getTotalCount()
    {
        return totalCount;
    }

    public void setTotalCount(Integer totalCount)
    {
        this.totalCount = totalCount;
    }

    public Integer getInvalidCount()
    {
        return invalidCount;
    }

    public void setInvalidCount(Integer invalidCount)
    {
        this.invalidCount = invalidCount;
    }

    public Integer getEmptyFieldCount()
    {
        return emptyFieldCount;
    }

    public void setEmptyFieldCount(Integer emptyFieldCount)
    {
        this.emptyFieldCount = emptyFieldCount;
    }

    public Integer getAbnormalCount()
    {
        return abnormalCount;
    }

    public void setAbnormalCount(Integer abnormalCount)
    {
        this.abnormalCount = abnormalCount;
    }

    public Integer getIllegalCharCount()
    {
        return illegalCharCount;
    }

    public void setIllegalCharCount(Integer illegalCharCount)
    {
        this.illegalCharCount = illegalCharCount;
    }

    public Integer getMissingRequiredCount()
    {
        return missingRequiredCount;
    }

    public void setMissingRequiredCount(Integer missingRequiredCount)
    {
        this.missingRequiredCount = missingRequiredCount;
    }

    public BigDecimal getQualityRate()
    {
        return qualityRate;
    }

    public void setQualityRate(BigDecimal qualityRate)
    {
        this.qualityRate = qualityRate;
    }

    public String getDetailMsg()
    {
        return detailMsg;
    }

    public void setDetailMsg(String detailMsg)
    {
        this.detailMsg = detailMsg;
    }
}
