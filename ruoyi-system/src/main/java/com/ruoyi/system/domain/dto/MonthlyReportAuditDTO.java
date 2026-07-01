package com.ruoyi.system.domain.dto;

/**
 * 月报修改记录展示
 */
public class MonthlyReportAuditDTO
{
    private String operatorName;
    private String operateTime;
    private String summary;

    public String getOperatorName()
    {
        return operatorName;
    }

    public void setOperatorName(String operatorName)
    {
        this.operatorName = operatorName;
    }

    public String getOperateTime()
    {
        return operateTime;
    }

    public void setOperateTime(String operateTime)
    {
        this.operateTime = operateTime;
    }

    public String getSummary()
    {
        return summary;
    }

    public void setSummary(String summary)
    {
        this.summary = summary;
    }
}
