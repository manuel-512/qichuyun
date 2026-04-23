package com.ruoyi.system.domain;

import java.math.BigDecimal;
import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 考勤记录对象 attendance_record
 * 
 * @author 伊甸
 * @date 2026-02-20
 */
public class AttendanceRecord extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;

    /** 员工ID */
    @Excel(name = "员工ID")
    private Long employeeId;

    /** 员工姓名 */
    @Excel(name = "员工姓名")
    private String employeeName;

    /** 部门ID */
    @Excel(name = "部门ID")
    private Long deptId;

    /** 部门名称 */
    @Excel(name = "部门名称")
    private String deptName;

    /** 打卡类型 */
    @Excel(name = "打卡类型", readConverterExp = "1=上班打卡,2=下班打卡")
    private Long clockType;

    /** 考勤类型 */
    @Excel(name = "考勤类型", readConverterExp = "1=普通打卡,2=外勤打卡,3=系统标记")
    private Long attendanceType;

    /** 打卡时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Excel(name = "打卡时间", width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date clockTime;

    /** 纬度 */
    private BigDecimal gpsLat;

    /** 经度 */
    private BigDecimal gpsLng;

    /** 详细地址 */
    @Excel(name = "详细地址")
    private String address;

    /** 人脸照片URL */
    private String facePhoto;

    /** 现场照片URL（外勤打卡用） */
    private String scenePhoto;

    /** 是否外勤模式 */
    @Excel(name = "是否外勤模式", readConverterExp = "0=否,1=是")
    private Long isFieldWork;

    /** 外勤地点名称 */
    @Excel(name = "外勤地点名称")
    private String fieldLocationName;

    /** 外勤事由 */
    private String fieldReason;

    /** 状态 */
    @Excel(name = "状态", readConverterExp = "0=正常,1=迟到,2=早退,3=缺卡,4=缺勤,5=请假,6=调休")
    private Long status;

    /** 是否已申诉（0否/1是） */
    @Excel(name = "是否已申诉", readConverterExp = "0=否,1=是")
    private Long isAppealed;

    /** 申诉状态 */
    @Excel(name = "申诉状态", readConverterExp = "0=未申诉,1=待审核,2=已通过,3=已拒绝")
    private Long appealStatus;

    /** 修正原因 */
    private String correctionReason;

    /** 修正人ID */
    private Long correctedBy;

    /** 修正时间 */
    private Date correctedTime;

    /** 是否半天(0否1是) */
    private Integer isHalfDay;

    /** 开始打卡时间（查询参数） */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private String beginClockTime;

    /** 结束打卡时间（查询参数） */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private String endClockTime;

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

    public void setDeptId(Long deptId) 
    {
        this.deptId = deptId;
    }

    public Long getDeptId() 
    {
        return deptId;
    }

    public void setDeptName(String deptName) 
    {
        this.deptName = deptName;
    }

    public String getDeptName() 
    {
        return deptName;
    }

    public void setClockType(Long clockType) 
    {
        this.clockType = clockType;
    }

    public Long getClockType() 
    {
        return clockType;
    }

    public void setAttendanceType(Long attendanceType) 
    {
        this.attendanceType = attendanceType;
    }

    public Long getAttendanceType() 
    {
        return attendanceType;
    }

    public void setClockTime(Date clockTime) 
    {
        this.clockTime = clockTime;
    }

    public Date getClockTime() 
    {
        return clockTime;
    }

    public void setGpsLat(BigDecimal gpsLat) 
    {
        this.gpsLat = gpsLat;
    }

    public BigDecimal getGpsLat() 
    {
        return gpsLat;
    }

    public void setGpsLng(BigDecimal gpsLng) 
    {
        this.gpsLng = gpsLng;
    }

    public BigDecimal getGpsLng() 
    {
        return gpsLng;
    }

    public void setAddress(String address) 
    {
        this.address = address;
    }

    public String getAddress() 
    {
        return address;
    }

    public void setFacePhoto(String facePhoto) 
    {
        this.facePhoto = facePhoto;
    }

    public String getFacePhoto() 
    {
        return facePhoto;
    }

    public void setScenePhoto(String scenePhoto) 
    {
        this.scenePhoto = scenePhoto;
    }

    public String getScenePhoto() 
    {
        return scenePhoto;
    }

    public void setIsFieldWork(Long isFieldWork) 
    {
        this.isFieldWork = isFieldWork;
    }

    public Long getIsFieldWork() 
    {
        return isFieldWork;
    }

    public void setFieldLocationName(String fieldLocationName) 
    {
        this.fieldLocationName = fieldLocationName;
    }

    public String getFieldLocationName() 
    {
        return fieldLocationName;
    }

    public void setFieldReason(String fieldReason) 
    {
        this.fieldReason = fieldReason;
    }

    public String getFieldReason() 
    {
        return fieldReason;
    }

    public void setStatus(Long status) 
    {
        this.status = status;
    }

    public Long getStatus() 
    {
        return status;
    }

    public void setIsAppealed(Long isAppealed) 
    {
        this.isAppealed = isAppealed;
    }

    public Long getIsAppealed() 
    {
        return isAppealed;
    }

    public void setAppealStatus(Long appealStatus) 
    {
        this.appealStatus = appealStatus;
    }

    public Long getAppealStatus() 
    {
        return appealStatus;
    }

    public void setCorrectionReason(String correctionReason) 
    {
        this.correctionReason = correctionReason;
    }

    public String getCorrectionReason() 
    {
        return correctionReason;
    }

    public void setCorrectedBy(Long correctedBy) 
    {
        this.correctedBy = correctedBy;
    }

    public Long getCorrectedBy() 
    {
        return correctedBy;
    }

    public void setCorrectedTime(Date correctedTime) 
    {
        this.correctedTime = correctedTime;
    }

    public Date getCorrectedTime()
    {
        return correctedTime;
    }

    public void setBeginClockTime(String beginClockTime)
    {
        this.beginClockTime = beginClockTime;
    }

    public String getBeginClockTime()
    {
        return beginClockTime;
    }

    public void setEndClockTime(String endClockTime)
    {
        this.endClockTime = endClockTime;
    }

    public String getEndClockTime()
    {
        return endClockTime;
    }

    public Integer getIsHalfDay() { return isHalfDay; }
    public void setIsHalfDay(Integer isHalfDay) { this.isHalfDay = isHalfDay; }

    @Override
    public String toString() {
        return new ToStringBuilder(this,ToStringStyle.MULTI_LINE_STYLE)
            .append("id", getId())
            .append("employeeId", getEmployeeId())
            .append("employeeName", getEmployeeName())
            .append("deptId", getDeptId())
            .append("deptName", getDeptName())
            .append("clockType", getClockType())
            .append("attendanceType", getAttendanceType())
            .append("clockTime", getClockTime())
            .append("gpsLat", getGpsLat())
            .append("gpsLng", getGpsLng())
            .append("address", getAddress())
            .append("facePhoto", getFacePhoto())
            .append("scenePhoto", getScenePhoto())
            .append("isFieldWork", getIsFieldWork())
            .append("fieldLocationName", getFieldLocationName())
            .append("fieldReason", getFieldReason())
            .append("status", getStatus())
            .append("isAppealed", getIsAppealed())
            .append("appealStatus", getAppealStatus())
            .append("correctionReason", getCorrectionReason())
            .append("correctedBy", getCorrectedBy())
            .append("correctedTime", getCorrectedTime())
            .append("remark", getRemark())
            .append("createTime", getCreateTime())
            .append("updateTime", getUpdateTime())
            .toString();
    }
}
