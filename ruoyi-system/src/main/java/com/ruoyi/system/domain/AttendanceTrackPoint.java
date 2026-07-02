package com.ruoyi.system.domain;

import java.math.BigDecimal;
import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.core.domain.BaseEntity;

public class AttendanceTrackPoint extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long id;
    private Long sessionId;
    private Long employeeId;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date recordTime;

    private BigDecimal gpsLat;
    private BigDecimal gpsLng;
    private String address;
    private BigDecimal accuracy;
    private BigDecimal speed;
    private Long clientTimeMillis;
    private String provider;
    private String networkType;
    private String appPlatform;
    private String appVersion;
    private String clientIp;
    private String abnormalFlags;
    private String payload;
    private String beginRecordTime;
    private String endRecordTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getSessionId() { return sessionId; }
    public void setSessionId(Long sessionId) { this.sessionId = sessionId; }

    public Long getEmployeeId() { return employeeId; }
    public void setEmployeeId(Long employeeId) { this.employeeId = employeeId; }

    public Date getRecordTime() { return recordTime; }
    public void setRecordTime(Date recordTime) { this.recordTime = recordTime; }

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

    public Long getClientTimeMillis() { return clientTimeMillis; }
    public void setClientTimeMillis(Long clientTimeMillis) { this.clientTimeMillis = clientTimeMillis; }

    public String getProvider() { return provider; }
    public void setProvider(String provider) { this.provider = provider; }

    public String getNetworkType() { return networkType; }
    public void setNetworkType(String networkType) { this.networkType = networkType; }

    public String getAppPlatform() { return appPlatform; }
    public void setAppPlatform(String appPlatform) { this.appPlatform = appPlatform; }

    public String getAppVersion() { return appVersion; }
    public void setAppVersion(String appVersion) { this.appVersion = appVersion; }

    public String getClientIp() { return clientIp; }
    public void setClientIp(String clientIp) { this.clientIp = clientIp; }

    public String getAbnormalFlags() { return abnormalFlags; }
    public void setAbnormalFlags(String abnormalFlags) { this.abnormalFlags = abnormalFlags; }

    public String getPayload() { return payload; }
    public void setPayload(String payload) { this.payload = payload; }

    public String getBeginRecordTime() { return beginRecordTime; }
    public void setBeginRecordTime(String beginRecordTime) { this.beginRecordTime = beginRecordTime; }

    public String getEndRecordTime() { return endRecordTime; }
    public void setEndRecordTime(String endRecordTime) { this.endRecordTime = endRecordTime; }
}
