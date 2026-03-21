package com.ruoyi.system.domain;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;

/**
 * 线索电话跟进闭环请求
 *
 * @author 阿然
 */
public class OperationLeadPhoneFollowRequest
{
    private Long id;

    private String phoneFollowResult;

    private String phoneFailReason;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date nextFollowTime;

    public Long getId()
    {
        return id;
    }

    public void setId(Long id)
    {
        this.id = id;
    }

    public String getPhoneFollowResult()
    {
        return phoneFollowResult;
    }

    public void setPhoneFollowResult(String phoneFollowResult)
    {
        this.phoneFollowResult = phoneFollowResult;
    }

    public String getPhoneFailReason()
    {
        return phoneFailReason;
    }

    public void setPhoneFailReason(String phoneFailReason)
    {
        this.phoneFailReason = phoneFailReason;
    }

    public Date getNextFollowTime()
    {
        return nextFollowTime;
    }

    public void setNextFollowTime(Date nextFollowTime)
    {
        this.nextFollowTime = nextFollowTime;
    }
}
