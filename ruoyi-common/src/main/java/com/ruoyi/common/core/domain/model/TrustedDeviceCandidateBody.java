package com.ruoyi.common.core.domain.model;

/**
 * Device evidence collected before an app login succeeds.
 */
public class TrustedDeviceCandidateBody
{
    private String publicKey;
    private String keyAlgorithm;
    private String platform;
    private String deviceModel;
    private String appVersion;
    private String installId;
    private String recoveryFingerprint;
    private String deviceFingerprint;
    private String legacyDeviceFingerprint;

    public String getPublicKey() { return publicKey; }
    public void setPublicKey(String publicKey) { this.publicKey = publicKey; }

    public String getKeyAlgorithm() { return keyAlgorithm; }
    public void setKeyAlgorithm(String keyAlgorithm) { this.keyAlgorithm = keyAlgorithm; }

    public String getPlatform() { return platform; }
    public void setPlatform(String platform) { this.platform = platform; }

    public String getDeviceModel() { return deviceModel; }
    public void setDeviceModel(String deviceModel) { this.deviceModel = deviceModel; }

    public String getAppVersion() { return appVersion; }
    public void setAppVersion(String appVersion) { this.appVersion = appVersion; }

    public String getInstallId() { return installId; }
    public void setInstallId(String installId) { this.installId = installId; }

    public String getRecoveryFingerprint() { return recoveryFingerprint; }
    public void setRecoveryFingerprint(String recoveryFingerprint) { this.recoveryFingerprint = recoveryFingerprint; }

    public String getDeviceFingerprint() { return deviceFingerprint; }
    public void setDeviceFingerprint(String deviceFingerprint) { this.deviceFingerprint = deviceFingerprint; }

    public String getLegacyDeviceFingerprint() { return legacyDeviceFingerprint; }
    public void setLegacyDeviceFingerprint(String legacyDeviceFingerprint) { this.legacyDeviceFingerprint = legacyDeviceFingerprint; }
}
