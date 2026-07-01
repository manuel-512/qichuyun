package com.ruoyi.system.domain;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;

/**
 * 考勤记录修改审计对象 attendance_record_audit
 *
 * @author ruoyi
 */
public class AttendanceRecordAudit
{
    private Long id;
    private Long recordId;
    private Long employeeId;
    private Date recordDate;
    private Long clockType;
    private Long beforeStatus;
    private Long afterStatus;
    private Long beforeAttendanceType;
    private Long afterAttendanceType;
    private String beforeRemark;
    private String afterRemark;
    private Long operatorId;
    private String operatorName;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date operateTime;

    public Long getId()
    {
        return id;
    }

    public void setId(Long id)
    {
        this.id = id;
    }

    public Long getRecordId()
    {
        return recordId;
    }

    public void setRecordId(Long recordId)
    {
        this.recordId = recordId;
    }

    public Long getEmployeeId()
    {
        return employeeId;
    }

    public void setEmployeeId(Long employeeId)
    {
        this.employeeId = employeeId;
    }

    public Date getRecordDate()
    {
        return recordDate;
    }

    public void setRecordDate(Date recordDate)
    {
        this.recordDate = recordDate;
    }

    public Long getClockType()
    {
        return clockType;
    }

    public void setClockType(Long clockType)
    {
        this.clockType = clockType;
    }

    public Long getBeforeStatus()
    {
        return beforeStatus;
    }

    public void setBeforeStatus(Long beforeStatus)
    {
        this.beforeStatus = beforeStatus;
    }

    public Long getAfterStatus()
    {
        return afterStatus;
    }

    public void setAfterStatus(Long afterStatus)
    {
        this.afterStatus = afterStatus;
    }

    public Long getBeforeAttendanceType()
    {
        return beforeAttendanceType;
    }

    public void setBeforeAttendanceType(Long beforeAttendanceType)
    {
        this.beforeAttendanceType = beforeAttendanceType;
    }

    public Long getAfterAttendanceType()
    {
        return afterAttendanceType;
    }

    public void setAfterAttendanceType(Long afterAttendanceType)
    {
        this.afterAttendanceType = afterAttendanceType;
    }

    public String getBeforeRemark()
    {
        return beforeRemark;
    }

    public void setBeforeRemark(String beforeRemark)
    {
        this.beforeRemark = beforeRemark;
    }

    public String getAfterRemark()
    {
        return afterRemark;
    }

    public void setAfterRemark(String afterRemark)
    {
        this.afterRemark = afterRemark;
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

    public Date getOperateTime()
    {
        return operateTime;
    }

    public void setOperateTime(Date operateTime)
    {
        this.operateTime = operateTime;
    }
}
