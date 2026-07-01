package com.ruoyi.system.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 企业信息查询配置（天眼查/爱企查等）
 *
 * @author 阿然
 */
@Component
@ConfigurationProperties(prefix = "enterprise")
public class EnterpriseConfig
{
    /** 供应商标识：tianyancha / aiqicha */
    private String provider = "tianyancha";

    /** 是否启用演示模式（无真实API时使用模拟数据） */
    private boolean demoMode = true;

    private TianyanChaConfig tianyancha = new TianyanChaConfig();
    private AiqichaConfig aiqicha = new AiqichaConfig();

    public String getProvider()
    {
        return provider;
    }

    public void setProvider(String provider)
    {
        this.provider = provider;
    }

    public boolean isDemoMode()
    {
        return demoMode;
    }

    public void setDemoMode(boolean demoMode)
    {
        this.demoMode = demoMode;
    }

    public TianyanChaConfig getTianyancha()
    {
        return tianyancha;
    }

    public void setTianyancha(TianyanChaConfig tianyancha)
    {
        this.tianyancha = tianyancha;
    }

    public AiqichaConfig getAiqicha()
    {
        return aiqicha;
    }

    public void setAiqicha(AiqichaConfig aiqicha)
    {
        this.aiqicha = aiqicha;
    }

    /**
     * 判断是否已配置真实企业信息API
     */
    public boolean isApiConfigured()
    {
        if ("tianyancha".equals(provider))
        {
            return tianyancha.isEnabled() && isNotBlank(tianyancha.getApiKey());
        }
        if ("aiqicha".equals(provider))
        {
            return aiqicha.isEnabled() && isNotBlank(aiqicha.getApiKey());
        }
        return false;
    }

    private boolean isNotBlank(String value)
    {
        return value != null && !value.trim().isEmpty() && !value.startsWith("your-");
    }

    public static class TianyanChaConfig
    {
        private boolean enabled = false;
        private String apiUrl = "https://open.api.tianyancha.com";
        private String apiKey = "";

        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        public String getApiUrl() { return apiUrl; }
        public void setApiUrl(String apiUrl) { this.apiUrl = apiUrl; }
        public String getApiKey() { return apiKey; }
        public void setApiKey(String apiKey) { this.apiKey = apiKey; }
    }

    public static class AiqichaConfig
    {
        private boolean enabled = false;
        private String apiUrl = "https://aiqicha.baidu.com/openapi";
        private String apiKey = "";

        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        public String getApiUrl() { return apiUrl; }
        public void setApiUrl(String apiUrl) { this.apiUrl = apiUrl; }
        public String getApiKey() { return apiKey; }
        public void setApiKey(String apiKey) { this.apiKey = apiKey; }
    }
}
