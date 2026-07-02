package com.ruoyi.system.domain;

import java.math.BigDecimal;
import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.core.domain.BaseEntity;

public class DingTalkAttendanceRaw extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long id;
    private String recordKey;
    private Long userId;
    private String corpId;
    private String dingUserId;
    private String checkType;
    private String sourceType;
    private String timeResult;
    private String locationResult;
    private String approveId;
    private String procInstId;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date userCheckTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date baseCheckTime;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date workDate;

    private BigDecimal gpsLat;
    private BigDecimal gpsLng;
    private String address;
    private String deviceId;
    private Long syncLogId;
    private Long localRecordId;
    private String interpretStatus;
    private String interpretError;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date interpretedTime;

    private String rawPayload;
    private String beginWorkDate;
    private String endWorkDate;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getRecordKey() { return recordKey; }
    public void setRecordKey(String recordKey) { this.recordKey = recordKey; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getCorpId() { return corpId; }
    public void setCorpId(String corpId) { this.corpId = corpId; }

    public String getDingUserId() { return dingUserId; }
    public void setDingUserId(String dingUserId) { this.dingUserId = dingUserId; }

    public String getCheckType() { return checkType; }
    public void setCheckType(String checkType) { this.checkType = checkType; }

    public String getSourceType() { return sourceType; }
    public void setSourceType(String sourceType) { this.sourceType = sourceType; }

    public String getTimeResult() { return timeResult; }
    public void setTimeResult(String timeResult) { this.timeResult = timeResult; }

    public String getLocationResult() { return locationResult; }
    public void setLocationResult(String locationResult) { this.locationResult = locationResult; }

    public String getApproveId() { return approveId; }
    public void setApproveId(String approveId) { this.approveId = approveId; }

    public String getProcInstId() { return procInstId; }
    public void setProcInstId(String procInstId) { this.procInstId = procInstId; }

    public Date getUserCheckTime() { return userCheckTime; }
    public void setUserCheckTime(Date userCheckTime) { this.userCheckTime = userCheckTime; }

    public Date getBaseCheckTime() { return baseCheckTime; }
    public void setBaseCheckTime(Date baseCheckTime) { this.baseCheckTime = baseCheckTime; }

    public Date getWorkDate() { return workDate; }
    public void setWorkDate(Date workDate) { this.workDate = workDate; }

    public BigDecimal getGpsLat() { return gpsLat; }
    public void setGpsLat(BigDecimal gpsLat) { this.gpsLat = gpsLat; }

    public BigDecimal getGpsLng() { return gpsLng; }
    public void setGpsLng(BigDecimal gpsLng) { this.gpsLng = gpsLng; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getDeviceId() { return deviceId; }
    public void setDeviceId(String deviceId) { this.deviceId = deviceId; }

    public Long getSyncLogId() { return syncLogId; }
    public void setSyncLogId(Long syncLogId) { this.syncLogId = syncLogId; }

    public Long getLocalRecordId() { return localRecordId; }
    public void setLocalRecordId(Long localRecordId) { this.localRecordId = localRecordId; }

    public String getInterpretStatus() { return interpretStatus; }
    public void setInterpretStatus(String interpretStatus) { this.interpretStatus = interpretStatus; }

    public String getInterpretError() { return interpretError; }
    public void setInterpretError(String interpretError) { this.interpretError = interpretError; }

    public Date getInterpretedTime() { return interpretedTime; }
    public void setInterpretedTime(Date interpretedTime) { this.interpretedTime = interpretedTime; }

    public String getRawPayload() { return rawPayload; }
    public void setRawPayload(String rawPayload) { this.rawPayload = rawPayload; }

    public String getBeginWorkDate() { return beginWorkDate; }
    public void setBeginWorkDate(String beginWorkDate) { this.beginWorkDate = beginWorkDate; }

    public String getEndWorkDate() { return endWorkDate; }
    public void setEndWorkDate(String endWorkDate) { this.endWorkDate = endWorkDate; }
}
