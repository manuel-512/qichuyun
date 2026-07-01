package com.ruoyi.system.domain;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 员工档案对象 employee_profile
 */
public class EmployeeProfile extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long id;

    @Excel(name = "员工工号")
    private String employeeNo;

    @Excel(name = "员工姓名")
    private String employeeName;

    private String gender;
    private String phone;
    private String idCardNo;
    private Long userId;
    private Long deptId;
    private String deptName;
    private Long postId;
    private String postName;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date hireDate;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date probationEndDate;

    private Integer employmentStatus;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date leaveDate;

    private String contractStatus;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date latestContractSignDate;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date latestContractStartDate;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date latestContractEndDate;

    private Integer contractDaysLeft;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getEmployeeNo() { return employeeNo; }
    public void setEmployeeNo(String employeeNo) { this.employeeNo = employeeNo; }
    public String getEmployeeName() { return employeeName; }
    public void setEmployeeName(String employeeName) { this.employeeName = employeeName; }
    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getIdCardNo() { return idCardNo; }
    public void setIdCardNo(String idCardNo) { this.idCardNo = idCardNo; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Long getDeptId() { return deptId; }
    public void setDeptId(Long deptId) { this.deptId = deptId; }
    public String getDeptName() { return deptName; }
    public void setDeptName(String deptName) { this.deptName = deptName; }
    public Long getPostId() { return postId; }
    public void setPostId(Long postId) { this.postId = postId; }
    public String getPostName() { return postName; }
    public void setPostName(String postName) { this.postName = postName; }
    public Date getHireDate() { return hireDate; }
    public void setHireDate(Date hireDate) { this.hireDate = hireDate; }
    public Date getProbationEndDate() { return probationEndDate; }
    public void setProbationEndDate(Date probationEndDate) { this.probationEndDate = probationEndDate; }
    public Integer getEmploymentStatus() { return employmentStatus; }
    public void setEmploymentStatus(Integer employmentStatus) { this.employmentStatus = employmentStatus; }
    public Date getLeaveDate() { return leaveDate; }
    public void setLeaveDate(Date leaveDate) { this.leaveDate = leaveDate; }
    public String getContractStatus() { return contractStatus; }
    public void setContractStatus(String contractStatus) { this.contractStatus = contractStatus; }
    public Date getLatestContractSignDate() { return latestContractSignDate; }
    public void setLatestContractSignDate(Date latestContractSignDate) { this.latestContractSignDate = latestContractSignDate; }
    public Date getLatestContractStartDate() { return latestContractStartDate; }
    public void setLatestContractStartDate(Date latestContractStartDate) { this.latestContractStartDate = latestContractStartDate; }
    public Date getLatestContractEndDate() { return latestContractEndDate; }
    public void setLatestContractEndDate(Date latestContractEndDate) { this.latestContractEndDate = latestContractEndDate; }
    public Integer getContractDaysLeft() { return contractDaysLeft; }
    public void setContractDaysLeft(Integer contractDaysLeft) { this.contractDaysLeft = contractDaysLeft; }
}
