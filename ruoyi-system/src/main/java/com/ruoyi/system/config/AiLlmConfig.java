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

    /** DeepSeek V4 thinking 策略配置 */
    private Thinking thinking = new Thinking();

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

    public Thinking getThinking()
    {
        return thinking;
    }

    public void setThinking(Thinking thinking)
    {
        this.thinking = thinking == null ? new Thinking() : thinking;
    }

    public boolean supportsThinking()
    {
        return "deepseek".equalsIgnoreCase(provider)
                && model != null
                && model.toLowerCase().contains("deepseek-v4");
    }

    public boolean shouldUseThinking(String scenario, String modeOverride, String sourceText)
    {
        if (thinking == null || !thinking.isEnabled() || !supportsThinking())
        {
            return false;
        }
        String policy = normalizeThinkingPolicy(firstNonBlank(modeOverride, getThinkingPolicy(scenario)));
        if ("disabled".equals(policy))
        {
            return false;
        }
        if ("enabled".equals(policy) || isReasoningEffort(policy))
        {
            return true;
        }
        return shouldAutoUseThinking(scenario, sourceText);
    }

    public String resolveReasoningEffort(String scenario, String modeOverride, String effortOverride, String sourceText)
    {
        String effort = normalizeEffort(effortOverride);
        if (effort != null)
        {
            return effort;
        }
        String policy = normalizeThinkingPolicy(firstNonBlank(modeOverride, getThinkingPolicy(scenario)));
        if (isReasoningEffort(policy))
        {
            return policy;
        }
        if ("level_analysis".equals(normalizeScenario(scenario))
                || "today_priority_rerank".equals(normalizeScenario(scenario))
                || "silent_customer_wakeup".equals(normalizeScenario(scenario)))
        {
            return "high";
        }
        String text = sourceText == null ? "" : sourceText;
        if (text.length() >= 3000)
        {
            return "high";
        }
        return normalizeEffort(thinking.getDefaultEffort()) == null ? "medium" : normalizeEffort(thinking.getDefaultEffort());
    }

    public String getThinkingPolicy(String scenario)
    {
        if (thinking == null)
        {
            return "disabled";
        }
        String normalized = normalizeScenario(scenario);
        if ("level_analysis".equals(normalized) || "customer_level_analysis".equals(normalized))
        {
            return thinking.getLevelAnalysis();
        }
        if ("follow_analysis".equals(normalized) || "customer_follow_analysis".equals(normalized))
        {
            return thinking.getFollowAnalysis();
        }
        if ("call_summary".equals(normalized))
        {
            return thinking.getCallSummary();
        }
        if ("call_analysis".equals(normalized) || "sales_call_analysis".equals(normalized))
        {
            return thinking.getCallAnalysis();
        }
        if ("sales_follow_draft".equals(normalized) || "sales_audio_follow_draft".equals(normalized))
        {
            return thinking.getFollowDraft();
        }
        if (normalized != null && (normalized.startsWith("sales_agent")
                || normalized.contains("today_priority")
                || normalized.contains("silent_customer")
                || normalized.contains("wakeup")))
        {
            return thinking.getSalesAgent();
        }
        return thinking.getDefaultMode();
    }

    private boolean shouldAutoUseThinking(String scenario, String sourceText)
    {
        String normalized = normalizeScenario(scenario);
        if ("level_analysis".equals(normalized) || "customer_level_analysis".equals(normalized)
                || (normalized != null && (normalized.contains("today_priority") || normalized.contains("silent_customer"))))
        {
            return true;
        }
        if ("call_summary".equals(normalized))
        {
            return false;
        }
        String text = sourceText == null ? "" : sourceText;
        if (text.length() >= 1500)
        {
            return true;
        }
        if ("call_analysis".equals(normalized) || "sales_call_analysis".equals(normalized))
        {
            return containsAny(text, "预算", "报价", "合同", "签约", "面积", "入驻", "决策", "竞品", "不需要", "再看看", "暂缓");
        }
        if ("follow_analysis".equals(normalized) || "customer_follow_analysis".equals(normalized))
        {
            return text.length() >= 500 || containsAny(text, "预算", "报价", "合同", "签约", "决策", "不需要", "再看看", "暂缓");
        }
        if ("sales_follow_draft".equals(normalized) || "sales_audio_follow_draft".equals(normalized))
        {
            return text.length() >= 800 || containsAny(text, "异议", "预算", "报价", "合同", "签约", "决策", "不需要", "再看看");
        }
        return false;
    }

    private String normalizeScenario(String scenario)
    {
        return scenario == null ? null : scenario.trim().toLowerCase();
    }

    private String normalizeThinkingPolicy(String value)
    {
        String normalized = value == null ? "" : value.trim().toLowerCase();
        if (normalized.isEmpty())
        {
            return "auto";
        }
        if ("off".equals(normalized) || "false".equals(normalized) || "none".equals(normalized))
        {
            return "disabled";
        }
        if ("on".equals(normalized) || "true".equals(normalized))
        {
            return "enabled";
        }
        if ("disabled".equals(normalized) || "enabled".equals(normalized) || "auto".equals(normalized) || isReasoningEffort(normalized))
        {
            return normalized;
        }
        return "auto";
    }

    private String normalizeEffort(String value)
    {
        String normalized = value == null ? "" : value.trim().toLowerCase();
        return isReasoningEffort(normalized) ? normalized : null;
    }

    private boolean isReasoningEffort(String value)
    {
        return "low".equals(value) || "medium".equals(value) || "high".equals(value) || "max".equals(value);
    }

    private boolean containsAny(String text, String... keywords)
    {
        if (text == null)
        {
            return false;
        }
        for (String keyword : keywords)
        {
            if (keyword != null && !keyword.isEmpty() && text.contains(keyword))
            {
                return true;
            }
        }
        return false;
    }

    private String firstNonBlank(String... values)
    {
        if (values == null)
        {
            return null;
        }
        for (String value : values)
        {
            if (value != null && !value.trim().isEmpty())
            {
                return value;
            }
        }
        return null;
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

    public static class Thinking
    {
        private boolean enabled = true;
        private String defaultMode = "auto";
        private String defaultEffort = "medium";
        private String levelAnalysis = "high";
        private String followAnalysis = "auto";
        private String callSummary = "disabled";
        private String callAnalysis = "auto";
        private String salesAgent = "auto";
        private String followDraft = "auto";

        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        public String getDefaultMode() { return defaultMode; }
        public void setDefaultMode(String defaultMode) { this.defaultMode = defaultMode; }
        public String getDefaultEffort() { return defaultEffort; }
        public void setDefaultEffort(String defaultEffort) { this.defaultEffort = defaultEffort; }
        public String getLevelAnalysis() { return levelAnalysis; }
        public void setLevelAnalysis(String levelAnalysis) { this.levelAnalysis = levelAnalysis; }
        public String getFollowAnalysis() { return followAnalysis; }
        public void setFollowAnalysis(String followAnalysis) { this.followAnalysis = followAnalysis; }
        public String getCallSummary() { return callSummary; }
        public void setCallSummary(String callSummary) { this.callSummary = callSummary; }
        public String getCallAnalysis() { return callAnalysis; }
        public void setCallAnalysis(String callAnalysis) { this.callAnalysis = callAnalysis; }
        public String getSalesAgent() { return salesAgent; }
        public void setSalesAgent(String salesAgent) { this.salesAgent = salesAgent; }
        public String getFollowDraft() { return followDraft; }
        public void setFollowDraft(String followDraft) { this.followDraft = followDraft; }
    }
}
