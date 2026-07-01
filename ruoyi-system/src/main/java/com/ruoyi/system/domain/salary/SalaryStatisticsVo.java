package com.ruoyi.system.domain.salary;

import java.math.BigDecimal;

/**
 * 工资统计VO
 */
public class SalaryStatisticsVo
{
    /** 统计月份 */
    private String month;

    /** 统计维度（部门名称 / "全公司"） */
    private String dimension;

    /** 人数 */
    private int headCount;

    /** 工资总额 */
    private BigDecimal totalSalary = BigDecimal.ZERO;

    /** 平均工资 */
    private BigDecimal avgSalary = BigDecimal.ZERO;

    /** 最高工资 */
    private BigDecimal maxSalary = BigDecimal.ZERO;

    /** 最低工资 */
    private BigDecimal minSalary = BigDecimal.ZERO;

    /** 总考勤扣款 */
    private BigDecimal totalDeduction = BigDecimal.ZERO;

    /** 总加班费 */
    private BigDecimal totalOvertimePay = BigDecimal.ZERO;

    /** 总个税 */
    private BigDecimal totalTax = BigDecimal.ZERO;

    // ========== getter / setter ==========

    public String getMonth() { return month; }
    public void setMonth(String month) { this.month = month; }

    public String getDimension() { return dimension; }
    public void setDimension(String dimension) { this.dimension = dimension; }

    public int getHeadCount() { return headCount; }
    public void setHeadCount(int headCount) { this.headCount = headCount; }

    public BigDecimal getTotalSalary() { return totalSalary; }
    public void setTotalSalary(BigDecimal totalSalary) { this.totalSalary = totalSalary; }

    public BigDecimal getAvgSalary() { return avgSalary; }
    public void setAvgSalary(BigDecimal avgSalary) { this.avgSalary = avgSalary; }

    public BigDecimal getMaxSalary() { return maxSalary; }
    public void setMaxSalary(BigDecimal maxSalary) { this.maxSalary = maxSalary; }

    public BigDecimal getMinSalary() { return minSalary; }
    public void setMinSalary(BigDecimal minSalary) { this.minSalary = minSalary; }

    public BigDecimal getTotalDeduction() { return totalDeduction; }
    public void setTotalDeduction(BigDecimal totalDeduction) { this.totalDeduction = totalDeduction; }

    public BigDecimal getTotalOvertimePay() { return totalOvertimePay; }
    public void setTotalOvertimePay(BigDecimal totalOvertimePay) { this.totalOvertimePay = totalOvertimePay; }

    public BigDecimal getTotalTax() { return totalTax; }
    public void setTotalTax(BigDecimal totalTax) { this.totalTax = totalTax; }
}
