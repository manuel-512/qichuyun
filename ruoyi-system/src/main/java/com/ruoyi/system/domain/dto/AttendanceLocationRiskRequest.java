package com.ruoyi.system.domain.dto;

import java.math.BigDecimal;
import java.util.List;

public class AttendanceLocationRiskRequest
{
    private Boolean clientMocked;
    private Boolean developerMode;
    private Boolean mockLocationEnabled;
    private String provider;
    private BigDecimal gpsAccuracy;
    private BigDecimal gpsSpeed;
    private BigDecimal gpsAltitude;
    private Integer sampleCount;
    private Boolean locationStable;
    private BigDecimal maxJumpDistance;
    private BigDecimal maxSpeedMps;
    private Integer historicalSampleCount;
    private BigDecimal maxHistoricalJumpDistance;
    private BigDecimal maxHistoricalSpeedMps;
    private BigDecimal distanceToCompany;
    private String wifiSsid;
    private String wifiBssid;
    private String networkType;
    private String clientIp;
    private Long clientTimeMillis;
    private Integer timezoneOffsetMinutes;
    private String appPlatform;
    private String appVersion;
    private List<String> riskFlags;
    private List<AttendanceLocationSample> samples;

    public Boolean getClientMocked() { return clientMocked; }
    public void setClientMocked(Boolean clientMocked) { this.clientMocked = clientMocked; }

    public Boolean getDeveloperMode() { return developerMode; }
    public void setDeveloperMode(Boolean developerMode) { this.developerMode = developerMode; }

    public Boolean getMockLocationEnabled() { return mockLocationEnabled; }
    public void setMockLocationEnabled(Boolean mockLocationEnabled) { this.mockLocationEnabled = mockLocationEnabled; }

    public String getProvider() { return provider; }
    public void setProvider(String provider) { this.provider = provider; }

    public BigDecimal getGpsAccuracy() { return gpsAccuracy; }
    public void setGpsAccuracy(BigDecimal gpsAccuracy) { this.gpsAccuracy = gpsAccuracy; }

    public BigDecimal getGpsSpeed() { return gpsSpeed; }
    public void setGpsSpeed(BigDecimal gpsSpeed) { this.gpsSpeed = gpsSpeed; }

    public BigDecimal getGpsAltitude() { return gpsAltitude; }
    public void setGpsAltitude(BigDecimal gpsAltitude) { this.gpsAltitude = gpsAltitude; }

    public Integer getSampleCount() { return sampleCount; }
    public void setSampleCount(Integer sampleCount) { this.sampleCount = sampleCount; }

    public Boolean getLocationStable() { return locationStable; }
    public void setLocationStable(Boolean locationStable) { this.locationStable = locationStable; }

    public BigDecimal getMaxJumpDistance() { return maxJumpDistance; }
    public void setMaxJumpDistance(BigDecimal maxJumpDistance) { this.maxJumpDistance = maxJumpDistance; }

    public BigDecimal getMaxSpeedMps() { return maxSpeedMps; }
    public void setMaxSpeedMps(BigDecimal maxSpeedMps) { this.maxSpeedMps = maxSpeedMps; }

    public Integer getHistoricalSampleCount() { return historicalSampleCount; }
    public void setHistoricalSampleCount(Integer historicalSampleCount) { this.historicalSampleCount = historicalSampleCount; }

    public BigDecimal getMaxHistoricalJumpDistance() { return maxHistoricalJumpDistance; }
    public void setMaxHistoricalJumpDistance(BigDecimal maxHistoricalJumpDistance) { this.maxHistoricalJumpDistance = maxHistoricalJumpDistance; }

    public BigDecimal getMaxHistoricalSpeedMps() { return maxHistoricalSpeedMps; }
    public void setMaxHistoricalSpeedMps(BigDecimal maxHistoricalSpeedMps) { this.maxHistoricalSpeedMps = maxHistoricalSpeedMps; }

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

    public Long getClientTimeMillis() { return clientTimeMillis; }
    public void setClientTimeMillis(Long clientTimeMillis) { this.clientTimeMillis = clientTimeMillis; }

    public Integer getTimezoneOffsetMinutes() { return timezoneOffsetMinutes; }
    public void setTimezoneOffsetMinutes(Integer timezoneOffsetMinutes) { this.timezoneOffsetMinutes = timezoneOffsetMinutes; }

    public String getAppPlatform() { return appPlatform; }
    public void setAppPlatform(String appPlatform) { this.appPlatform = appPlatform; }

    public String getAppVersion() { return appVersion; }
    public void setAppVersion(String appVersion) { this.appVersion = appVersion; }

    public List<String> getRiskFlags() { return riskFlags; }
    public void setRiskFlags(List<String> riskFlags) { this.riskFlags = riskFlags; }

    public List<AttendanceLocationSample> getSamples() { return samples; }
    public void setSamples(List<AttendanceLocationSample> samples) { this.samples = samples; }
}
