package com.ruoyi.system.domain;

import java.math.BigDecimal;
import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;
import com.ruoyi.system.domain.dto.AttendanceLocationRiskRequest;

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

    /** 迟到原因 */
    private String lateReason;

    /** 迟到现场照片URL */
    private String lateScenePhoto;

    /** 打卡请求ID */
    private String clockRequestId;

    /** 风险等级 */
    @Excel(name = "风险等级")
    private String riskLevel;

    /** 风险类型 */
    @Excel(name = "风险类型")
    private String riskTypes;

    /** 设备风险类型 */
    @Excel(name = "设备风险类型")
    private String deviceRiskType;

    /** 是否确认异常设备打卡 */
    @Excel(name = "是否确认异常设备打卡", readConverterExp = "0=否,1=是")
    private Long deviceRiskConfirmed;

    /** 设备归属人ID */
    private Long deviceOwnerId;

    /** 设备归属人姓名 */
    @Excel(name = "设备归属人")
    private String deviceOwnerName;

    /** 异常现场照片URL */
    @Excel(name = "异常现场照片")
    private String abnormalScenePhoto;

    /** 异常备注 */
    @Excel(name = "异常备注")
    private String abnormalRemark;

    /** 异常处理状态 */
    @Excel(name = "异常处理状态")
    private String abnormalProcessStatus;

    /** 异常处理人 */
    private Long abnormalProcessBy;

    /** 异常处理时间 */
    private Date abnormalProcessTime;

    /** 异常处理意见 */
    private String abnormalProcessRemark;

    /** 状态 */
    @Excel(name = "状态", readConverterExp = "0=正常,1=迟到,2=早退,3=缺卡,4=缺勤,5=请假,6=调休")
    private Long status;

    /** 调休额度类型（1普通调休/2法定带薪假期） */
    private Integer quotaType;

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

    /** Device fingerprint submitted by Web/App. Not persisted directly. */
    private String deviceToken;

    /** Device platform/type submitted by Web/App. Not persisted directly. */
    private String deviceType;

    /** Device model/name submitted by Web/App. Not persisted directly. */
    private String deviceModel;

    /** 1 means user confirmed clocking from a device bound to another user. */
    private Long deviceMismatchConfirmed;

    /** Trusted device id for cryptographic clock verification. */
    private String trustedDeviceId;

    /** One-time challenge id issued by the server. */
    private String trustedChallengeId;

    /** Signature over the one-time challenge. */
    private String trustedSignature;

    /** Location anti-cheat evidence submitted by App. Not persisted directly. */
    private AttendanceLocationRiskRequest locationRisk;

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

    public void setLateReason(String lateReason)
    {
        this.lateReason = lateReason;
    }

    public String getLateReason()
    {
        return lateReason;
    }

    public void setLateScenePhoto(String lateScenePhoto)
    {
        this.lateScenePhoto = lateScenePhoto;
    }

    public String getLateScenePhoto()
    {
        return lateScenePhoto;
    }

    public String getClockRequestId() { return clockRequestId; }
    public void setClockRequestId(String clockRequestId) { this.clockRequestId = clockRequestId; }

    public String getRiskLevel() { return riskLevel; }
    public void setRiskLevel(String riskLevel) { this.riskLevel = riskLevel; }

    public String getRiskTypes() { return riskTypes; }
    public void setRiskTypes(String riskTypes) { this.riskTypes = riskTypes; }

    public String getDeviceRiskType() { return deviceRiskType; }
    public void setDeviceRiskType(String deviceRiskType) { this.deviceRiskType = deviceRiskType; }

    public Long getDeviceRiskConfirmed() { return deviceRiskConfirmed; }
    public void setDeviceRiskConfirmed(Long deviceRiskConfirmed) { this.deviceRiskConfirmed = deviceRiskConfirmed; }

    public Long getDeviceOwnerId() { return deviceOwnerId; }
    public void setDeviceOwnerId(Long deviceOwnerId) { this.deviceOwnerId = deviceOwnerId; }

    public String getDeviceOwnerName() { return deviceOwnerName; }
    public void setDeviceOwnerName(String deviceOwnerName) { this.deviceOwnerName = deviceOwnerName; }

    public String getAbnormalScenePhoto() { return abnormalScenePhoto; }
    public void setAbnormalScenePhoto(String abnormalScenePhoto) { this.abnormalScenePhoto = abnormalScenePhoto; }

    public String getAbnormalRemark() { return abnormalRemark; }
    public void setAbnormalRemark(String abnormalRemark) { this.abnormalRemark = abnormalRemark; }

    public String getAbnormalProcessStatus() { return abnormalProcessStatus; }
    public void setAbnormalProcessStatus(String abnormalProcessStatus) { this.abnormalProcessStatus = abnormalProcessStatus; }

    public Long getAbnormalProcessBy() { return abnormalProcessBy; }
    public void setAbnormalProcessBy(Long abnormalProcessBy) { this.abnormalProcessBy = abnormalProcessBy; }

    public Date getAbnormalProcessTime() { return abnormalProcessTime; }
    public void setAbnormalProcessTime(Date abnormalProcessTime) { this.abnormalProcessTime = abnormalProcessTime; }

    public String getAbnormalProcessRemark() { return abnormalProcessRemark; }
    public void setAbnormalProcessRemark(String abnormalProcessRemark) { this.abnormalProcessRemark = abnormalProcessRemark; }

    public void setStatus(Long status) 
    {
        this.status = status;
    }

    public Long getStatus() 
    {
        return status;
    }

    public Integer getQuotaType() { return quotaType; }
    public void setQuotaType(Integer quotaType) { this.quotaType = quotaType; }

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

    public String getDeviceToken() { return deviceToken; }
    public void setDeviceToken(String deviceToken) { this.deviceToken = deviceToken; }

    public String getDeviceType() { return deviceType; }
    public void setDeviceType(String deviceType) { this.deviceType = deviceType; }

    public String getDeviceModel() { return deviceModel; }
    public void setDeviceModel(String deviceModel) { this.deviceModel = deviceModel; }

    public Long getDeviceMismatchConfirmed() { return deviceMismatchConfirmed; }
    public void setDeviceMismatchConfirmed(Long deviceMismatchConfirmed) { this.deviceMismatchConfirmed = deviceMismatchConfirmed; }

    public String getTrustedDeviceId() { return trustedDeviceId; }
    public void setTrustedDeviceId(String trustedDeviceId) { this.trustedDeviceId = trustedDeviceId; }

    public String getTrustedChallengeId() { return trustedChallengeId; }
    public void setTrustedChallengeId(String trustedChallengeId) { this.trustedChallengeId = trustedChallengeId; }

    public String getTrustedSignature() { return trustedSignature; }
    public void setTrustedSignature(String trustedSignature) { this.trustedSignature = trustedSignature; }

    public AttendanceLocationRiskRequest getLocationRisk() { return locationRisk; }
    public void setLocationRisk(AttendanceLocationRiskRequest locationRisk) { this.locationRisk = locationRisk; }

    /**
     * Approved makeup clock keeps status=0 for attendance calculations, while UI displays makeup.
     */
    public Boolean getMakeupCorrected()
    {
        return Long.valueOf(0L).equals(status)
            && (correctedTime != null || correctedBy != null)
            && StringUtils.containsAny(StringUtils.defaultString(correctionReason), "\u8865\u5361", "makeup", "Makeup");
    }

    public String getDisplayStatus()
    {
        if (Boolean.TRUE.equals(getMakeupCorrected())) {
            return "makeup";
        }
        return status == null ? "" : String.valueOf(status);
    }

    public String getDisplayStatusText()
    {
        if (Boolean.TRUE.equals(getMakeupCorrected())) {
            return "\u8865\u5361";
        }
        if (status == null) return "";
        if (Long.valueOf(0L).equals(status)) return "\u6B63\u5E38";
        if (Long.valueOf(1L).equals(status)) return "\u8FDF\u5230";
        if (Long.valueOf(2L).equals(status)) return "\u65E9\u9000";
        if (Long.valueOf(3L).equals(status)) return "\u7F3A\u5361";
        if (Long.valueOf(4L).equals(status)) return "\u7F3A\u52E4";
        if (Long.valueOf(5L).equals(status)) return "\u8BF7\u5047";
        if (Long.valueOf(6L).equals(status)) return "\u8C03\u4F11";
        return "";
    }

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
            .append("lateReason", getLateReason())
            .append("lateScenePhoto", getLateScenePhoto())
            .append("clockRequestId", getClockRequestId())
            .append("riskLevel", getRiskLevel())
            .append("riskTypes", getRiskTypes())
            .append("deviceRiskType", getDeviceRiskType())
            .append("deviceRiskConfirmed", getDeviceRiskConfirmed())
            .append("deviceOwnerId", getDeviceOwnerId())
            .append("deviceOwnerName", getDeviceOwnerName())
            .append("abnormalScenePhoto", getAbnormalScenePhoto())
            .append("abnormalRemark", getAbnormalRemark())
            .append("abnormalProcessStatus", getAbnormalProcessStatus())
            .append("abnormalProcessBy", getAbnormalProcessBy())
            .append("abnormalProcessTime", getAbnormalProcessTime())
            .append("abnormalProcessRemark", getAbnormalProcessRemark())
            .append("status", getStatus())
            .append("quotaType", getQuotaType())
            .append("isAppealed", getIsAppealed())
            .append("appealStatus", getAppealStatus())
            .append("correctionReason", getCorrectionReason())
            .append("correctedBy", getCorrectedBy())
            .append("correctedTime", getCorrectedTime())
            .append("deviceToken", getDeviceToken())
            .append("deviceType", getDeviceType())
            .append("deviceModel", getDeviceModel())
            .append("deviceMismatchConfirmed", getDeviceMismatchConfirmed())
            .append("trustedDeviceId", getTrustedDeviceId())
            .append("trustedChallengeId", getTrustedChallengeId())
            .append("locationRisk", getLocationRisk())
            .append("remark", getRemark())
            .append("createTime", getCreateTime())
            .append("updateTime", getUpdateTime())
            .toString();
    }
}
