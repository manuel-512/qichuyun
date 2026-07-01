package com.ruoyi.system.domain.dto;

import java.util.List;

/**
 * 厂房获客地图半径筛选请求
 */
public class FactoryLeadScanRequest
{
    private String address;
    private String centerLocation;
    private Integer radiusMeters;
    private List<String> industryIds;
    private List<String> industryNames;
    private List<String> keywords;
    private Integer pagesPerKeyword;

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public String getCenterLocation() { return centerLocation; }
    public void setCenterLocation(String centerLocation) { this.centerLocation = centerLocation; }
    public Integer getRadiusMeters() { return radiusMeters; }
    public void setRadiusMeters(Integer radiusMeters) { this.radiusMeters = radiusMeters; }
    public List<String> getIndustryIds() { return industryIds; }
    public void setIndustryIds(List<String> industryIds) { this.industryIds = industryIds; }
    public List<String> getIndustryNames() { return industryNames; }
    public void setIndustryNames(List<String> industryNames) { this.industryNames = industryNames; }
    public List<String> getKeywords() { return keywords; }
    public void setKeywords(List<String> keywords) { this.keywords = keywords; }
    public Integer getPagesPerKeyword() { return pagesPerKeyword; }
    public void setPagesPerKeyword(Integer pagesPerKeyword) { this.pagesPerKeyword = pagesPerKeyword; }
}
