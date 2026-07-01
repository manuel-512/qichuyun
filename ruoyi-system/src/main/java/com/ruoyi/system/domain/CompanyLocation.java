package com.ruoyi.system.domain;

import java.math.BigDecimal;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 公司位置对象 company_location
 * 
 * @author 伊甸
 * @date 2026-02-19
 */
public class CompanyLocation extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;

    /** 位置名称(如"公司总部"、"分公司"、"工厂") */
    @Excel(name = "位置名称")
    private String locationName;

    /** 纬度 */
    @Excel(name = "纬度")
    private BigDecimal gpsLat;

    /** 经度 */
    @Excel(name = "经度")
    private BigDecimal gpsLng;

    /** 详细地址 */
    @Excel(name = "详细地址")
    private String address;

    /** 打卡有效半径(米) */
    @Excel(name = "打卡有效半径(米)")
    private Integer checkRadius;

    /** 是否启用(0否/1是) */
    @Excel(name = "是否启用(0否/1是)")
    private Integer isActive;

    public void setId(Long id) 
    {
        this.id = id;
    }

    public Long getId() 
    {
        return id;
    }

    public void setLocationName(String locationName) 
    {
        this.locationName = locationName;
    }

    public String getLocationName() 
    {
        return locationName;
    }

    public void setGpsLat(BigDecimal gpsLat) 
    {
        this.gpsLat = gpsLat;
    }

    public BigDecimal getGpsLat() 
    {
        return gpsLat;
    }

    public void setGpsLng(BigDecimal gpsLng) 
    {
        this.gpsLng = gpsLng;
    }

    public BigDecimal getGpsLng() 
    {
        return gpsLng;
    }

    public void setAddress(String address) 
    {
        this.address = address;
    }

    public String getAddress() 
    {
        return address;
    }

    public void setCheckRadius(Integer checkRadius) 
    {
        this.checkRadius = checkRadius;
    }

    public Integer getCheckRadius() 
    {
        return checkRadius;
    }

    public void setIsActive(Integer isActive) 
    {
        this.isActive = isActive;
    }

    public Integer getIsActive() 
    {
        return isActive;
    }

    @Override
    public String toString() {
        return new ToStringBuilder(this,ToStringStyle.MULTI_LINE_STYLE)
            .append("id", getId())
            .append("locationName", getLocationName())
            .append("gpsLat", getGpsLat())
            .append("gpsLng", getGpsLng())
            .append("address", getAddress())
            .append("checkRadius", getCheckRadius())
            .append("isActive", getIsActive())
            .append("createTime", getCreateTime())
            .append("updateTime", getUpdateTime())
            .toString();
    }
}
