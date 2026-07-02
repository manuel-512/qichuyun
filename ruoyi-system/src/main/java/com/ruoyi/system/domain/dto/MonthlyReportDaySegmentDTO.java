package com.ruoyi.system.domain.dto;

/**
 * 月报单日段详情
 */
public class MonthlyReportDaySegmentDTO
{
    private Long recordId;
    private Long clockType;
    private Long status;
    private Long attendanceType;
    private String displayStatus;
    private String displayStatusText;
    private Boolean makeupCorrected;
    private String remark;
    private String clockTime;
    private Boolean exists;

    public Long getRecordId()
    {
        return recordId;
    }

    public void setRecordId(Long recordId)
    {
        this.recordId = recordId;
    }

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

    public String getDisplayStatus()
    {
        return displayStatus;
    }

    public void setDisplayStatus(String displayStatus)
    {
        this.displayStatus = displayStatus;
    }

    public String getDisplayStatusText()
    {
        return displayStatusText;
    }

    public void setDisplayStatusText(String displayStatusText)
    {
        this.displayStatusText = displayStatusText;
    }

    public Boolean getMakeupCorrected()
    {
        return makeupCorrected;
    }

    public void setMakeupCorrected(Boolean makeupCorrected)
    {
        this.makeupCorrected = makeupCorrected;
    }

    public String getRemark()
    {
        return remark;
    }

    public void setRemark(String remark)
    {
        this.remark = remark;
    }

    public String getClockTime()
    {
        return clockTime;
    }

    public void setClockTime(String clockTime)
    {
        this.clockTime = clockTime;
    }

    public Boolean getExists()
    {
        return exists;
    }

    public void setExists(Boolean exists)
    {
        this.exists = exists;
    }
}
