package com.ruoyi.system.domain;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 法定节假日对象 legal_holiday_config
 * 
 * @author ruoyi
 * @date 2026-02-19
 */
public class LegalHolidayConfig extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;

    /** 节假日名称 */
    @Excel(name = "节假日名称")
    private String holidayName;

    /** 节假日日期 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Excel(name = "节假日日期", width = 30, dateFormat = "yyyy-MM-dd")
    private Date holidayDate;

    /** 类型 */
    @Excel(name = "类型")
    private Long holidayType;

    /** 年份 */
    @Excel(name = "年份")
    private Long year;

    public void setId(Long id) 
    {
        this.id = id;
    }

    public Long getId() 
    {
        return id;
    }

    public void setHolidayName(String holidayName) 
    {
        this.holidayName = holidayName;
    }

    public String getHolidayName() 
    {
        return holidayName;
    }

    public void setHolidayDate(Date holidayDate) 
    {
        this.holidayDate = holidayDate;
    }

    public Date getHolidayDate() 
    {
        return holidayDate;
    }

    public void setHolidayType(Long holidayType) 
    {
        this.holidayType = holidayType;
    }

    public Long getHolidayType() 
    {
        return holidayType;
    }

    public void setYear(Long year) 
    {
        this.year = year;
    }

    public Long getYear() 
    {
        return year;
    }

    @Override
    public String toString() {
        return new ToStringBuilder(this,ToStringStyle.MULTI_LINE_STYLE)
            .append("id", getId())
            .append("holidayName", getHolidayName())
            .append("holidayDate", getHolidayDate())
            .append("holidayType", getHolidayType())
            .append("year", getYear())
            .append("createTime", getCreateTime())
            .toString();
    }
}
