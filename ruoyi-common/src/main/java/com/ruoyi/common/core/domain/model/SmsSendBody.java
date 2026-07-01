package com.ruoyi.common.core.domain.model;

/**
 * 短信验证码发送对象
 */
public class SmsSendBody
{
    /**
     * 手机号码
     */
    private String phonenumber;

    public String getPhonenumber()
    {
        return phonenumber;
    }

    public void setPhonenumber(String phonenumber)
    {
        this.phonenumber = phonenumber;
    }
}
