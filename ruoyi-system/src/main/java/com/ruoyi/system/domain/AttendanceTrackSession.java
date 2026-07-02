package com.ruoyi.system.domain;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.core.domain.BaseEntity;

public class AttendanceTrackSession extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    public static final String STATUS_TRACKING = "tracking";
    public static final String STATUS_PAUSED = "paused";
    public static final String STATUS_INTERRUPTED = "interrupted";
    public static final String STATUS_CLOSED = "closed";
    public static final String STATUS_EXEMPT = "exempt";

    private Long id;
    private Long employeeId;
    private String employeeName;
    private Long deptId;
    private String deptName;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date trackDate;

    private String status;
    private String source;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date startTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date endTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date lastHeartbeatTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date expectedEndTime;

    private Integer heartbeatTimeoutSeconds;
    private Integer pointCount;
    private String startReason;
    private String closeReason;
    private String interruptReason;
    private String processStatus;
    private Long processBy;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date processTime;

    private String processRemark;
    private String beginTrackDate;
    private String endTrackDate;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getEmployeeId() { return employeeId; }
    public void setEmployeeId(Long employeeId) { this.employeeId = employeeId; }

    public String getEmployeeName() { return employeeName; }
    public void setEmployeeName(String employeeName) { this.employeeName = employeeName; }

    public Long getDeptId() { return deptId; }
    public void setDeptId(Long deptId) { this.deptId = deptId; }

    public String getDeptName() { return deptName; }
    public void setDeptName(String deptName) { this.deptName = deptName; }

    public Date getTrackDate() { return trackDate; }
    public void setTrackDate(Date trackDate) { this.trackDate = trackDate; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }

    public Date getStartTime() { return startTime; }
    public void setStartTime(Date startTime) { this.startTime = startTime; }

    public Date getEndTime() { return endTime; }
    public void setEndTime(Date endTime) { this.endTime = endTime; }

    public Date getLastHeartbeatTime() { return lastHeartbeatTime; }
    public void setLastHeartbeatTime(Date lastHeartbeatTime) { this.lastHeartbeatTime = lastHeartbeatTime; }

    public Date getExpectedEndTime() { return expectedEndTime; }
    public void setExpectedEndTime(Date expectedEndTime) { this.expectedEndTime = expectedEndTime; }

    public Integer getHeartbeatTimeoutSeconds() { return heartbeatTimeoutSeconds; }
    public void setHeartbeatTimeoutSeconds(Integer heartbeatTimeoutSeconds) { this.heartbeatTimeoutSeconds = heartbeatTimeoutSeconds; }

    public Integer getPointCount() { return pointCount; }
    public void setPointCount(Integer pointCount) { this.pointCount = pointCount; }

    public String getStartReason() { return startReason; }
    public void setStartReason(String startReason) { this.startReason = startReason; }

    public String getCloseReason() { return closeReason; }
    public void setCloseReason(String closeReason) { this.closeReason = closeReason; }

    public String getInterruptReason() { return interruptReason; }
    public void setInterruptReason(String interruptReason) { this.interruptReason = interruptReason; }

    public String getProcessStatus() { return processStatus; }
    public void setProcessStatus(String processStatus) { this.processStatus = processStatus; }

    public Long getProcessBy() { return processBy; }
    public void setProcessBy(Long processBy) { this.processBy = processBy; }

    public Date getProcessTime() { return processTime; }
    public void setProcessTime(Date processTime) { this.processTime = processTime; }

    public String getProcessRemark() { return processRemark; }
    public void setProcessRemark(String processRemark) { this.processRemark = processRemark; }

    public String getBeginTrackDate() { return beginTrackDate; }
    public void setBeginTrackDate(String beginTrackDate) { this.beginTrackDate = beginTrackDate; }

    public String getEndTrackDate() { return endTrackDate; }
    public void setEndTrackDate(String endTrackDate) { this.endTrackDate = endTrackDate; }
}
