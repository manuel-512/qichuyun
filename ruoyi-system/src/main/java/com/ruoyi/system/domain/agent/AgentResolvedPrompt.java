package com.ruoyi.system.domain.agent;

/**
 * Rendered Agent prompt with template metadata.
 */
public class AgentResolvedPrompt
{
    private String templateKey;
    private String versionNo;
    private String scenario;
    private String content;
    private boolean fallback;

    public static AgentResolvedPrompt fallback(String templateKey, String scenario, String content)
    {
        AgentResolvedPrompt prompt = new AgentResolvedPrompt();
        prompt.setTemplateKey(templateKey);
        prompt.setScenario(scenario);
        prompt.setContent(content);
        prompt.setFallback(true);
        return prompt;
    }

    public String getTemplateKey() { return templateKey; }
    public void setTemplateKey(String templateKey) { this.templateKey = templateKey; }
    public String getVersionNo() { return versionNo; }
    public void setVersionNo(String versionNo) { this.versionNo = versionNo; }
    public String getScenario() { return scenario; }
    public void setScenario(String scenario) { this.scenario = scenario; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public boolean isFallback() { return fallback; }
    public void setFallback(boolean fallback) { this.fallback = fallback; }
}
