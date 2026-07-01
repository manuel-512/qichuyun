package com.ruoyi.system.domain;

import java.math.BigDecimal;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 年假额度对象 annual_leave_quota
 *
 * @author 伊甸
 * @date 2026-03-09
 */
public class AnnualLeaveQuota extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;

    /** 员工ID */
    private Long employeeId;

    /** 员工姓名 */
    private String employeeName;

    /** 年份 */
    private Integer year;

    /** 总天数 */
    private BigDecimal totalDays;

    /** 已使用天数 */
    private BigDecimal usedDays;

    /** 剩余天数 */
    private BigDecimal remainingDays;

    public void setId(Long id)
    {
        this.id = id;
    }

    public Long getId()
    {
        return id;
    }

    public void setEmployeeId(Long employeeId)
    {
        this.employeeId = employeeId;
    }

    public Long getEmployeeId()
    {
        return employeeId;
    }

    public void setEmployeeName(String employeeName)
    {
        this.employeeName = employeeName;
    }

    public String getEmployeeName()
    {
        return employeeName;
    }

    public void setYear(Integer year)
    {
        this.year = year;
    }

    public Integer getYear()
    {
        return year;
    }

    public void setTotalDays(BigDecimal totalDays)
    {
        this.totalDays = totalDays;
    }

    public BigDecimal getTotalDays()
    {
        return totalDays;
    }

    public void setUsedDays(BigDecimal usedDays)
    {
        this.usedDays = usedDays;
    }

    public BigDecimal getUsedDays()
    {
        return usedDays;
    }

    public void setRemainingDays(BigDecimal remainingDays)
    {
        this.remainingDays = remainingDays;
    }

    public BigDecimal getRemainingDays()
    {
        return remainingDays;
    }
}
