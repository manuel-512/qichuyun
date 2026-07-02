package com.ruoyi.common.core.domain.model;

/**
 * 短信登录对象
 */
public class SmsLoginBody
{
    /**
     * 手机号码
     */
    private String phonenumber;

    /**
     * 短信验证码
     */
    private String smsCode;

    /**
     * 是否记住我
     */
    private Boolean rememberMe;

    /**
     * 是否来自APP端
     */
    private Boolean appClient;

    /**
     * APP本地可信设备ID
     */
    private String trustedDeviceId;

    /**
     * APP pre-login trusted device evidence.
     */
    private TrustedDeviceCandidateBody trustedDeviceCandidate;

    public String getPhonenumber()
    {
        return phonenumber;
    }

    public void setPhonenumber(String phonenumber)
    {
        this.phonenumber = phonenumber;
    }

    public String getSmsCode()
    {
        return smsCode;
    }

    public void setSmsCode(String smsCode)
    {
        this.smsCode = smsCode;
    }

    public Boolean getRememberMe()
    {
        return rememberMe;
    }

    public void setRememberMe(Boolean rememberMe)
    {
        this.rememberMe = rememberMe;
    }

    public Boolean getAppClient()
    {
        return appClient;
    }

    public void setAppClient(Boolean appClient)
    {
        this.appClient = appClient;
    }

    public String getTrustedDeviceId()
    {
        return trustedDeviceId;
    }

    public void setTrustedDeviceId(String trustedDeviceId)
    {
        this.trustedDeviceId = trustedDeviceId;
    }

    public TrustedDeviceCandidateBody getTrustedDeviceCandidate()
    {
        return trustedDeviceCandidate;
    }

    public void setTrustedDeviceCandidate(TrustedDeviceCandidateBody trustedDeviceCandidate)
    {
        this.trustedDeviceCandidate = trustedDeviceCandidate;
    }
}
