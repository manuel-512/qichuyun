package com.ruoyi.system.domain.agent;

/**
 * Agent LLM请求对象
 */
public class AgentLlmRequest
{
    private String scenario;
    private String systemPrompt;
    private String userPrompt;
    private String promptTemplateKey;
    private String promptTemplateVersion;
    private boolean promptTemplateFallback;
    private Integer maxTokens;
    private Double temperature;
    private boolean jsonMode = true;
    private String thinkingMode;
    private String reasoningEffort;
    private Integer timeoutSeconds;
    private Integer maxRetries;

    public String getScenario() { return scenario; }
    public void setScenario(String scenario) { this.scenario = scenario; }
    public String getSystemPrompt() { return systemPrompt; }
    public void setSystemPrompt(String systemPrompt) { this.systemPrompt = systemPrompt; }
    public String getUserPrompt() { return userPrompt; }
    public void setUserPrompt(String userPrompt) { this.userPrompt = userPrompt; }
    public String getPromptTemplateKey() { return promptTemplateKey; }
    public void setPromptTemplateKey(String promptTemplateKey) { this.promptTemplateKey = promptTemplateKey; }
    public String getPromptTemplateVersion() { return promptTemplateVersion; }
    public void setPromptTemplateVersion(String promptTemplateVersion) { this.promptTemplateVersion = promptTemplateVersion; }
    public boolean isPromptTemplateFallback() { return promptTemplateFallback; }
    public void setPromptTemplateFallback(boolean promptTemplateFallback) { this.promptTemplateFallback = promptTemplateFallback; }
    public Integer getMaxTokens() { return maxTokens; }
    public void setMaxTokens(Integer maxTokens) { this.maxTokens = maxTokens; }
    public Double getTemperature() { return temperature; }
    public void setTemperature(Double temperature) { this.temperature = temperature; }
    public boolean isJsonMode() { return jsonMode; }
    public void setJsonMode(boolean jsonMode) { this.jsonMode = jsonMode; }
    public String getThinkingMode() { return thinkingMode; }
    public void setThinkingMode(String thinkingMode) { this.thinkingMode = thinkingMode; }
    public String getReasoningEffort() { return reasoningEffort; }
    public void setReasoningEffort(String reasoningEffort) { this.reasoningEffort = reasoningEffort; }
    public Integer getTimeoutSeconds() { return timeoutSeconds; }
    public void setTimeoutSeconds(Integer timeoutSeconds) { this.timeoutSeconds = timeoutSeconds; }
    public Integer getMaxRetries() { return maxRetries; }
    public void setMaxRetries(Integer maxRetries) { this.maxRetries = maxRetries; }
}
