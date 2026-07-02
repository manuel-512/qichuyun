package com.ruoyi.system.domain;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 员工劳动合同对象 employee_contract
 */
public class EmployeeContract extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long id;
    private Long employeeId;
    private String employeeName;
    private String employeeNo;
    private String contractNo;
    private String contractType;
    private String partyA;
    private String partyB;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date signDate;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date startDate;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date endDate;

    private String termText;
    private String jobPosition;
    private String workLocation;
    private String salaryText;
    private String probationText;
    private String fileName;
    private String fileType;
    private Long fileSize;
    private String fileUrl;
    private Integer currentFlag;
    private Integer contractStatus;
    private Integer extractStatus;
    private String extractJson;
    private String extractText;
    private String extractError;
    private Integer extractConfidence;
    private Integer confirmedFlag;
    private Long reminderUserId;
    private String reminderUserName;
    private Integer reminderDays;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date lastReminderTime;

    private Integer daysLeft;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getEmployeeId() { return employeeId; }
    public void setEmployeeId(Long employeeId) { this.employeeId = employeeId; }
    public String getEmployeeName() { return employeeName; }
    public void setEmployeeName(String employeeName) { this.employeeName = employeeName; }
    public String getEmployeeNo() { return employeeNo; }
    public void setEmployeeNo(String employeeNo) { this.employeeNo = employeeNo; }
    public String getContractNo() { return contractNo; }
    public void setContractNo(String contractNo) { this.contractNo = contractNo; }
    public String getContractType() { return contractType; }
    public void setContractType(String contractType) { this.contractType = contractType; }
    public String getPartyA() { return partyA; }
    public void setPartyA(String partyA) { this.partyA = partyA; }
    public String getPartyB() { return partyB; }
    public void setPartyB(String partyB) { this.partyB = partyB; }
    public Date getSignDate() { return signDate; }
    public void setSignDate(Date signDate) { this.signDate = signDate; }
    public Date getStartDate() { return startDate; }
    public void setStartDate(Date startDate) { this.startDate = startDate; }
    public Date getEndDate() { return endDate; }
    public void setEndDate(Date endDate) { this.endDate = endDate; }
    public String getTermText() { return termText; }
    public void setTermText(String termText) { this.termText = termText; }
    public String getJobPosition() { return jobPosition; }
    public void setJobPosition(String jobPosition) { this.jobPosition = jobPosition; }
    public String getWorkLocation() { return workLocation; }
    public void setWorkLocation(String workLocation) { this.workLocation = workLocation; }
    public String getSalaryText() { return salaryText; }
    public void setSalaryText(String salaryText) { this.salaryText = salaryText; }
    public String getProbationText() { return probationText; }
    public void setProbationText(String probationText) { this.probationText = probationText; }
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public String getFileType() { return fileType; }
    public void setFileType(String fileType) { this.fileType = fileType; }
    public Long getFileSize() { return fileSize; }
    public void setFileSize(Long fileSize) { this.fileSize = fileSize; }
    public String getFileUrl() { return fileUrl; }
    public void setFileUrl(String fileUrl) { this.fileUrl = fileUrl; }
    public Integer getCurrentFlag() { return currentFlag; }
    public void setCurrentFlag(Integer currentFlag) { this.currentFlag = currentFlag; }
    public Integer getContractStatus() { return contractStatus; }
    public void setContractStatus(Integer contractStatus) { this.contractStatus = contractStatus; }
    public Integer getExtractStatus() { return extractStatus; }
    public void setExtractStatus(Integer extractStatus) { this.extractStatus = extractStatus; }
    public String getExtractJson() { return extractJson; }
    public void setExtractJson(String extractJson) { this.extractJson = extractJson; }
    public String getExtractText() { return extractText; }
    public void setExtractText(String extractText) { this.extractText = extractText; }
    public String getExtractError() { return extractError; }
    public void setExtractError(String extractError) { this.extractError = extractError; }
    public Integer getExtractConfidence() { return extractConfidence; }
    public void setExtractConfidence(Integer extractConfidence) { this.extractConfidence = extractConfidence; }
    public Integer getConfirmedFlag() { return confirmedFlag; }
    public void setConfirmedFlag(Integer confirmedFlag) { this.confirmedFlag = confirmedFlag; }
    public Long getReminderUserId() { return reminderUserId; }
    public void setReminderUserId(Long reminderUserId) { this.reminderUserId = reminderUserId; }
    public String getReminderUserName() { return reminderUserName; }
    public void setReminderUserName(String reminderUserName) { this.reminderUserName = reminderUserName; }
    public Integer getReminderDays() { return reminderDays; }
    public void setReminderDays(Integer reminderDays) { this.reminderDays = reminderDays; }
    public Date getLastReminderTime() { return lastReminderTime; }
    public void setLastReminderTime(Date lastReminderTime) { this.lastReminderTime = lastReminderTime; }
    public Integer getDaysLeft() { return daysLeft; }
    public void setDaysLeft(Integer daysLeft) { this.daysLeft = daysLeft; }
}
