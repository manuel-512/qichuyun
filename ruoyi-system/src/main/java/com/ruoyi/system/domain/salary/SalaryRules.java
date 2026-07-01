package com.ruoyi.system.domain.salary;

import java.math.BigDecimal;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 工资规则配置对象 salary_rules
 *
 * @author ruoyi
 */
public class SalaryRules extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 规则ID */
    private Long id;

    /** 规则名称 */
    @Excel(name = "规则名称")
    private String ruleName;

    /** 默认底薪 */
    @Excel(name = "默认底薪")
    private BigDecimal baseSalary;

    /** 月应出勤天数 */
    @Excel(name = "应出勤天数")
    private Integer requiredDays;

    /** 每日工时(小时) */
    @Excel(name = "每日工时")
    private Integer hoursPerDay;

    /** 迟到扣款(元/次) */
    @Excel(name = "迟到扣款")
    private BigDecimal lateDeduction;

    /** 早退扣款(元/次) */
    @Excel(name = "早退扣款")
    private BigDecimal earlyLeaveDeduction;

    /** 缺卡扣款(元/次) */
    @Excel(name = "缺卡扣款")
    private BigDecimal missedPunchDeduction;

    /** 工作日加班倍率 */
    @Excel(name = "工作日加班倍率")
    private BigDecimal workdayOvertimeRate;

    /** 周末加班倍率 */
    @Excel(name = "周末加班倍率")
    private BigDecimal weekendOvertimeRate;

    /** 节假日加班倍率 */
    @Excel(name = "节假日加班倍率")
    private BigDecimal holidayOvertimeRate;

    /** 社保个人部分(元) */
    @Excel(name = "社保")
    private BigDecimal socialInsurance;

    /** 公积金个人部分(元) */
    @Excel(name = "公积金")
    private BigDecimal housingFund;

    /** 个税起征点(元) */
    @Excel(name = "个税起征点")
    private BigDecimal taxThreshold;

    /** 状态(0正常 1停用) */
    private String status;

    /** 是否默认(0否 1是) */
    private String isDefault;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getRuleName() { return ruleName; }
    public void setRuleName(String ruleName) { this.ruleName = ruleName; }

    public BigDecimal getBaseSalary() { return baseSalary; }
    public void setBaseSalary(BigDecimal baseSalary) { this.baseSalary = baseSalary; }

    public Integer getRequiredDays() { return requiredDays; }
    public void setRequiredDays(Integer requiredDays) { this.requiredDays = requiredDays; }

    public Integer getHoursPerDay() { return hoursPerDay; }
    public void setHoursPerDay(Integer hoursPerDay) { this.hoursPerDay = hoursPerDay; }

    public BigDecimal getLateDeduction() { return lateDeduction; }
    public void setLateDeduction(BigDecimal lateDeduction) { this.lateDeduction = lateDeduction; }

    public BigDecimal getEarlyLeaveDeduction() { return earlyLeaveDeduction; }
    public void setEarlyLeaveDeduction(BigDecimal earlyLeaveDeduction) { this.earlyLeaveDeduction = earlyLeaveDeduction; }

    public BigDecimal getMissedPunchDeduction() { return missedPunchDeduction; }
    public void setMissedPunchDeduction(BigDecimal missedPunchDeduction) { this.missedPunchDeduction = missedPunchDeduction; }

    public BigDecimal getWorkdayOvertimeRate() { return workdayOvertimeRate; }
    public void setWorkdayOvertimeRate(BigDecimal workdayOvertimeRate) { this.workdayOvertimeRate = workdayOvertimeRate; }

    public BigDecimal getWeekendOvertimeRate() { return weekendOvertimeRate; }
    public void setWeekendOvertimeRate(BigDecimal weekendOvertimeRate) { this.weekendOvertimeRate = weekendOvertimeRate; }

    public BigDecimal getHolidayOvertimeRate() { return holidayOvertimeRate; }
    public void setHolidayOvertimeRate(BigDecimal holidayOvertimeRate) { this.holidayOvertimeRate = holidayOvertimeRate; }

    public BigDecimal getSocialInsurance() { return socialInsurance; }
    public void setSocialInsurance(BigDecimal socialInsurance) { this.socialInsurance = socialInsurance; }

    public BigDecimal getHousingFund() { return housingFund; }
    public void setHousingFund(BigDecimal housingFund) { this.housingFund = housingFund; }

    public BigDecimal getTaxThreshold() { return taxThreshold; }
    public void setTaxThreshold(BigDecimal taxThreshold) { this.taxThreshold = taxThreshold; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getIsDefault() { return isDefault; }
    public void setIsDefault(String isDefault) { this.isDefault = isDefault; }
}
