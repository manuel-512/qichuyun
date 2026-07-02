package com.ruoyi.system.domain;

import java.math.BigDecimal;
import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * Covered map scan area by keyword.
 */
public class FactoryScanCoverage extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long id;
    private String centerLocation;
    private BigDecimal lng;
    private BigDecimal lat;
    private Integer radiusMeters;
    private String keyword;
    private Integer pagesScanned;
    private Integer leadCount;
    private String status;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date startedAt;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date finishedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCenterLocation() { return centerLocation; }
    public void setCenterLocation(String centerLocation) { this.centerLocation = centerLocation; }
    public BigDecimal getLng() { return lng; }
    public void setLng(BigDecimal lng) { this.lng = lng; }
    public BigDecimal getLat() { return lat; }
    public void setLat(BigDecimal lat) { this.lat = lat; }
    public Integer getRadiusMeters() { return radiusMeters; }
    public void setRadiusMeters(Integer radiusMeters) { this.radiusMeters = radiusMeters; }
    public String getKeyword() { return keyword; }
    public void setKeyword(String keyword) { this.keyword = keyword; }
    public Integer getPagesScanned() { return pagesScanned; }
    public void setPagesScanned(Integer pagesScanned) { this.pagesScanned = pagesScanned; }
    public Integer getLeadCount() { return leadCount; }
    public void setLeadCount(Integer leadCount) { this.leadCount = leadCount; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Date getStartedAt() { return startedAt; }
    public void setStartedAt(Date startedAt) { this.startedAt = startedAt; }
    public Date getFinishedAt() { return finishedAt; }
    public void setFinishedAt(Date finishedAt) { this.finishedAt = finishedAt; }
}
