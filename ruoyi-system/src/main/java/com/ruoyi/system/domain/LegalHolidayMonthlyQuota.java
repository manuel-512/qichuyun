package com.ruoyi.system.domain;

import java.math.BigDecimal;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * Company monthly legal holiday quota.
 */
public class LegalHolidayMonthlyQuota extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long id;

    @Excel(name = "Year")
    private Long year;

    @Excel(name = "Month")
    private Integer month;

    @Excel(name = "National Holiday Days")
    private BigDecimal nationalHolidayDays;

    @Excel(name = "Company Holiday Days")
    private BigDecimal companyHolidayDays;

    private Integer customized;

    public Long getId()
    {
        return id;
    }

    public void setId(Long id)
    {
        this.id = id;
    }

    public Long getYear()
    {
        return year;
    }

    public void setYear(Long year)
    {
        this.year = year;
    }

    public Integer getMonth()
    {
        return month;
    }

    public void setMonth(Integer month)
    {
        this.month = month;
    }

    public BigDecimal getNationalHolidayDays()
    {
        return nationalHolidayDays;
    }

    public void setNationalHolidayDays(BigDecimal nationalHolidayDays)
    {
        this.nationalHolidayDays = nationalHolidayDays;
    }

    public BigDecimal getCompanyHolidayDays()
    {
        return companyHolidayDays;
    }

    public void setCompanyHolidayDays(BigDecimal companyHolidayDays)
    {
        this.companyHolidayDays = companyHolidayDays;
    }

    public Integer getCustomized()
    {
        return customized;
    }

    public void setCustomized(Integer customized)
    {
        this.customized = customized;
    }
}
