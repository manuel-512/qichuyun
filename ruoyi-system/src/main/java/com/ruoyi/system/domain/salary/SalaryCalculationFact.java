package com.ruoyi.system.domain.salary;

import java.math.BigDecimal;

/**
 * 工资计算事实对象 - 传入Drools规则引擎的数据载体
 *
 * @author ruoyi
 */
public class SalaryCalculationFact
{
    /** 员工ID */
    private Long employeeId;

    /** 员工姓名 */
    private String employeeName;

    /** 计算月份 (yyyy-MM) */
    private String month;

    /** 基本工资 */
    private BigDecimal baseSalary = BigDecimal.ZERO;

    /** 应出勤天数 */
    private int requiredDays;

    /** 实际出勤天数 */
    private BigDecimal actualDays = BigDecimal.ZERO;

    /** 迟到次数 */
    private int lateCount;

    /** 早退次数 */
    private int earlyLeaveCount;

    /** 缺勤天数 */
    private int absentDays;

    /** 缺卡次数 */
    private int missedPunchCount;

    /** 工作日加班小时数 */
    private BigDecimal workdayOvertimeHours = BigDecimal.ZERO;

    /** 周末加班小时数 */
    private BigDecimal weekendOvertimeHours = BigDecimal.ZERO;

    /** 法定节假日加班小时数 */
    private BigDecimal holidayOvertimeHours = BigDecimal.ZERO;

    /** 考勤扣款 */
    private BigDecimal attendanceDeduction = BigDecimal.ZERO;

    /** 日薪 */
    private BigDecimal dailySalary = BigDecimal.ZERO;

    /** 考勤工资（日薪×出勤天数） */
    private BigDecimal attendanceSalary = BigDecimal.ZERO;

    /** 加班工资 */
    private BigDecimal overtimePay = BigDecimal.ZERO;

    /** 社保个人部分 */
    private BigDecimal socialInsurance = BigDecimal.ZERO;

    /** 公积金个人部分 */
    private BigDecimal housingFund = BigDecimal.ZERO;

    /** 应税收入 */
    private BigDecimal taxableIncome = BigDecimal.ZERO;

    /** 个人所得税 */
    private BigDecimal tax = BigDecimal.ZERO;

    /** 实发工资 */
    private BigDecimal netSalary = BigDecimal.ZERO;

    // ========== getter / setter ==========

    public Long getEmployeeId()
    {
        return employeeId;
    }

    public void setEmployeeId(Long employeeId)
    {
        this.employeeId = employeeId;
    }

    public String getEmployeeName()
    {
        return employeeName;
    }

    public void setEmployeeName(String employeeName)
    {
        this.employeeName = employeeName;
    }

    public String getMonth()
    {
        return month;
    }

    public void setMonth(String month)
    {
        this.month = month;
    }

    public BigDecimal getBaseSalary()
    {
        return baseSalary;
    }

    public void setBaseSalary(BigDecimal baseSalary)
    {
        this.baseSalary = baseSalary;
    }

    public int getRequiredDays()
    {
        return requiredDays;
    }

    public void setRequiredDays(int requiredDays)
    {
        this.requiredDays = requiredDays;
    }

    public BigDecimal getActualDays()
    {
        return actualDays;
    }

    public void setActualDays(BigDecimal actualDays)
    {
        this.actualDays = actualDays;
    }

    public int getLateCount()
    {
        return lateCount;
    }

    public void setLateCount(int lateCount)
    {
        this.lateCount = lateCount;
    }

    public int getEarlyLeaveCount()
    {
        return earlyLeaveCount;
    }

    public void setEarlyLeaveCount(int earlyLeaveCount)
    {
        this.earlyLeaveCount = earlyLeaveCount;
    }

    public int getAbsentDays()
    {
        return absentDays;
    }

    public void setAbsentDays(int absentDays)
    {
        this.absentDays = absentDays;
    }

    public int getMissedPunchCount()
    {
        return missedPunchCount;
    }

    public void setMissedPunchCount(int missedPunchCount)
    {
        this.missedPunchCount = missedPunchCount;
    }

    public BigDecimal getWorkdayOvertimeHours()
    {
        return workdayOvertimeHours;
    }

    public void setWorkdayOvertimeHours(BigDecimal workdayOvertimeHours)
    {
        this.workdayOvertimeHours = workdayOvertimeHours;
    }

    public BigDecimal getWeekendOvertimeHours()
    {
        return weekendOvertimeHours;
    }

    public void setWeekendOvertimeHours(BigDecimal weekendOvertimeHours)
    {
        this.weekendOvertimeHours = weekendOvertimeHours;
    }

    public BigDecimal getHolidayOvertimeHours()
    {
        return holidayOvertimeHours;
    }

    public void setHolidayOvertimeHours(BigDecimal holidayOvertimeHours)
    {
        this.holidayOvertimeHours = holidayOvertimeHours;
    }

    public BigDecimal getAttendanceDeduction()
    {
        return attendanceDeduction;
    }

    public void setAttendanceDeduction(BigDecimal attendanceDeduction)
    {
        this.attendanceDeduction = attendanceDeduction;
    }

    public BigDecimal getDailySalary()
    {
        return dailySalary;
    }

    public void setDailySalary(BigDecimal dailySalary)
    {
        this.dailySalary = dailySalary;
    }

    public BigDecimal getAttendanceSalary()
    {
        return attendanceSalary;
    }

    public void setAttendanceSalary(BigDecimal attendanceSalary)
    {
        this.attendanceSalary = attendanceSalary;
    }

    public BigDecimal getOvertimePay()
    {
        return overtimePay;
    }

    public void setOvertimePay(BigDecimal overtimePay)
    {
        this.overtimePay = overtimePay;
    }

    public BigDecimal getSocialInsurance()
    {
        return socialInsurance;
    }

    public void setSocialInsurance(BigDecimal socialInsurance)
    {
        this.socialInsurance = socialInsurance;
    }

    public BigDecimal getHousingFund()
    {
        return housingFund;
    }

    public void setHousingFund(BigDecimal housingFund)
    {
        this.housingFund = housingFund;
    }

    public BigDecimal getTaxableIncome()
    {
        return taxableIncome;
    }

    public void setTaxableIncome(BigDecimal taxableIncome)
    {
        this.taxableIncome = taxableIncome;
    }

    public BigDecimal getTax()
    {
        return tax;
    }

    public void setTax(BigDecimal tax)
    {
        this.tax = tax;
    }

    public BigDecimal getNetSalary()
    {
        return netSalary;
    }

    public void setNetSalary(BigDecimal netSalary)
    {
        this.netSalary = netSalary;
    }

    @Override
    public String toString()
    {
        return "SalaryCalculationFact{" +
                "employeeName='" + employeeName + '\'' +
                ", month='" + month + '\'' +
                ", baseSalary=" + baseSalary +
                ", dailySalary=" + dailySalary +
                ", attendanceSalary=" + attendanceSalary +
                ", attendanceDeduction=" + attendanceDeduction +
                ", overtimePay=" + overtimePay +
                ", netSalary=" + netSalary +
                '}';
    }
}
