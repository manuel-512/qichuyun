package com.ruoyi.system.domain.dto;

import java.math.BigDecimal;
import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.annotation.Excel;

/**
 * 客户导入导出DTO
 * @author 阿然
 */
public class CustomerExportDTO {

    @Excel(name = "状态", sort = 1, readConverterExp = "0=潜在客户,1=意向客户,2=成交客户")
    private Integer customerStatus;

    @Excel(name = "到访次数", sort = 2)
    private Integer visitCount;

    @Excel(name = "企业名称", sort = 3)
    private String customerName;

    @Excel(name = "联系人", sort = 4)
    private String contactPerson;

    @Excel(name = "出生年月", sort = 5)
    private String birthDate;

    @Excel(name = "星座", sort = 6)
    private String constellation;

    @Excel(name = "性别", sort = 7)
    private String gender;

    @Excel(name = "联系电话", sort = 8)
    private String contactPhone;

    @Excel(name = "意向（意向度ABCD）", sort = 9)
    private String intention;

    @Excel(name = "区域", sort = 10)
    private String region;

    @Excel(name = "土地类别", sort = 11)
    private String landCategory;

    @Excel(name = "供地/产业园", sort = 12)
    private String landSupplyPark;

    @Excel(name = "企业地址", sort = 13)
    private String companyAddress;

    @Excel(name = "行业代码/类别", sort = 14)
    private String industryType;

    @Excel(name = "主营产品", sort = 15)
    private String mainProducts;

    @Excel(name = "产值/万", sort = 16)
    private BigDecimal outputValue;

    @Excel(name = "税收/万", sort = 17)
    private BigDecimal taxRevenue;

    @Excel(name = "场地性质", sort = 18)
    private String siteNature;

    @Excel(name = "租金/元", sort = 19)
    private BigDecimal rent;

    @Excel(name = "面积㎡", sort = 20)
    private BigDecimal area;

    @Excel(name = "企业痛点", sort = 21)
    private String painPoints;

    @Excel(name = "需求面积/㎡", sort = 23)
    private BigDecimal requiredArea;

    @Excel(name = "需求户型", sort = 24)
    private String requiredLayout;

    @Excel(name = "车位", sort = 26)
    private Integer parkingSpaces;

    @Excel(name = "到访日期", sort = 27, dateFormat = "yyyy-MM-dd")
    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date visitDate;

    @Excel(name = "到访渠道", sort = 28)
    private String visitChannel;

    @Excel(name = "客情", sort = 29)
    private String customerSituation;

    @Excel(name = "客户分类", sort = 30)
    private String customerCategory;

    @Excel(name = "归属人员", sort = 31)
    private String ownerName;

    @Excel(name = "跟单员", sort = 32)
    private String follower;

    @Excel(name = "拜访时间", sort = 33, dateFormat = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date followTime;

    // Getters and Setters
    public Integer getCustomerStatus() { return customerStatus; }
    public void setCustomerStatus(Integer customerStatus) { this.customerStatus = customerStatus; }
    public Integer getVisitCount() { return visitCount; }
    public void setVisitCount(Integer visitCount) { this.visitCount = visitCount; }
    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }
    public String getContactPerson() { return contactPerson; }
    public void setContactPerson(String contactPerson) { this.contactPerson = contactPerson; }
    public String getBirthDate() { return birthDate; }
    public void setBirthDate(String birthDate) { this.birthDate = birthDate; }
    public String getConstellation() { return constellation; }
    public void setConstellation(String constellation) { this.constellation = constellation; }
    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }
    public String getContactPhone() { return contactPhone; }
    public void setContactPhone(String contactPhone) { this.contactPhone = contactPhone; }
    public String getIntention() { return intention; }
    public void setIntention(String intention) { this.intention = intention; }
    public String getRegion() { return region; }
    public void setRegion(String region) { this.region = region; }
    public String getLandCategory() { return landCategory; }
    public void setLandCategory(String landCategory) { this.landCategory = landCategory; }
    public String getLandSupplyPark() { return landSupplyPark; }
    public void setLandSupplyPark(String landSupplyPark) { this.landSupplyPark = landSupplyPark; }
    public String getCompanyAddress() { return companyAddress; }
    public void setCompanyAddress(String companyAddress) { this.companyAddress = companyAddress; }
    public String getIndustryType() { return industryType; }
    public void setIndustryType(String industryType) { this.industryType = industryType; }
    public String getMainProducts() { return mainProducts; }
    public void setMainProducts(String mainProducts) { this.mainProducts = mainProducts; }
    public BigDecimal getOutputValue() { return outputValue; }
    public void setOutputValue(BigDecimal outputValue) { this.outputValue = outputValue; }
    public BigDecimal getTaxRevenue() { return taxRevenue; }
    public void setTaxRevenue(BigDecimal taxRevenue) { this.taxRevenue = taxRevenue; }
    public String getSiteNature() { return siteNature; }
    public void setSiteNature(String siteNature) { this.siteNature = siteNature; }
    public BigDecimal getRent() { return rent; }
    public void setRent(BigDecimal rent) { this.rent = rent; }
    public BigDecimal getArea() { return area; }
    public void setArea(BigDecimal area) { this.area = area; }
    public String getPainPoints() { return painPoints; }
    public void setPainPoints(String painPoints) { this.painPoints = painPoints; }
    public BigDecimal getRequiredArea() { return requiredArea; }
    public void setRequiredArea(BigDecimal requiredArea) { this.requiredArea = requiredArea; }
    public String getRequiredLayout() { return requiredLayout; }
    public void setRequiredLayout(String requiredLayout) { this.requiredLayout = requiredLayout; }
    public Integer getParkingSpaces() { return parkingSpaces; }
    public void setParkingSpaces(Integer parkingSpaces) { this.parkingSpaces = parkingSpaces; }
    public Date getVisitDate() { return visitDate; }
    public void setVisitDate(Date visitDate) { this.visitDate = visitDate; }
    public String getVisitChannel() { return visitChannel; }
    public void setVisitChannel(String visitChannel) { this.visitChannel = visitChannel; }
    public String getCustomerSituation() { return customerSituation; }
    public void setCustomerSituation(String customerSituation) { this.customerSituation = customerSituation; }
    public String getCustomerCategory() { return customerCategory; }
    public void setCustomerCategory(String customerCategory) { this.customerCategory = customerCategory; }
    public String getOwnerName() { return ownerName; }
    public void setOwnerName(String ownerName) { this.ownerName = ownerName; }
    public String getFollower() { return follower; }
    public void setFollower(String follower) { this.follower = follower; }
    public Date getFollowTime() { return followTime; }
    public void setFollowTime(Date followTime) { this.followTime = followTime; }
}
