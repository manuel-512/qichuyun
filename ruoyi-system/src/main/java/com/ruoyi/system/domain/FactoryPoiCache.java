package com.ruoyi.system.domain;

import java.math.BigDecimal;
import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * Cached AMap POI for factory lead scans.
 */
public class FactoryPoiCache extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long id;
    private String poiId;
    private String companyName;
    private String address;
    private String tel;
    private String poiType;
    private String location;
    private BigDecimal lng;
    private BigDecimal lat;
    private String keyword;
    private String source;
    private String rawJson;
    private Integer hitCount;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date lastFetchTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getPoiId() { return poiId; }
    public void setPoiId(String poiId) { this.poiId = poiId; }
    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public String getTel() { return tel; }
    public void setTel(String tel) { this.tel = tel; }
    public String getPoiType() { return poiType; }
    public void setPoiType(String poiType) { this.poiType = poiType; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public BigDecimal getLng() { return lng; }
    public void setLng(BigDecimal lng) { this.lng = lng; }
    public BigDecimal getLat() { return lat; }
    public void setLat(BigDecimal lat) { this.lat = lat; }
    public String getKeyword() { return keyword; }
    public void setKeyword(String keyword) { this.keyword = keyword; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public String getRawJson() { return rawJson; }
    public void setRawJson(String rawJson) { this.rawJson = rawJson; }
    public Integer getHitCount() { return hitCount; }
    public void setHitCount(Integer hitCount) { this.hitCount = hitCount; }
    public Date getLastFetchTime() { return lastFetchTime; }
    public void setLastFetchTime(Date lastFetchTime) { this.lastFetchTime = lastFetchTime; }
}
