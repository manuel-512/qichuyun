package com.ruoyi.system.domain;

import java.math.BigDecimal;
import java.util.Date;
import com.ruoyi.common.core.domain.BaseEntity;
import com.fasterxml.jackson.annotation.JsonFormat;

/**
 * 销售记录对象 sales_record
 */
public class SalesRecord extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long recordId;
    private Long userId;
    private String userName;
    private Long unitId;
    private String unitName;
    private BigDecimal dealArea;
    private BigDecimal dealAmount;
    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date dealDate;
    private Integer dealMonth;
    private Integer dealQuarter;
    private Integer dealYear;
    private String buyerName;

    public Long getRecordId() { return recordId; }
    public void setRecordId(Long recordId) { this.recordId = recordId; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }
    public Long getUnitId() { return unitId; }
    public void setUnitId(Long unitId) { this.unitId = unitId; }
    public String getUnitName() { return unitName; }
    public void setUnitName(String unitName) { this.unitName = unitName; }
    public BigDecimal getDealArea() { return dealArea; }
    public void setDealArea(BigDecimal dealArea) { this.dealArea = dealArea; }
    public BigDecimal getDealAmount() { return dealAmount; }
    public void setDealAmount(BigDecimal dealAmount) { this.dealAmount = dealAmount; }
    public Date getDealDate() { return dealDate; }
    public void setDealDate(Date dealDate) { this.dealDate = dealDate; }
    public Integer getDealMonth() { return dealMonth; }
    public void setDealMonth(Integer dealMonth) { this.dealMonth = dealMonth; }
    public Integer getDealQuarter() { return dealQuarter; }
    public void setDealQuarter(Integer dealQuarter) { this.dealQuarter = dealQuarter; }
    public Integer getDealYear() { return dealYear; }
    public void setDealYear(Integer dealYear) { this.dealYear = dealYear; }
    public String getBuyerName() { return buyerName; }
    public void setBuyerName(String buyerName) { this.buyerName = buyerName; }
}
