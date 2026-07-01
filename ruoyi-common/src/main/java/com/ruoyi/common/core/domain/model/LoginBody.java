package com.ruoyi.common.core.domain.model;

/**
 * 用户登录对象
 * 
 * @author ruoyi
 */
public class LoginBody
{
    /**
     * 用户名
     */
    private String username;

    /**
     * 用户密码
     */
    private String password;

    /**
     * 验证码
     */
    private String code;

    /**
     * 唯一标识
     */
    private String uuid;

    /**
     * 刷新令牌
     */
    private String refreshToken;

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

    public String getUsername()
    {
        return username;
    }

    public void setUsername(String username)
    {
        this.username = username;
    }

    public String getPassword()
    {
        return password;
    }

    public void setPassword(String password)
    {
        this.password = password;
    }

    public String getCode()
    {
        return code;
    }

    public void setCode(String code)
    {
        this.code = code;
    }

    public String getUuid()
    {
        return uuid;
    }

    public void setUuid(String uuid)
    {
        this.uuid = uuid;
    }

    public String getRefreshToken()
    {
        return refreshToken;
    }

    public void setRefreshToken(String refreshToken)
    {
        this.refreshToken = refreshToken;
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
