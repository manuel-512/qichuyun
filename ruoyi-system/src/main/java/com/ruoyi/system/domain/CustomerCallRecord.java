package com.ruoyi.system.domain;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 客户通话记录对象 customer_call_record
 *
 * @author ruoyi
 * @date 2026-03-06
 */
public class CustomerCallRecord extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 通话记录ID */
    private Long id;

    /** 客户ID */
    private Long customerId;

    /** 通话类型：1呼出 2呼入 */
    private Integer callType;

    /** 通话时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date callTime;

    /** 通话时长（秒） */
    private Integer callDuration;

    /** 通话内容（文字记录） */
    private String callContent;

    /** 录音文件URL */
    private String audioUrl;

    /** 语音转文字结果 */
    private String transcript;

    /** AI分析结果JSON */
    private String aiAnalysis;

    /** 是否使用LLM分析：0否 1是 */
    private Integer fromLlm;

    /** 销售人员ID */
    private Long salespersonId;

    /** 销售人员姓名 */
    private String salespersonName;

    // Getters and Setters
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

    public Integer getCallType() {
        return callType;
    }

    public void setCallType(Integer callType) {
        this.callType = callType;
    }

    public Date getCallTime() {
        return callTime;
    }

    public void setCallTime(Date callTime) {
        this.callTime = callTime;
    }

    public Integer getCallDuration() {
        return callDuration;
    }

    public void setCallDuration(Integer callDuration) {
        this.callDuration = callDuration;
    }

    public String getCallContent() {
        return callContent;
    }

    public void setCallContent(String callContent) {
        this.callContent = callContent;
    }

    public String getAudioUrl() {
        return audioUrl;
    }

    public void setAudioUrl(String audioUrl) {
        this.audioUrl = audioUrl;
    }

    public String getTranscript() {
        return transcript;
    }

    public void setTranscript(String transcript) {
        this.transcript = transcript;
    }

    public String getAiAnalysis() {
        return aiAnalysis;
    }

    public void setAiAnalysis(String aiAnalysis) {
        this.aiAnalysis = aiAnalysis;
    }

    public Integer getFromLlm() {
        return fromLlm;
    }

    public void setFromLlm(Integer fromLlm) {
        this.fromLlm = fromLlm;
    }

    public Long getSalespersonId() {
        return salespersonId;
    }

    public void setSalespersonId(Long salespersonId) {
        this.salespersonId = salespersonId;
    }

    public String getSalespersonName() {
        return salespersonName;
    }

    public void setSalespersonName(String salespersonName) {
        this.salespersonName = salespersonName;
    }
}
