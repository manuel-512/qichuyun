package com.ruoyi.system.domain.agent;

import java.util.Date;

/**
 * Agent run step event.
 */
public class AgentRunStep
{
    private Long id;
    private Long runId;
    private String runNo;
    private String agentType;
    private String scenario;
    private Integer stepNo;
    private Integer streamSeq;
    private String eventName;
    private String eventType;
    private String stepTitle;
    private String stepContent;
    private String deltaContent;
    private String toolName;
    private String stepStatus;
    private String payloadJson;
    private Long userId;
    private String userName;
    private String createBy;
    private Date createTime;
    private String remark;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getRunId() { return runId; }
    public void setRunId(Long runId) { this.runId = runId; }
    public String getRunNo() { return runNo; }
    public void setRunNo(String runNo) { this.runNo = runNo; }
    public String getAgentType() { return agentType; }
    public void setAgentType(String agentType) { this.agentType = agentType; }
    public String getScenario() { return scenario; }
    public void setScenario(String scenario) { this.scenario = scenario; }
    public Integer getStepNo() { return stepNo; }
    public void setStepNo(Integer stepNo) { this.stepNo = stepNo; }
    public Integer getStreamSeq() { return streamSeq; }
    public void setStreamSeq(Integer streamSeq) { this.streamSeq = streamSeq; }
    public String getEventName() { return eventName; }
    public void setEventName(String eventName) { this.eventName = eventName; }
    public String getEventType() { return eventType; }
    public void setEventType(String eventType) { this.eventType = eventType; }
    public String getStepTitle() { return stepTitle; }
    public void setStepTitle(String stepTitle) { this.stepTitle = stepTitle; }
    public String getStepContent() { return stepContent; }
    public void setStepContent(String stepContent) { this.stepContent = stepContent; }
    public String getDeltaContent() { return deltaContent; }
    public void setDeltaContent(String deltaContent) { this.deltaContent = deltaContent; }
    public String getToolName() { return toolName; }
    public void setToolName(String toolName) { this.toolName = toolName; }
    public String getStepStatus() { return stepStatus; }
    public void setStepStatus(String stepStatus) { this.stepStatus = stepStatus; }
    public String getPayloadJson() { return payloadJson; }
    public void setPayloadJson(String payloadJson) { this.payloadJson = payloadJson; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }
    public String getCreateBy() { return createBy; }
    public void setCreateBy(String createBy) { this.createBy = createBy; }
    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
