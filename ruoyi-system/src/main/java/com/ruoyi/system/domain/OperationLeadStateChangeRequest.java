package com.ruoyi.system.domain;

/**
 * 线索状态流转请求
 *
 * @author 阿然
 */
public class OperationLeadStateChangeRequest
{
    private Long id;

    private String targetState;

    private String reason;

    private String evidence;

    public Long getId()
    {
        return id;
    }

    public void setId(Long id)
    {
        this.id = id;
    }

    public String getTargetState()
    {
        return targetState;
    }

    public void setTargetState(String targetState)
    {
        this.targetState = targetState;
    }

    public String getReason()
    {
        return reason;
    }

    public void setReason(String reason)
    {
        this.reason = reason;
    }

    public String getEvidence()
    {
        return evidence;
    }

    public void setEvidence(String evidence)
    {
        this.evidence = evidence;
    }
}
