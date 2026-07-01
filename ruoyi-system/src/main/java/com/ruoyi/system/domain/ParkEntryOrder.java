package com.ruoyi.system.domain;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 成交档案主单对象 park_entry_order
 */
public class ParkEntryOrder extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long id;
    private String orderNo;
    private Long customerId;
    private Long salesSpecialistId;
    private String salesSpecialistName;
    private String companyName;
    private String contactPhone;
    private String legalPerson;
    private String parkName;
    private String factoryRoomNo;
    private String dormitoryRoomNo;
    private BigDecimal area;
    private BigDecimal totalHousePayment;
    private BigDecimal firstPaymentAmount;
    private BigDecimal firstPaymentRatio;
    private BigDecimal loanAmount;
    private BigDecimal loanDisbursementAmount;
    private BigDecimal annualInterestRate;
    private String bankName;
    private String powerLegalName;
    private String powerLegalPhone;
    private String powerFinanceName;
    private String powerFinancePhone;
    private String powerElectricName;
    private String powerElectricPhone;
    private String currentStep;
    private String status;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date depositDate;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date accessDate;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date contractDate;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date firstPaymentDate;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date loanDate;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date deadlineTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date processDeadlineTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date finishTime;

    private String searchKeyword;
    private Integer overdueDays;
    private Long visibleSalesSpecialistId;
    private List<ParkEntryStep> steps;
    private List<ParkEntryMaterial> materials;
    private List<ParkEntryLog> logs;
    private List<ParkEntryRemind> reminds;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getOrderNo() { return orderNo; }
    public void setOrderNo(String orderNo) { this.orderNo = orderNo; }
    public Long getCustomerId() { return customerId; }
    public void setCustomerId(Long customerId) { this.customerId = customerId; }
    public Long getSalesSpecialistId() { return salesSpecialistId; }
    public void setSalesSpecialistId(Long salesSpecialistId) { this.salesSpecialistId = salesSpecialistId; }
    public String getSalesSpecialistName() { return salesSpecialistName; }
    public void setSalesSpecialistName(String salesSpecialistName) { this.salesSpecialistName = salesSpecialistName; }
    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }
    public String getContactPhone() { return contactPhone; }
    public void setContactPhone(String contactPhone) { this.contactPhone = contactPhone; }
    public String getLegalPerson() { return legalPerson; }
    public void setLegalPerson(String legalPerson) { this.legalPerson = legalPerson; }
    public String getParkName() { return parkName; }
    public void setParkName(String parkName) { this.parkName = parkName; }
    public String getFactoryRoomNo() { return factoryRoomNo; }
    public void setFactoryRoomNo(String factoryRoomNo) { this.factoryRoomNo = factoryRoomNo; }
    public String getDormitoryRoomNo() { return dormitoryRoomNo; }
    public void setDormitoryRoomNo(String dormitoryRoomNo) { this.dormitoryRoomNo = dormitoryRoomNo; }
    public BigDecimal getArea() { return area; }
    public void setArea(BigDecimal area) { this.area = area; }
    public BigDecimal getTotalHousePayment() { return totalHousePayment; }
    public void setTotalHousePayment(BigDecimal totalHousePayment) { this.totalHousePayment = totalHousePayment; }
    public BigDecimal getFirstPaymentAmount() { return firstPaymentAmount; }
    public void setFirstPaymentAmount(BigDecimal firstPaymentAmount) { this.firstPaymentAmount = firstPaymentAmount; }
    public BigDecimal getFirstPaymentRatio() { return firstPaymentRatio; }
    public void setFirstPaymentRatio(BigDecimal firstPaymentRatio) { this.firstPaymentRatio = firstPaymentRatio; }
    public BigDecimal getLoanAmount() { return loanAmount; }
    public void setLoanAmount(BigDecimal loanAmount) { this.loanAmount = loanAmount; }
    public BigDecimal getLoanDisbursementAmount() { return loanDisbursementAmount; }
    public void setLoanDisbursementAmount(BigDecimal loanDisbursementAmount) { this.loanDisbursementAmount = loanDisbursementAmount; }
    public BigDecimal getAnnualInterestRate() { return annualInterestRate; }
    public void setAnnualInterestRate(BigDecimal annualInterestRate) { this.annualInterestRate = annualInterestRate; }
    public String getBankName() { return bankName; }
    public void setBankName(String bankName) { this.bankName = bankName; }
    public String getPowerLegalName() { return powerLegalName; }
    public void setPowerLegalName(String powerLegalName) { this.powerLegalName = powerLegalName; }
    public String getPowerLegalPhone() { return powerLegalPhone; }
    public void setPowerLegalPhone(String powerLegalPhone) { this.powerLegalPhone = powerLegalPhone; }
    public String getPowerFinanceName() { return powerFinanceName; }
    public void setPowerFinanceName(String powerFinanceName) { this.powerFinanceName = powerFinanceName; }
    public String getPowerFinancePhone() { return powerFinancePhone; }
    public void setPowerFinancePhone(String powerFinancePhone) { this.powerFinancePhone = powerFinancePhone; }
    public String getPowerElectricName() { return powerElectricName; }
    public void setPowerElectricName(String powerElectricName) { this.powerElectricName = powerElectricName; }
    public String getPowerElectricPhone() { return powerElectricPhone; }
    public void setPowerElectricPhone(String powerElectricPhone) { this.powerElectricPhone = powerElectricPhone; }
    public String getCurrentStep() { return currentStep; }
    public void setCurrentStep(String currentStep) { this.currentStep = currentStep; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Date getDepositDate() { return depositDate; }
    public void setDepositDate(Date depositDate) { this.depositDate = depositDate; }
    public Date getAccessDate() { return accessDate; }
    public void setAccessDate(Date accessDate) { this.accessDate = accessDate; }
    public Date getContractDate() { return contractDate; }
    public void setContractDate(Date contractDate) { this.contractDate = contractDate; }
    public Date getFirstPaymentDate() { return firstPaymentDate; }
    public void setFirstPaymentDate(Date firstPaymentDate) { this.firstPaymentDate = firstPaymentDate; }
    public Date getLoanDate() { return loanDate; }
    public void setLoanDate(Date loanDate) { this.loanDate = loanDate; }
    public Date getDeadlineTime() { return deadlineTime; }
    public void setDeadlineTime(Date deadlineTime) { this.deadlineTime = deadlineTime; }
    public Date getProcessDeadlineTime() { return processDeadlineTime; }
    public void setProcessDeadlineTime(Date processDeadlineTime) { this.processDeadlineTime = processDeadlineTime; }
    public Date getFinishTime() { return finishTime; }
    public void setFinishTime(Date finishTime) { this.finishTime = finishTime; }
    public String getSearchKeyword() { return searchKeyword; }
    public void setSearchKeyword(String searchKeyword) { this.searchKeyword = searchKeyword; }
    public Integer getOverdueDays() { return overdueDays; }
    public void setOverdueDays(Integer overdueDays) { this.overdueDays = overdueDays; }
    public Long getVisibleSalesSpecialistId() { return visibleSalesSpecialistId; }
    public void setVisibleSalesSpecialistId(Long visibleSalesSpecialistId) { this.visibleSalesSpecialistId = visibleSalesSpecialistId; }
    public List<ParkEntryStep> getSteps() { return steps; }
    public void setSteps(List<ParkEntryStep> steps) { this.steps = steps; }
    public List<ParkEntryMaterial> getMaterials() { return materials; }
    public void setMaterials(List<ParkEntryMaterial> materials) { this.materials = materials; }
    public List<ParkEntryLog> getLogs() { return logs; }
    public void setLogs(List<ParkEntryLog> logs) { this.logs = logs; }
    public List<ParkEntryRemind> getReminds() { return reminds; }
    public void setReminds(List<ParkEntryRemind> reminds) { this.reminds = reminds; }
}
