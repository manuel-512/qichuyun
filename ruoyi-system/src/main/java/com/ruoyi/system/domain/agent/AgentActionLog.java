package com.ruoyi.system.domain.agent;

import java.util.Date;

/**
 * Agent action log.
 */
public class AgentActionLog
{
    private Long id;
    private Long runId;
    private String actionType;
    private String actionTargetType;
    private Long actionTargetId;
    private String actionTitle;
    private String actionContent;
    private Long userId;
    private String userName;
    private Integer adopted;
    private Date adoptedTime;
    private String createBy;
    private Date createTime;
    private String updateBy;
    private Date updateTime;
    private String remark;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getRunId() { return runId; }
    public void setRunId(Long runId) { this.runId = runId; }
    public String getActionType() { return actionType; }
    public void setActionType(String actionType) { this.actionType = actionType; }
    public String getActionTargetType() { return actionTargetType; }
    public void setActionTargetType(String actionTargetType) { this.actionTargetType = actionTargetType; }
    public Long getActionTargetId() { return actionTargetId; }
    public void setActionTargetId(Long actionTargetId) { this.actionTargetId = actionTargetId; }
    public String getActionTitle() { return actionTitle; }
    public void setActionTitle(String actionTitle) { this.actionTitle = actionTitle; }
    public String getActionContent() { return actionContent; }
    public void setActionContent(String actionContent) { this.actionContent = actionContent; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }
    public Integer getAdopted() { return adopted; }
    public void setAdopted(Integer adopted) { this.adopted = adopted; }
    public Date getAdoptedTime() { return adoptedTime; }
    public void setAdoptedTime(Date adoptedTime) { this.adoptedTime = adoptedTime; }
    public String getCreateBy() { return createBy; }
    public void setCreateBy(String createBy) { this.createBy = createBy; }
    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
    public String getUpdateBy() { return updateBy; }
    public void setUpdateBy(String updateBy) { this.updateBy = updateBy; }
    public Date getUpdateTime() { return updateTime; }
    public void setUpdateTime(Date updateTime) { this.updateTime = updateTime; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
