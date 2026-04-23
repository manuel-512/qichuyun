package com.ruoyi.system.domain;

import java.math.BigDecimal;
import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

/**
 * Day off quota adjustment record.
 */
public class DayOffAdjustment extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** Primary key */
    private Long id;

    /** Employee ID */
    @Excel(name = "Employee ID")
    private Long employeeId;

    /** Adjustment date */
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Excel(name = "Adjustment Date", width = 20, dateFormat = "yyyy-MM-dd")
    private Date adjustDate;

    /** Adjustment days (positive to restore, negative to deduct) */
    @Excel(name = "Adjustment Days")
    private BigDecimal adjustDays;

    /** Adjustment reason */
    @Excel(name = "Reason")
    private String reason;

    /** Operator ID */
    private Long operatorId;

    /** Operator name */
    @Excel(name = "Operator")
    private String operatorName;

    public Long getId()
    {
        return id;
    }

    public void setId(Long id)
    {
        this.id = id;
    }

    public Long getEmployeeId()
    {
        return employeeId;
    }

    public void setEmployeeId(Long employeeId)
    {
        this.employeeId = employeeId;
    }

    public Date getAdjustDate()
    {
        return adjustDate;
    }

    public void setAdjustDate(Date adjustDate)
    {
        this.adjustDate = adjustDate;
    }

    public BigDecimal getAdjustDays()
    {
        return adjustDays;
    }

    public void setAdjustDays(BigDecimal adjustDays)
    {
        this.adjustDays = adjustDays;
    }

    public String getReason()
    {
        return reason;
    }

    public void setReason(String reason)
    {
        this.reason = reason;
    }

    public Long getOperatorId()
    {
        return operatorId;
    }

    public void setOperatorId(Long operatorId)
    {
        this.operatorId = operatorId;
    }

    public String getOperatorName()
    {
        return operatorName;
    }

    public void setOperatorName(String operatorName)
    {
        this.operatorName = operatorName;
    }

    @Override
    public String toString()
    {
        return new ToStringBuilder(this, ToStringStyle.MULTI_LINE_STYLE)
            .append("id", getId())
            .append("employeeId", getEmployeeId())
            .append("adjustDate", getAdjustDate())
            .append("adjustDays", getAdjustDays())
            .append("reason", getReason())
            .append("operatorId", getOperatorId())
            .append("operatorName", getOperatorName())
            .append("createTime", getCreateTime())
            .toString();
    }
}
