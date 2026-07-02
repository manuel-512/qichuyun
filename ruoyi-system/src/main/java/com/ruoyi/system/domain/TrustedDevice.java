package com.ruoyi.system.domain;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * Trusted clock-in device bound to a user account.
 */
public class TrustedDevice extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    public static final String STATUS_PENDING = "pending";
    public static final String STATUS_ACTIVE = "active";
    public static final String STATUS_REVIEW = "review";
    public static final String STATUS_BLOCKED = "blocked";
    public static final String STATUS_REPLACED = "replaced";
    public static final String STATUS_UNBOUND = "unbound";

    private Long id;
    private Long userId;
    private String deviceId;
    private String publicKey;
    private String publicKeyHash;
    private String keyAlgorithm;
    private String platform;
    private String deviceModel;
    private String appVersion;
    private String installId;
    private String deviceFingerprintHash;
    private String recoverFromDeviceId;
    private String recoveryType;
    private String status;
    private Integer isPrimary;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date bindTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date activatedTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date lastSeenTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date lastClockTime;

    private String bindIp;
    private String lastIp;
    private Integer riskScore;
    private String riskReason;
    private Integer userRecentDeviceCount;
    private Integer fingerprintUserCount;
    private String userName;
    private String nickName;
    private String deptName;
    private String phonenumber;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getDeviceId() { return deviceId; }
    public void setDeviceId(String deviceId) { this.deviceId = deviceId; }

    public String getPublicKey() { return publicKey; }
    public void setPublicKey(String publicKey) { this.publicKey = publicKey; }

    public String getPublicKeyHash() { return publicKeyHash; }
    public void setPublicKeyHash(String publicKeyHash) { this.publicKeyHash = publicKeyHash; }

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

    public String getDeviceFingerprintHash() { return deviceFingerprintHash; }
    public void setDeviceFingerprintHash(String deviceFingerprintHash) { this.deviceFingerprintHash = deviceFingerprintHash; }

    public String getRecoverFromDeviceId() { return recoverFromDeviceId; }
    public void setRecoverFromDeviceId(String recoverFromDeviceId) { this.recoverFromDeviceId = recoverFromDeviceId; }

    public String getRecoveryType() { return recoveryType; }
    public void setRecoveryType(String recoveryType) { this.recoveryType = recoveryType; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Integer getIsPrimary() { return isPrimary; }
    public void setIsPrimary(Integer isPrimary) { this.isPrimary = isPrimary; }

    public Date getBindTime() { return bindTime; }
    public void setBindTime(Date bindTime) { this.bindTime = bindTime; }

    public Date getActivatedTime() { return activatedTime; }
    public void setActivatedTime(Date activatedTime) { this.activatedTime = activatedTime; }

    public Date getLastSeenTime() { return lastSeenTime; }
    public void setLastSeenTime(Date lastSeenTime) { this.lastSeenTime = lastSeenTime; }

    public Date getLastClockTime() { return lastClockTime; }
    public void setLastClockTime(Date lastClockTime) { this.lastClockTime = lastClockTime; }

    public String getBindIp() { return bindIp; }
    public void setBindIp(String bindIp) { this.bindIp = bindIp; }

    public String getLastIp() { return lastIp; }
    public void setLastIp(String lastIp) { this.lastIp = lastIp; }

    public Integer getRiskScore() { return riskScore; }
    public void setRiskScore(Integer riskScore) { this.riskScore = riskScore; }

    public String getRiskReason() { return riskReason; }
    public void setRiskReason(String riskReason) { this.riskReason = riskReason; }

    public Integer getUserRecentDeviceCount() { return userRecentDeviceCount; }
    public void setUserRecentDeviceCount(Integer userRecentDeviceCount) { this.userRecentDeviceCount = userRecentDeviceCount; }

    public Integer getFingerprintUserCount() { return fingerprintUserCount; }
    public void setFingerprintUserCount(Integer fingerprintUserCount) { this.fingerprintUserCount = fingerprintUserCount; }

    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }

    public String getNickName() { return nickName; }
    public void setNickName(String nickName) { this.nickName = nickName; }

    public String getDeptName() { return deptName; }
    public void setDeptName(String deptName) { this.deptName = deptName; }

    public String getPhonenumber() { return phonenumber; }
    public void setPhonenumber(String phonenumber) { this.phonenumber = phonenumber; }
}
