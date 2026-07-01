package com.ruoyi.web.domain;

import com.ruoyi.common.core.domain.BaseEntity;
import com.fasterxml.jackson.annotation.JsonFormat;
import java.util.Date;

/**
 * 通话记录
 */
public class CallRecord extends BaseEntity {

    private Long id;
    private Long customerId;
    private Integer callType;
    private Date callTime;
    private Integer callDuration;
    private String callContent;
    private String audioUrl;
    private String dialogueJson;
    private Integer asrStatus;
    private String aiAnalysis;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getCustomerId() { return customerId; }
    public void setCustomerId(Long customerId) { this.customerId = customerId; }

    public Integer getCallType() { return callType; }
    public void setCallType(Integer callType) { this.callType = callType; }

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    public Date getCallTime() { return callTime; }
    public void setCallTime(Date callTime) { this.callTime = callTime; }

    public Integer getCallDuration() { return callDuration; }
    public void setCallDuration(Integer callDuration) { this.callDuration = callDuration; }

    public String getCallContent() { return callContent; }
    public void setCallContent(String callContent) { this.callContent = callContent; }

    public String getAudioUrl() { return audioUrl; }
    public void setAudioUrl(String audioUrl) { this.audioUrl = audioUrl; }

    public String getDialogueJson() { return dialogueJson; }
    public void setDialogueJson(String dialogueJson) { this.dialogueJson = dialogueJson; }

    public Integer getAsrStatus() { return asrStatus; }
    public void setAsrStatus(Integer asrStatus) { this.asrStatus = asrStatus; }

    public String getAiAnalysis() { return aiAnalysis; }
    public void setAiAnalysis(String aiAnalysis) { this.aiAnalysis = aiAnalysis; }
}
