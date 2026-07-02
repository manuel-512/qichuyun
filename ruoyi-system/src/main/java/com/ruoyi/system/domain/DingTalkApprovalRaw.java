package com.ruoyi.system.domain;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.core.domain.BaseEntity;

public class DingTalkApprovalRaw extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long id;
    private String corpId;
    private String processInstanceId;
    private String processCode;
    private String title;
    private String dingUserId;
    private Long userId;
    private String status;
    private String result;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date startTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date finishTime;

    private Long syncLogId;
    private String localBizType;
    private Long localBizId;
    private String interpretStatus;
    private String interpretError;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date interpretedTime;

    private String rawPayload;
    private String beginStartTime;
    private String endStartTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCorpId() { return corpId; }
    public void setCorpId(String corpId) { this.corpId = corpId; }

    public String getProcessInstanceId() { return processInstanceId; }
    public void setProcessInstanceId(String processInstanceId) { this.processInstanceId = processInstanceId; }

    public String getProcessCode() { return processCode; }
    public void setProcessCode(String processCode) { this.processCode = processCode; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDingUserId() { return dingUserId; }
    public void setDingUserId(String dingUserId) { this.dingUserId = dingUserId; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getResult() { return result; }
    public void setResult(String result) { this.result = result; }

    public Date getStartTime() { return startTime; }
    public void setStartTime(Date startTime) { this.startTime = startTime; }

    public Date getFinishTime() { return finishTime; }
    public void setFinishTime(Date finishTime) { this.finishTime = finishTime; }

    public Long getSyncLogId() { return syncLogId; }
    public void setSyncLogId(Long syncLogId) { this.syncLogId = syncLogId; }

    public String getLocalBizType() { return localBizType; }
    public void setLocalBizType(String localBizType) { this.localBizType = localBizType; }

    public Long getLocalBizId() { return localBizId; }
    public void setLocalBizId(Long localBizId) { this.localBizId = localBizId; }

    public String getInterpretStatus() { return interpretStatus; }
    public void setInterpretStatus(String interpretStatus) { this.interpretStatus = interpretStatus; }

    public String getInterpretError() { return interpretError; }
    public void setInterpretError(String interpretError) { this.interpretError = interpretError; }

    public Date getInterpretedTime() { return interpretedTime; }
    public void setInterpretedTime(Date interpretedTime) { this.interpretedTime = interpretedTime; }

    public String getRawPayload() { return rawPayload; }
    public void setRawPayload(String rawPayload) { this.rawPayload = rawPayload; }

    public String getBeginStartTime() { return beginStartTime; }
    public void setBeginStartTime(String beginStartTime) { this.beginStartTime = beginStartTime; }

    public String getEndStartTime() { return endStartTime; }
    public void setEndStartTime(String endStartTime) { this.endStartTime = endStartTime; }
}
