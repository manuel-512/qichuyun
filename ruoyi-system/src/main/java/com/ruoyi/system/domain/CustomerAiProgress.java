package com.ruoyi.system.domain;

import java.io.Serializable;

/**
 * 客户 AI 分析实时进度快照
 */
public class CustomerAiProgress implements Serializable
{
    private static final long serialVersionUID = 1L;

    private Long customerId;

    private String status;

    private String stage;

    private Integer progress;

    private String message;

    private Boolean fromLlm;

    private Long updatedAt;

    public CustomerAiProgress()
    {
    }

    public CustomerAiProgress(CustomerAiProgress source)
    {
        if (source == null)
        {
            return;
        }
        this.customerId = source.customerId;
        this.status = source.status;
        this.stage = source.stage;
        this.progress = source.progress;
        this.message = source.message;
        this.fromLlm = source.fromLlm;
        this.updatedAt = source.updatedAt;
    }

    public Long getCustomerId()
    {
        return customerId;
    }

    public void setCustomerId(Long customerId)
    {
        this.customerId = customerId;
    }

    public String getStatus()
    {
        return status;
    }

    public void setStatus(String status)
    {
        this.status = status;
    }

    public String getStage()
    {
        return stage;
    }

    public void setStage(String stage)
    {
        this.stage = stage;
    }

    public Integer getProgress()
    {
        return progress;
    }

    public void setProgress(Integer progress)
    {
        this.progress = progress;
    }

    public String getMessage()
    {
        return message;
    }

    public void setMessage(String message)
    {
        this.message = message;
    }

    public Boolean getFromLlm()
    {
        return fromLlm;
    }

    public void setFromLlm(Boolean fromLlm)
    {
        this.fromLlm = fromLlm;
    }

    public Long getUpdatedAt()
    {
        return updatedAt;
    }

    public void setUpdatedAt(Long updatedAt)
    {
        this.updatedAt = updatedAt;
    }
}
