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
    /** 兼容旧配置：微信小程序/公众号/开放平台AppID */
    @Value("${wechat.appid:}")
    private String appid;

    /** 兼容旧配置：微信小程序/公众号/开放平台AppSecret */
    @Value("${wechat.appsecret:}")
    private String appsecret;

    /** 网站应用AppID */
    @Value("${wechat.open.web.app-id:${wechat.appid:}}")
    private String webAppId;

    /** 网站应用AppSecret */
    @Value("${wechat.open.web.app-secret:${wechat.appsecret:}}")
    private String webAppSecret;

    /** 网站应用后端回调地址 */
    @Value("${wechat.open.web.redirect-uri:${wechat.redirect.uri:}}")
    private String webRedirectUri;

    /** 网站应用前端回调地址 */
    @Value("${wechat.open.web.frontend-callback-uri:}")
    private String webFrontendCallbackUri;

    /** 移动应用AppID */
    @Value("${wechat.open.app.app-id:}")
    private String mobileAppId;

    /** 移动应用AppSecret */
    @Value("${wechat.open.app.app-secret:}")
    private String mobileAppSecret;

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

    public String getWebAppId()
    {
        return webAppId;
    }

    public void setWebAppId(String webAppId)
    {
        this.webAppId = webAppId;
    }

    public String getWebAppSecret()
    {
        return webAppSecret;
    }

    public void setWebAppSecret(String webAppSecret)
    {
        this.webAppSecret = webAppSecret;
    }

    public String getWebRedirectUri()
    {
        return webRedirectUri;
    }

    public void setWebRedirectUri(String webRedirectUri)
    {
        this.webRedirectUri = webRedirectUri;
    }

    public String getWebFrontendCallbackUri()
    {
        return webFrontendCallbackUri;
    }

    public void setWebFrontendCallbackUri(String webFrontendCallbackUri)
    {
        this.webFrontendCallbackUri = webFrontendCallbackUri;
    }

    public String getMobileAppId()
    {
        return mobileAppId;
    }

    public void setMobileAppId(String mobileAppId)
    {
        this.mobileAppId = mobileAppId;
    }

    public String getMobileAppSecret()
    {
        return mobileAppSecret;
    }

    public void setMobileAppSecret(String mobileAppSecret)
    {
        this.mobileAppSecret = mobileAppSecret;
    }
}
