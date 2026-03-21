package com.ruoyi.system.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * AI大模型（LLM）配置
 * 支持 OpenAI 兼容协议（通义千问/DeepSeek/百度文心/OpenAI 等）
 *
 * @author 阿然
 */
@Component
@ConfigurationProperties(prefix = "ai.llm")
public class AiLlmConfig
{
    /** 是否启用LLM分析（false时回退到规则引擎） */
    private boolean enabled = false;

    /** LLM供应商标识：tongyi / deepseek / openai / custom */
    private String provider = "tongyi";

    /** API地址（OpenAI兼容格式） */
    private String apiUrl = "https://dashscope.aliyuncs.com/compatible-mode/v1/chat/completions";

    /** API密钥 */
    private String apiKey = "";

    /** 模型名称 */
    private String model = "qwen-turbo";

    /** 请求超时（秒） */
    private int timeout = 30;

    /** 最大重试次数 */
    private int maxRetries = 2;

    /** 最大Token数 */
    private int maxTokens = 1024;

    /** 温度参数（0-1，越低越确定） */
    private double temperature = 0.1;

    /** 是否启用评论分析详细日志 */
    private boolean debugLog = false;

    public boolean isEnabled()
    {
        return enabled;
    }

    public void setEnabled(boolean enabled)
    {
        this.enabled = enabled;
    }

    public String getProvider()
    {
        return provider;
    }

    public void setProvider(String provider)
    {
        this.provider = provider;
    }

    public String getApiUrl()
    {
        return apiUrl;
    }

    public void setApiUrl(String apiUrl)
    {
        this.apiUrl = apiUrl;
    }

    public String getApiKey()
    {
        return apiKey;
    }

    public void setApiKey(String apiKey)
    {
        this.apiKey = apiKey;
    }

    public String getModel()
    {
        return model;
    }

    public void setModel(String model)
    {
        this.model = model;
    }

    public int getTimeout()
    {
        return timeout;
    }

    public void setTimeout(int timeout)
    {
        this.timeout = timeout;
    }

    public int getMaxRetries()
    {
        return maxRetries;
    }

    public void setMaxRetries(int maxRetries)
    {
        this.maxRetries = maxRetries;
    }

    public int getMaxTokens()
    {
        return maxTokens;
    }

    public void setMaxTokens(int maxTokens)
    {
        this.maxTokens = maxTokens;
    }

    public double getTemperature()
    {
        return temperature;
    }

    public void setTemperature(double temperature)
    {
        this.temperature = temperature;
    }

    public boolean isDebugLog()
    {
        return debugLog;
    }

    public void setDebugLog(boolean debugLog)
    {
        this.debugLog = debugLog;
    }

    /**
     * 判断LLM是否可用（完整配置检查）
     */
    public boolean isAvailable()
    {
        if (!enabled) return false;
        if (apiKey == null || apiKey.isEmpty() || apiKey.startsWith("sk-your-") || apiKey.equals("your-api-key")) return false;
        if (apiUrl == null || apiUrl.isEmpty() || apiUrl.equals("http://your-api-url")) return false;
        if (model == null || model.isEmpty()) return false;
        return true;
    }

    /**
     * 获取配置验证错误信息（用于诊断）
     */
    public String getValidationError()
    {
        if (!enabled) return "LLM未启用";
        if (apiKey == null || apiKey.isEmpty()) return "API密钥未配置";
        if (apiKey.startsWith("sk-your-") || apiKey.equals("your-api-key")) return "API密钥为示例值";
        if (apiUrl == null || apiUrl.isEmpty()) return "API地址未配置";
        if (apiUrl.equals("http://your-api-url")) return "API地址为示例值";
        if (model == null || model.isEmpty()) return "模型名称未配置";
        return null;
    }
}
