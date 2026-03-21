package com.ruoyi.system.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

/**
 * 微信登录配置类
 * 
 * @author ruoyi
 */
@Configuration
public class WechatProperties
{
    /** 微信小程序/公众号AppID */
    @Value("${wechat.appid:}")
    private String appid;

    /** 微信小程序/公众号AppSecret */
    @Value("${wechat.appsecret:}")
    private String appsecret;

    /** 微信登录二维码有效期(秒) */
    @Value("${wechat.qrcode.expire:300}")
    private Integer qrcodeExpire;

    /** 微信登录启用状态 */
    @Value("${wechat.login.enabled:true}")
    private Boolean loginEnabled;

    /** 微信授权回调地址 */
    @Value("${wechat.redirect.uri:}")
    private String redirectUri;

    public String getAppid()
    {
        return appid;
    }

    public void setAppid(String appid)
    {
        this.appid = appid;
    }

    public String getAppsecret()
    {
        return appsecret;
    }

    public void setAppsecret(String appsecret)
    {
        this.appsecret = appsecret;
    }

    public Integer getQrcodeExpire()
    {
        return qrcodeExpire;
    }

    public void setQrcodeExpire(Integer qrcodeExpire)
    {
        this.qrcodeExpire = qrcodeExpire;
    }

    public Boolean getLoginEnabled()
    {
        return loginEnabled;
    }

    public void setLoginEnabled(Boolean loginEnabled)
    {
        this.loginEnabled = loginEnabled;
    }

    public String getRedirectUri()
    {
        return redirectUri;
    }

    public void setRedirectUri(String redirectUri)
    {
        this.redirectUri = redirectUri;
    }
}
