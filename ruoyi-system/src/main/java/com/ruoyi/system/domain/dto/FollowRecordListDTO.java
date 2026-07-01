package com.ruoyi.system.domain.dto;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.annotation.Excel;

/**
 * 跟进记录列表DTO
 * @author 阿然
 */
public class FollowRecordListDTO {

    /** 跟进记录ID */
    private Long id;

    /** 客户ID */
    private Long customerId;

    /** 客户状态 */
    private Integer customerStatus;

    /** 到访次数 */
    private Integer visitCount;

    /** 企业名称 */
    @Excel(name = "客户名称")
    private String customerName;

    /** 联系人 */
    @Excel(name = "联系人")
    private String contactPerson;

    /** 性别 */
    private String gender;

    /** 联系电话 */
    @Excel(name = "联系电话")
    private String contactPhone;

    /** 客情 */
    @Excel(name = "客情")
    private String customerSituation;

    /** 跟进时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Excel(name = "跟进时间", width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date followTime;

    /** 跟进方式 */
    @Excel(name = "跟进方式", readConverterExp = "0=电话,1=拜访,2=其他")
    private Integer followType;

    /** 跟进内容 */
    @Excel(name = "跟进内容")
    private String followContent;

    /** 下次跟进时间 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Excel(name = "下次跟进时间", width = 30, dateFormat = "yyyy-MM-dd")
    private Date nextFollowTime;

    /** 意向度 */
    @Excel(name = "意向")
    private String intention;

    /** 归属人员 */
    private String ownerName;

    /** 招商专员账号 */
    private String createBy;

    /** 招商专员展示名 */
    @Excel(name = "归属人员")
    private String createByRealName;

    /** 跟进人（操作人 userId 等，审计用） */
    private String followBy;

    /** 登记时招商专员展示名（历史快照） */
    private String followerSnapshot;

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getCustomerId() {
        return customerId;
    }

    public void setCustomerId(Long customerId) {
        this.customerId = customerId;
    }

    public Integer getCustomerStatus() {
        return customerStatus;
    }

    public void setCustomerStatus(Integer customerStatus) {
        this.customerStatus = customerStatus;
    }

    public Integer getVisitCount() {
        return visitCount;
    }

    public void setVisitCount(Integer visitCount) {
        this.visitCount = visitCount;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public String getContactPerson() {
        return contactPerson;
    }

    public void setContactPerson(String contactPerson) {
        this.contactPerson = contactPerson;
    }

    public String getGender() {
        return gender;
    }

    public void setGender(String gender) {
        this.gender = gender;
    }

    public String getContactPhone() {
        return contactPhone;
    }

    public void setContactPhone(String contactPhone) {
        this.contactPhone = contactPhone;
    }

    public String getCustomerSituation() {
        return customerSituation;
    }

    public void setCustomerSituation(String customerSituation) {
        this.customerSituation = customerSituation;
    }

    public Date getFollowTime() {
        return followTime;
    }

    public void setFollowTime(Date followTime) {
        this.followTime = followTime;
    }

    public Integer getFollowType() {
        return followType;
    }

    public void setFollowType(Integer followType) {
        this.followType = followType;
    }

    public String getFollowContent() {
        return followContent;
    }

    public void setFollowContent(String followContent) {
        this.followContent = followContent;
    }

    public Date getNextFollowTime() {
        return nextFollowTime;
    }

    public void setNextFollowTime(Date nextFollowTime) {
        this.nextFollowTime = nextFollowTime;
    }

    public String getFollowBy() {
        return followBy;
    }

    public void setFollowBy(String followBy) {
        this.followBy = followBy;
    }

    public String getFollowerSnapshot() {
        return followerSnapshot;
    }

    public void setFollowerSnapshot(String followerSnapshot) {
        this.followerSnapshot = followerSnapshot;
    }

    public String getIntention() {
        return intention;
    }

    public void setIntention(String intention) {
        this.intention = intention;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public void setOwnerName(String ownerName) {
        this.ownerName = ownerName;
    }

    public String getCreateBy() {
        return createBy;
    }

    public void setCreateBy(String createBy) {
        this.createBy = createBy;
    }

    public String getCreateByRealName() {
        return createByRealName;
    }

    public void setCreateByRealName(String createByRealName) {
        this.createByRealName = createByRealName;
    }
}
