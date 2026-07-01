package com.ruoyi.system.domain;

import java.math.BigDecimal;
import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * GPS轨迹对象 gps_track
 *
 * @author 伊甸
 * @date 2026-02-27
 */
public class GpsTrack extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;

    /** 员工ID */
    @Excel(name = "员工ID")
    private Long employeeId;

    /** 员工姓名（非数据库字段，关联查询） */
    @Excel(name = "员工姓名")
    private String employeeName;

    /** 部门名称（非数据库字段，关联查询） */
    @Excel(name = "部门名称")
    private String deptName;

    /** 部门ID（非数据库字段，关联查询） */
    private Long deptId;

    /** 纬度 */
    private BigDecimal gpsLat;

    /** 经度 */
    private BigDecimal gpsLng;

    /** 详细地址 */
    @Excel(name = "详细地址")
    private String address;

    /** 定位精度（米） */
    private BigDecimal accuracy;

    /** 速度（km/h） */
    private BigDecimal speed;

    /** 记录时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Excel(name = "记录时间", width = 30, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date recordTime;

    /** 追踪模式（1=正常打卡 2=外勤） */
    @Excel(name = "追踪模式", readConverterExp = "1=正常打卡,2=外勤")
    private Integer trackMode;

    /** 是否已同步（0=未同步 1=已同步） */
    private Integer isSynced;

    /** 设备信息 */
    private String deviceInfo;

    /** 查询用：开始时间 */
    private String beginRecordTime;

    /** 查询用：结束时间 */
    private String endRecordTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getEmployeeId() { return employeeId; }
    public void setEmployeeId(Long employeeId) { this.employeeId = employeeId; }

    public String getEmployeeName() { return employeeName; }
    public void setEmployeeName(String employeeName) { this.employeeName = employeeName; }

    public String getDeptName() { return deptName; }
    public void setDeptName(String deptName) { this.deptName = deptName; }

    public Long getDeptId() { return deptId; }
    public void setDeptId(Long deptId) { this.deptId = deptId; }

    public BigDecimal getGpsLat() { return gpsLat; }
    public void setGpsLat(BigDecimal gpsLat) { this.gpsLat = gpsLat; }

    public BigDecimal getGpsLng() { return gpsLng; }
    public void setGpsLng(BigDecimal gpsLng) { this.gpsLng = gpsLng; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public BigDecimal getAccuracy() { return accuracy; }
    public void setAccuracy(BigDecimal accuracy) { this.accuracy = accuracy; }

    public BigDecimal getSpeed() { return speed; }
    public void setSpeed(BigDecimal speed) { this.speed = speed; }

    public Date getRecordTime() { return recordTime; }
    public void setRecordTime(Date recordTime) { this.recordTime = recordTime; }

    public Integer getTrackMode() { return trackMode; }
    public void setTrackMode(Integer trackMode) { this.trackMode = trackMode; }

    public Integer getIsSynced() { return isSynced; }
    public void setIsSynced(Integer isSynced) { this.isSynced = isSynced; }

    public String getDeviceInfo() { return deviceInfo; }
    public void setDeviceInfo(String deviceInfo) { this.deviceInfo = deviceInfo; }

    public String getBeginRecordTime() { return beginRecordTime; }
    public void setBeginRecordTime(String beginRecordTime) { this.beginRecordTime = beginRecordTime; }

    public String getEndRecordTime() { return endRecordTime; }
    public void setEndRecordTime(String endRecordTime) { this.endRecordTime = endRecordTime; }
}
