package com.ruoyi.system.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 多平台接入配置
 *
 * @author 阿然
 */
@Component
@ConfigurationProperties(prefix = "platform")
public class PlatformConfig
{
    /** 是否启用演示模式（无真实API时使用模拟数据） */
    private boolean demoMode = true;

    private WechatMpConfig wechatMp = new WechatMpConfig();
    private WechatVideoConfig wechatVideo = new WechatVideoConfig();
    private DouyinConfig douyin = new DouyinConfig();

    public boolean isDemoMode()
    {
        return demoMode;
    }

    public void setDemoMode(boolean demoMode)
    {
        this.demoMode = demoMode;
    }

    public WechatMpConfig getWechatMp()
    {
        return wechatMp;
    }

    public void setWechatMp(WechatMpConfig wechatMp)
    {
        this.wechatMp = wechatMp;
    }

    public WechatVideoConfig getWechatVideo()
    {
        return wechatVideo;
    }

    public void setWechatVideo(WechatVideoConfig wechatVideo)
    {
        this.wechatVideo = wechatVideo;
    }

    public DouyinConfig getDouyin()
    {
        return douyin;
    }

    public void setDouyin(DouyinConfig douyin)
    {
        this.douyin = douyin;
    }

    /**
     * 判断指定渠道是否已配置真实API凭证
     */
    public boolean isChannelConfigured(String channelType)
    {
        if ("wechat_mp".equals(channelType))
        {
            return wechatMp.isEnabled() && isNotBlank(wechatMp.getAppId()) && isNotBlank(wechatMp.getAppSecret());
        }
        if ("wechat_video".equals(channelType))
        {
            return wechatVideo.isEnabled() && isNotBlank(wechatVideo.getAppId()) && isNotBlank(wechatVideo.getAppSecret());
        }
        if ("douyin".equals(channelType))
        {
            return douyin.isEnabled() && isNotBlank(douyin.getClientKey()) && isNotBlank(douyin.getClientSecret());
        }
        return false;
    }

    private boolean isNotBlank(String value)
    {
        return value != null && !value.trim().isEmpty() && !value.startsWith("your-");
    }

    /**
     * 获取指定渠道的AppId/ClientKey
     */
    public String getAppIdForChannel(String channelType)
    {
        if ("wechat_mp".equals(channelType))
        {
            return wechatMp.getAppId();
        }
        if ("wechat_video".equals(channelType))
        {
            return wechatVideo.getAppId();
        }
        if ("douyin".equals(channelType))
        {
            return douyin.getClientKey();
        }
        return "";
    }

    // ========== 子配置类 ==========

    public static class WechatMpConfig
    {
        private boolean enabled = false;
        private String appId = "";
        private String appSecret = "";

        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        public String getAppId() { return appId; }
        public void setAppId(String appId) { this.appId = appId; }
        public String getAppSecret() { return appSecret; }
        public void setAppSecret(String appSecret) { this.appSecret = appSecret; }
    }

    public static class WechatVideoConfig
    {
        private boolean enabled = false;
        private String appId = "";
        private String appSecret = "";

        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        public String getAppId() { return appId; }
        public void setAppId(String appId) { this.appId = appId; }
        public String getAppSecret() { return appSecret; }
        public void setAppSecret(String appSecret) { this.appSecret = appSecret; }
    }

    public static class DouyinConfig
    {
        private boolean enabled = false;
        private String clientKey = "";
        private String clientSecret = "";

        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        public String getClientKey() { return clientKey; }
        public void setClientKey(String clientKey) { this.clientKey = clientKey; }
        public String getClientSecret() { return clientSecret; }
        public void setClientSecret(String clientSecret) { this.clientSecret = clientSecret; }
    }
}
