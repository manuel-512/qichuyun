package com.ruoyi.system.domain.salary;

import java.math.BigDecimal;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 工资计算对象 salary_calculation
 *
 * @author ruoyi
 */
public class SalaryCalculation extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;

    /** 员工ID */
    @Excel(name = "员工ID")
    private Long employeeId;

    /** 员工姓名 */
    @Excel(name = "员工姓名")
    private String employeeName;

    /** 部门名称 */
    @Excel(name = "部门")
    private String deptName;

    /** 计算月份 */
    @Excel(name = "月份")
    private String month;

    /** 底薪 */
    @Excel(name = "底薪")
    private BigDecimal baseSalary;

    /** 应出勤天数 */
    @Excel(name = "应出勤天数")
    private int requiredDays;

    /** 实际出勤天数 */
    @Excel(name = "实际出勤天数")
    private BigDecimal actualDays;

    /** 日薪 */
    @Excel(name = "日薪")
    private BigDecimal dailySalary;

    /** 考勤工资 */
    @Excel(name = "考勤工资")
    private BigDecimal attendanceSalary;

    /** 迟到次数 */
    private int lateCount;

    /** 早退次数 */
    private int earlyLeaveCount;

    /** 缺卡次数 */
    private int missedPunchCount;

    /** 缺勤天数 */
    private int absentDays;

    /** 考勤扣款 */
    @Excel(name = "考勤扣款")
    private BigDecimal attendanceDeduction;

    /** 工作日加班小时 */
    private BigDecimal workdayOvertimeHours;

    /** 周末加班小时 */
    private BigDecimal weekendOvertimeHours;

    /** 节假日加班小时 */
    private BigDecimal holidayOvertimeHours;

    /** 加班工资 */
    @Excel(name = "加班工资")
    private BigDecimal overtimePay;

    /** 社保个人部分 */
    @Excel(name = "社保")
    private BigDecimal socialInsurance;

    /** 公积金个人部分 */
    @Excel(name = "公积金")
    private BigDecimal housingFund;

    /** 应税收入 */
    private BigDecimal taxableIncome;

    /** 个人所得税 */
    @Excel(name = "个税")
    private BigDecimal tax;

    /** 实发工资 */
    @Excel(name = "实发工资")
    private BigDecimal netSalary;

    /** 状态(0正常 1已作废) */
    private String status;

    // ========== getter / setter ==========

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getEmployeeId() { return employeeId; }
    public void setEmployeeId(Long employeeId) { this.employeeId = employeeId; }

    public String getEmployeeName() { return employeeName; }
    public void setEmployeeName(String employeeName) { this.employeeName = employeeName; }

    public String getDeptName() { return deptName; }
    public void setDeptName(String deptName) { this.deptName = deptName; }

    public String getMonth() { return month; }
    public void setMonth(String month) { this.month = month; }

    public BigDecimal getBaseSalary() { return baseSalary; }
    public void setBaseSalary(BigDecimal baseSalary) { this.baseSalary = baseSalary; }

    public int getRequiredDays() { return requiredDays; }
    public void setRequiredDays(int requiredDays) { this.requiredDays = requiredDays; }

    public BigDecimal getActualDays() { return actualDays; }
    public void setActualDays(BigDecimal actualDays) { this.actualDays = actualDays; }

    public BigDecimal getDailySalary() { return dailySalary; }
    public void setDailySalary(BigDecimal dailySalary) { this.dailySalary = dailySalary; }

    public BigDecimal getAttendanceSalary() { return attendanceSalary; }
    public void setAttendanceSalary(BigDecimal attendanceSalary) { this.attendanceSalary = attendanceSalary; }

    public int getLateCount() { return lateCount; }
    public void setLateCount(int lateCount) { this.lateCount = lateCount; }

    public int getEarlyLeaveCount() { return earlyLeaveCount; }
    public void setEarlyLeaveCount(int earlyLeaveCount) { this.earlyLeaveCount = earlyLeaveCount; }

    public int getMissedPunchCount() { return missedPunchCount; }
    public void setMissedPunchCount(int missedPunchCount) { this.missedPunchCount = missedPunchCount; }

    public int getAbsentDays() { return absentDays; }
    public void setAbsentDays(int absentDays) { this.absentDays = absentDays; }

    public BigDecimal getAttendanceDeduction() { return attendanceDeduction; }
    public void setAttendanceDeduction(BigDecimal attendanceDeduction) { this.attendanceDeduction = attendanceDeduction; }

    public BigDecimal getWorkdayOvertimeHours() { return workdayOvertimeHours; }
    public void setWorkdayOvertimeHours(BigDecimal workdayOvertimeHours) { this.workdayOvertimeHours = workdayOvertimeHours; }

    public BigDecimal getWeekendOvertimeHours() { return weekendOvertimeHours; }
    public void setWeekendOvertimeHours(BigDecimal weekendOvertimeHours) { this.weekendOvertimeHours = weekendOvertimeHours; }

    public BigDecimal getHolidayOvertimeHours() { return holidayOvertimeHours; }
    public void setHolidayOvertimeHours(BigDecimal holidayOvertimeHours) { this.holidayOvertimeHours = holidayOvertimeHours; }

    public BigDecimal getOvertimePay() { return overtimePay; }
    public void setOvertimePay(BigDecimal overtimePay) { this.overtimePay = overtimePay; }

    public BigDecimal getSocialInsurance() { return socialInsurance; }
    public void setSocialInsurance(BigDecimal socialInsurance) { this.socialInsurance = socialInsurance; }

    public BigDecimal getHousingFund() { return housingFund; }
    public void setHousingFund(BigDecimal housingFund) { this.housingFund = housingFund; }

    public BigDecimal getTaxableIncome() { return taxableIncome; }
    public void setTaxableIncome(BigDecimal taxableIncome) { this.taxableIncome = taxableIncome; }

    public BigDecimal getTax() { return tax; }
    public void setTax(BigDecimal tax) { this.tax = tax; }

    public BigDecimal getNetSalary() { return netSalary; }
    public void setNetSalary(BigDecimal netSalary) { this.netSalary = netSalary; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
