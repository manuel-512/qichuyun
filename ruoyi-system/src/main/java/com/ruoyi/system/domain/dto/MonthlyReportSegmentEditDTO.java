package com.ruoyi.system.domain.dto;

/**
 * 月报编辑段落
 */
public class MonthlyReportSegmentEditDTO
{
    private Long clockType;
    private Long status;
    private Long attendanceType;
    private String remark;
    private Boolean enabled;

    public Long getClockType()
    {
        return clockType;
    }

    public void setClockType(Long clockType)
    {
        this.clockType = clockType;
    }

    public Long getStatus()
    {
        return status;
    }

    public void setStatus(Long status)
    {
        this.status = status;
    }

    public Long getAttendanceType()
    {
        return attendanceType;
    }

    public void setAttendanceType(Long attendanceType)
    {
        this.attendanceType = attendanceType;
    }

    public String getRemark()
    {
        return remark;
    }

    public void setRemark(String remark)
    {
        this.remark = remark;
    }

    public Boolean getEnabled()
    {
        return enabled;
    }

    public void setEnabled(Boolean enabled)
    {
        this.enabled = enabled;
    }
}
