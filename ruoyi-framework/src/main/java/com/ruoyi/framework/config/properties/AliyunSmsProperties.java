package com.ruoyi.framework.config.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 阿里云短信配置
 */
@Configuration
@ConfigurationProperties(prefix = "aliyun.sms")
public class AliyunSmsProperties
{
    private boolean enabled = true;

    private String accessKeyId;

    private String accessKeySecret;

    private String signName;

    private final Templates templates = new Templates();

    public boolean isEnabled()
    {
        return enabled;
    }

    public void setEnabled(boolean enabled)
    {
        this.enabled = enabled;
    }

    public String getAccessKeyId()
    {
        return accessKeyId;
    }

    public void setAccessKeyId(String accessKeyId)
    {
        this.accessKeyId = accessKeyId;
    }

    public String getAccessKeySecret()
    {
        return accessKeySecret;
    }

    public void setAccessKeySecret(String accessKeySecret)
    {
        this.accessKeySecret = accessKeySecret;
    }

    public String getSignName()
    {
        return signName;
    }

    public void setSignName(String signName)
    {
        this.signName = signName;
    }

    public Templates getTemplates()
    {
        return templates;
    }

    public static class Templates
    {
        private String login;

        private String register;

        public String getLogin()
        {
            return login;
        }

        public void setLogin(String login)
        {
            this.login = login;
        }

        public String getRegister()
        {
            return register;
        }

        public void setRegister(String register)
        {
            this.register = register;
        }
    }
}
