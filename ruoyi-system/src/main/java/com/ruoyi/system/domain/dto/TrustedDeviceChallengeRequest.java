package com.ruoyi.system.domain.dto;

public class TrustedDeviceChallengeRequest
{
    private String deviceId;
    private String purpose;

    public String getDeviceId() { return deviceId; }
    public void setDeviceId(String deviceId) { this.deviceId = deviceId; }

    public String getPurpose() { return purpose; }
    public void setPurpose(String purpose) { this.purpose = purpose; }
}
