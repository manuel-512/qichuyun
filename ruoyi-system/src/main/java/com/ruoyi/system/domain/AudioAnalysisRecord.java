package com.ruoyi.system.domain;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.core.domain.BaseEntity;
import java.util.Date;

/**
 * 录音AI分析对象 audio_analysis_record
 */
public class AudioAnalysisRecord extends BaseEntity {
    private static final long serialVersionUID = 1L;

    private Long id;
    private Long customerId;
    private Long userId;
    private String userName;
    private String fileUrl;
    private String transcriptText;
    private String summary;
    private String aiAnalysis;
    private Integer duration;

    /** 处理状态: pending/converting/recognizing/analyzing/completed/failed */
    private String status;

    /** 处理进度: 0-100 */
    private Integer progress;

    /** 错误信息 */
    private String errorMessage;

    /** 是否已同步到跟进记录 */
    private Boolean syncedToFollow;

    /** 同步生成的跟进记录ID */
    private Long syncedFollowId;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getCustomerId() {
        return customerId;
    }

    public void setCustomerId(Long customerId) {
        this.customerId = customerId;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public String getFileUrl() {
        return fileUrl;
    }

    public void setFileUrl(String fileUrl) {
        this.fileUrl = fileUrl;
    }

    public String getTranscriptText() {
        return transcriptText;
    }

    public void setTranscriptText(String transcriptText) {
        this.transcriptText = transcriptText;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public String getAiAnalysis() {
        return aiAnalysis;
    }

    public void setAiAnalysis(String aiAnalysis) {
        this.aiAnalysis = aiAnalysis;
    }

    public Integer getDuration() {
        return duration;
    }

    public void setDuration(Integer duration) {
        this.duration = duration;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Integer getProgress() {
        return progress;
    }

    public void setProgress(Integer progress) {
        this.progress = progress;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public Boolean getSyncedToFollow() {
        return syncedToFollow;
    }

    public void setSyncedToFollow(Boolean syncedToFollow) {
        this.syncedToFollow = syncedToFollow;
    }

    public Long getSyncedFollowId() {
        return syncedFollowId;
    }

    public void setSyncedFollowId(Long syncedFollowId) {
        this.syncedFollowId = syncedFollowId;
    }
}
