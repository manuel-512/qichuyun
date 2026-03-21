package com.ruoyi.system.domain;

import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 线索转客户审计日志对象 operation_lead_transfer_audit
 *
 * @author 阿然
 */
public class OperationLeadTransferAuditLog extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long id;

    private Long profileId;

    private Long customerId;

    private String actionType;

    private Long operatorId;

    private String operatorName;

    private String sourceChannel;

    private String sourceRemark;

    private String beforeData;

    private String afterData;

    private String fieldChanges;

    public Long getId()
    {
        return id;
    }

    public void setId(Long id)
    {
        this.id = id;
    }

    public Long getProfileId()
    {
        return profileId;
    }

    public void setProfileId(Long profileId)
    {
        this.profileId = profileId;
    }

    public Long getCustomerId()
    {
        return customerId;
    }

    public void setCustomerId(Long customerId)
    {
        this.customerId = customerId;
    }

    public String getActionType()
    {
        return actionType;
    }

    public void setActionType(String actionType)
    {
        this.actionType = actionType;
    }

    public Long getOperatorId()
    {
        return operatorId;
    }

    public void setOperatorId(Long operatorId)
    {
        this.operatorId = operatorId;
    }

    public String getOperatorName()
    {
        return operatorName;
    }

    public void setOperatorName(String operatorName)
    {
        this.operatorName = operatorName;
    }

    public String getSourceChannel()
    {
        return sourceChannel;
    }

    public void setSourceChannel(String sourceChannel)
    {
        this.sourceChannel = sourceChannel;
    }

    public String getSourceRemark()
    {
        return sourceRemark;
    }

    public void setSourceRemark(String sourceRemark)
    {
        this.sourceRemark = sourceRemark;
    }

    public String getBeforeData()
    {
        return beforeData;
    }

    public void setBeforeData(String beforeData)
    {
        this.beforeData = beforeData;
    }

    public String getAfterData()
    {
        return afterData;
    }

    public void setAfterData(String afterData)
    {
        this.afterData = afterData;
    }

    public String getFieldChanges()
    {
        return fieldChanges;
    }

    public void setFieldChanges(String fieldChanges)
    {
        this.fieldChanges = fieldChanges;
    }
}
