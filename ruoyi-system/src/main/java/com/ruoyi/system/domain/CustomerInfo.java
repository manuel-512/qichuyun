package com.ruoyi.system.domain;

import java.math.BigDecimal;
import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 客户信息对象 customer_info
 * @author 阿然
 */
public class CustomerInfo extends BaseEntity {
    private static final long serialVersionUID = 1L;

    private Long id;
    
    @Excel(name = "状态", sort = 1, readConverterExp = "0=潜在客户,1=意向客户,2=成交客户")
    private Integer customerStatus;

    /** 转为成交客户日期（销售业绩按季度统计用） */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date dealDate;

    @Excel(name = "到访次数", sort = 2)
    private Integer visitCount;

    @Excel(name = "企业名称", sort = 3)
    private String customerName;

    @Excel(name = "联系人", sort = 4)
    private String contactPerson;

    @Excel(name = "性别", sort = 7)
    private String gender;

    @Excel(name = "出生年月", sort = 5)
    private String birthDate;

    @Excel(name = "星座", sort = 6)
    private String constellation;

    @Excel(name = "联系电话", sort = 8)
    private String contactPhone;

    @Excel(name = "意向（ABCD类）", sort = 9)
    private String intention;

    @Excel(name = "区域", sort = 10)
    private String region;

    @Excel(name = "土地类别", sort = 11)
    private String landCategory;

    @Excel(name = "供地/产业园", sort = 12)
    private String landSupplyPark;

    @Excel(name = "企业地址", sort = 13)
    private String companyAddress;

    private String factoryImages;

    @Excel(name = "行业代码/类别", sort = 28)
    private String industryType;

    @Excel(name = "主营产品", sort = 14)
    private String mainProducts;

    @Excel(name = "产值/万", sort = 15)
    private BigDecimal outputValue;

    @Excel(name = "税收/万", sort = 16)
    private BigDecimal taxRevenue;

    @Excel(name = "场地性质", sort = 19)
    private String siteNature;

    @Excel(name = "租金/元", sort = 17)
    private BigDecimal rent;

    @Excel(name = "面积㎡", sort = 18)
    private BigDecimal area;

    @Excel(name = "企业痛点", sort = 20)
    private String painPoints;

    @Excel(name = "客情概览", sort = 27)
    private String customerSituation;

    @Excel(name = "需求面积/㎡", sort = 22)
    private BigDecimal requiredArea;

    @Excel(name = "需求户型", sort = 23)
    private String requiredLayout;

    @Excel(name = "车位", sort = 25)
    private Integer parkingSpaces;

    @Excel(name = "到访日期", sort = 26)
    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date visitDate;

    @Excel(name = "到访渠道", sort = 27)
    private String visitChannel;

    @Excel(name = "客户分类", sort = 1)
    private String customerCategory;

    private Long ownerId;

    @Excel(name = "归属人员", sort = 29)
    private String ownerName;

    @Excel(name = "跟单员", sort = 30)
    private String follower;

    @Excel(name = "上次拜访时间", sort = 27, dateFormat = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date lastFollowTime;

    @Excel(name = "下次拜访时间", sort = 28, dateFormat = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date nextFollowTime;
    
    private Integer isInPool;
    private Date poolTime;

    /** 距上次跟进天数（计算字段，不存储到数据库） */
    private Long daysSinceLastFollow;

    /** 创建人所属部门（关联查询字段，不存储到数据库） */
    private String deptName;

    /** 招商专员真实姓名（create_by 对应用户的 real_name，关联字段不存库） */
    private String createByRealName;

    /**
     * 综合模糊搜索：企业名称、联系人或联系电话（仅列表查询用，非持久化字段）
     */
    private String searchKeyword;

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }
    public String getContactPerson() { return contactPerson; }
    public void setContactPerson(String contactPerson) { this.contactPerson = contactPerson; }
    public String getContactPhone() { return contactPhone; }
    public void setContactPhone(String contactPhone) { this.contactPhone = contactPhone; }
    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }
    public String getBirthDate() { return birthDate; }
    public void setBirthDate(String birthDate) { this.birthDate = birthDate; }
    public String getConstellation() { return constellation; }
    public void setConstellation(String constellation) { this.constellation = constellation; }
    public String getCompanyAddress() { return companyAddress; }
    public void setCompanyAddress(String companyAddress) { this.companyAddress = companyAddress; }
    public String getFactoryImages() { return factoryImages; }
    public void setFactoryImages(String factoryImages) { this.factoryImages = factoryImages; }
    public String getRegion() { return region; }
    public void setRegion(String region) { this.region = region; }
    public String getLandCategory() { return landCategory; }
    public void setLandCategory(String landCategory) { this.landCategory = landCategory; }
    public String getLandSupplyPark() { return landSupplyPark; }
    public void setLandSupplyPark(String landSupplyPark) { this.landSupplyPark = landSupplyPark; }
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
    public String getCustomerSituation() { return customerSituation; }
    public void setCustomerSituation(String customerSituation) { this.customerSituation = customerSituation; }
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
    public Integer getVisitCount() { return visitCount; }
    public void setVisitCount(Integer visitCount) { this.visitCount = visitCount; }
    public String getIntention() { return intention; }
    public void setIntention(String intention) { this.intention = intention; }
    public String getCustomerCategory() { return customerCategory; }
    public void setCustomerCategory(String customerCategory) { this.customerCategory = customerCategory; }
    public Integer getCustomerStatus() { return customerStatus; }
    public void setCustomerStatus(Integer customerStatus) { this.customerStatus = customerStatus; }
    public Date getDealDate() { return dealDate; }
    public void setDealDate(Date dealDate) { this.dealDate = dealDate; }
    public Long getOwnerId() { return ownerId; }
    public void setOwnerId(Long ownerId) { this.ownerId = ownerId; }
    public String getOwnerName() { return ownerName; }
    public void setOwnerName(String ownerName) { this.ownerName = ownerName; }
    public String getFollower() { return follower; }
    public void setFollower(String follower) { this.follower = follower; }
    public Date getLastFollowTime() { return lastFollowTime; }
    public void setLastFollowTime(Date lastFollowTime) { this.lastFollowTime = lastFollowTime; }
    public Date getNextFollowTime() { return nextFollowTime; }
    public void setNextFollowTime(Date nextFollowTime) { this.nextFollowTime = nextFollowTime; }
    public Integer getIsInPool() { return isInPool; }
    public void setIsInPool(Integer isInPool) { this.isInPool = isInPool; }
    public Date getPoolTime() { return poolTime; }
    public void setPoolTime(Date poolTime) { this.poolTime = poolTime; }
    public Long getDaysSinceLastFollow() { return daysSinceLastFollow; }
    public void setDaysSinceLastFollow(Long daysSinceLastFollow) { this.daysSinceLastFollow = daysSinceLastFollow; }
    public String getDeptName() { return deptName; }
    public void setDeptName(String deptName) { this.deptName = deptName; }
    public String getCreateByRealName() { return createByRealName; }
    public void setCreateByRealName(String createByRealName) { this.createByRealName = createByRealName; }
    public String getSearchKeyword() { return searchKeyword; }
    public void setSearchKeyword(String searchKeyword) { this.searchKeyword = searchKeyword; }
}
