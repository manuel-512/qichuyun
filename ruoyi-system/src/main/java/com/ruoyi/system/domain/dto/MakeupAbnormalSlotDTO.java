package com.ruoyi.system.domain.dto;

import java.io.Serializable;

/**
 * 可发起补卡的考勤异常槽位（按日+上班/下班区分，同一天可两条）
 */
public class MakeupAbnormalSlotDTO implements Serializable
{
    private static final long serialVersionUID = 1L;

    /** 用于展示的考勤记录 id（校验用） */
    private Long recordId;

    /** 补卡日期 yyyy-MM-dd */
    private String makeupDate;

    /** 打卡类型 1 上班 / 2 下班 */
    private Long clockType;

    public Long getRecordId()
    {
        return recordId;
    }

    public void setRecordId(Long recordId)
    {
        this.recordId = recordId;
    }

    public String getMakeupDate()
    {
        return makeupDate;
    }

    public void setMakeupDate(String makeupDate)
    {
        this.makeupDate = makeupDate;
    }

    public Long getClockType()
    {
        return clockType;
    }

    public void setClockType(Long clockType)
    {
        this.clockType = clockType;
    }
}
