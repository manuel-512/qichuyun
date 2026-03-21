package com.ruoyi.system.domain;

/**
 * 运营漏斗阶段对象
 *
 * @author 阿然
 */
public class OperationFunnelItem
{
    /** 阶段编码 */
    private String stageCode;

    /** 阶段名称 */
    private String stageName;

    /** 阶段值 */
    private Long stageValue;

    public String getStageCode()
    {
        return stageCode;
    }

    public void setStageCode(String stageCode)
    {
        this.stageCode = stageCode;
    }

    public String getStageName()
    {
        return stageName;
    }

    public void setStageName(String stageName)
    {
        this.stageName = stageName;
    }

    public Long getStageValue()
    {
        return stageValue;
    }

    public void setStageValue(Long stageValue)
    {
        this.stageValue = stageValue;
    }
}
