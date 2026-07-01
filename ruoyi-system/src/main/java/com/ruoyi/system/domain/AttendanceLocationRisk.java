package com.ruoyi.system.domain;

import java.math.BigDecimal;
import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.core.domain.BaseEntity;

public class AttendanceLocationRisk extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    public static final String PROCESS_PENDING = "pending";
    public static final String PROCESS_IGNORED = "ignored";
    public static final String PROCESS_CONFIRMED = "confirmed";

    private Long id;
    private Long recordId;
    private Long employeeId;
    private String employeeName;
    private Long deptId;
    private String deptName;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date clockTime;

    private BigDecimal gpsLat;
    private BigDecimal gpsLng;
    private String address;
    private BigDecimal gpsAccuracy;
    private BigDecimal gpsSpeed;
    private BigDecimal gpsAltitude;
    private String provider;
    private Integer clientMocked;
    private Integer developerMode;
    private Integer mockLocationEnabled;
    private Integer sampleCount;
    private Integer locationStable;
    private BigDecimal maxJumpDistance;
    private BigDecimal maxSpeedMps;
    private BigDecimal distanceToCompany;
    private String wifiSsid;
    private String wifiBssid;
    private String networkType;
    private String clientIp;
    private Integer officeIpMatched;
    private Long clientTimeMillis;
    private Integer timezoneOffsetMinutes;
    private Integer clockSkewSeconds;
    private Integer riskScore;
    private String riskLevel;
    private String riskFlags;
    private String riskReason;
    private String decision;
    private String processStatus;
    private Long processBy;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date processTime;

    private String processRemark;
    private String trustedDeviceId;
    private String appPlatform;
    private String appVersion;
    private String clientPayload;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private String beginClockTime;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private String endClockTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getRecordId() { return recordId; }
    public void setRecordId(Long recordId) { this.recordId = recordId; }

    public Long getEmployeeId() { return employeeId; }
    public void setEmployeeId(Long employeeId) { this.employeeId = employeeId; }

    public String getEmployeeName() { return employeeName; }
    public void setEmployeeName(String employeeName) { this.employeeName = employeeName; }

    public Long getDeptId() { return deptId; }
    public void setDeptId(Long deptId) { this.deptId = deptId; }

    public String getDeptName() { return deptName; }
    public void setDeptName(String deptName) { this.deptName = deptName; }

    public Date getClockTime() { return clockTime; }
    public void setClockTime(Date clockTime) { this.clockTime = clockTime; }

    public BigDecimal getGpsLat() { return gpsLat; }
    public void setGpsLat(BigDecimal gpsLat) { this.gpsLat = gpsLat; }

    public BigDecimal getGpsLng() { return gpsLng; }
    public void setGpsLng(BigDecimal gpsLng) { this.gpsLng = gpsLng; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public BigDecimal getGpsAccuracy() { return gpsAccuracy; }
    public void setGpsAccuracy(BigDecimal gpsAccuracy) { this.gpsAccuracy = gpsAccuracy; }

    public BigDecimal getGpsSpeed() { return gpsSpeed; }
    public void setGpsSpeed(BigDecimal gpsSpeed) { this.gpsSpeed = gpsSpeed; }

    public BigDecimal getGpsAltitude() { return gpsAltitude; }
    public void setGpsAltitude(BigDecimal gpsAltitude) { this.gpsAltitude = gpsAltitude; }

    public String getProvider() { return provider; }
    public void setProvider(String provider) { this.provider = provider; }

    public Integer getClientMocked() { return clientMocked; }
    public void setClientMocked(Integer clientMocked) { this.clientMocked = clientMocked; }

    public Integer getDeveloperMode() { return developerMode; }
    public void setDeveloperMode(Integer developerMode) { this.developerMode = developerMode; }

    public Integer getMockLocationEnabled() { return mockLocationEnabled; }
    public void setMockLocationEnabled(Integer mockLocationEnabled) { this.mockLocationEnabled = mockLocationEnabled; }

    public Integer getSampleCount() { return sampleCount; }
    public void setSampleCount(Integer sampleCount) { this.sampleCount = sampleCount; }

    public Integer getLocationStable() { return locationStable; }
    public void setLocationStable(Integer locationStable) { this.locationStable = locationStable; }

    public BigDecimal getMaxJumpDistance() { return maxJumpDistance; }
    public void setMaxJumpDistance(BigDecimal maxJumpDistance) { this.maxJumpDistance = maxJumpDistance; }

    public BigDecimal getMaxSpeedMps() { return maxSpeedMps; }
    public void setMaxSpeedMps(BigDecimal maxSpeedMps) { this.maxSpeedMps = maxSpeedMps; }

    public BigDecimal getDistanceToCompany() { return distanceToCompany; }
    public void setDistanceToCompany(BigDecimal distanceToCompany) { this.distanceToCompany = distanceToCompany; }

    public String getWifiSsid() { return wifiSsid; }
    public void setWifiSsid(String wifiSsid) { this.wifiSsid = wifiSsid; }

    public String getWifiBssid() { return wifiBssid; }
    public void setWifiBssid(String wifiBssid) { this.wifiBssid = wifiBssid; }

    public String getNetworkType() { return networkType; }
    public void setNetworkType(String networkType) { this.networkType = networkType; }

    public String getClientIp() { return clientIp; }
    public void setClientIp(String clientIp) { this.clientIp = clientIp; }

    public Integer getOfficeIpMatched() { return officeIpMatched; }
    public void setOfficeIpMatched(Integer officeIpMatched) { this.officeIpMatched = officeIpMatched; }

    public Long getClientTimeMillis() { return clientTimeMillis; }
    public void setClientTimeMillis(Long clientTimeMillis) { this.clientTimeMillis = clientTimeMillis; }

    public Integer getTimezoneOffsetMinutes() { return timezoneOffsetMinutes; }
    public void setTimezoneOffsetMinutes(Integer timezoneOffsetMinutes) { this.timezoneOffsetMinutes = timezoneOffsetMinutes; }

    public Integer getClockSkewSeconds() { return clockSkewSeconds; }
    public void setClockSkewSeconds(Integer clockSkewSeconds) { this.clockSkewSeconds = clockSkewSeconds; }

    public Integer getRiskScore() { return riskScore; }
    public void setRiskScore(Integer riskScore) { this.riskScore = riskScore; }

    public String getRiskLevel() { return riskLevel; }
    public void setRiskLevel(String riskLevel) { this.riskLevel = riskLevel; }

    public String getRiskFlags() { return riskFlags; }
    public void setRiskFlags(String riskFlags) { this.riskFlags = riskFlags; }

    public String getRiskReason() { return riskReason; }
    public void setRiskReason(String riskReason) { this.riskReason = riskReason; }

    public String getDecision() { return decision; }
    public void setDecision(String decision) { this.decision = decision; }

    public String getProcessStatus() { return processStatus; }
    public void setProcessStatus(String processStatus) { this.processStatus = processStatus; }

    public Long getProcessBy() { return processBy; }
    public void setProcessBy(Long processBy) { this.processBy = processBy; }

    public Date getProcessTime() { return processTime; }
    public void setProcessTime(Date processTime) { this.processTime = processTime; }

    public String getProcessRemark() { return processRemark; }
    public void setProcessRemark(String processRemark) { this.processRemark = processRemark; }

    public String getTrustedDeviceId() { return trustedDeviceId; }
    public void setTrustedDeviceId(String trustedDeviceId) { this.trustedDeviceId = trustedDeviceId; }

    public String getAppPlatform() { return appPlatform; }
    public void setAppPlatform(String appPlatform) { this.appPlatform = appPlatform; }

    public String getAppVersion() { return appVersion; }
    public void setAppVersion(String appVersion) { this.appVersion = appVersion; }

    public String getClientPayload() { return clientPayload; }
    public void setClientPayload(String clientPayload) { this.clientPayload = clientPayload; }

    public String getBeginClockTime() { return beginClockTime; }
    public void setBeginClockTime(String beginClockTime) { this.beginClockTime = beginClockTime; }

    public String getEndClockTime() { return endClockTime; }
    public void setEndClockTime(String endClockTime) { this.endClockTime = endClockTime; }
}
