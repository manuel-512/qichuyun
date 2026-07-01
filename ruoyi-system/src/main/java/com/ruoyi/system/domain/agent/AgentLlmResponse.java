package com.ruoyi.system.domain.agent;

import com.alibaba.fastjson2.JSONObject;

/**
 * Agent LLM响应对象
 */
public class AgentLlmResponse
{
    private boolean success;
    private String errorCode;
    private String errorMessage;
    private String rawContent;
    private String rawResponse;
    private JSONObject jsonContent;
    private String modelName;
    private long latencyMs;
    private int retryCount;
    private String promptTemplateKey;
    private String promptTemplateVersion;
    private boolean promptTemplateFallback;

    public static AgentLlmResponse success(String rawContent, String rawResponse, JSONObject jsonContent, String modelName, long latencyMs, int retryCount)
    {
        AgentLlmResponse response = new AgentLlmResponse();
        response.setSuccess(true);
        response.setRawContent(rawContent);
        response.setRawResponse(rawResponse);
        response.setJsonContent(jsonContent);
        response.setModelName(modelName);
        response.setLatencyMs(latencyMs);
        response.setRetryCount(retryCount);
        return response;
    }

    public static AgentLlmResponse failure(String errorCode, String errorMessage, String rawResponse, String modelName, long latencyMs, int retryCount)
    {
        AgentLlmResponse response = new AgentLlmResponse();
        response.setSuccess(false);
        response.setErrorCode(errorCode);
        response.setErrorMessage(errorMessage);
        response.setRawResponse(rawResponse);
        response.setModelName(modelName);
        response.setLatencyMs(latencyMs);
        response.setRetryCount(retryCount);
        return response;
    }

    public boolean isSuccess() { return success; }
    public void setSuccess(boolean success) { this.success = success; }
    public String getErrorCode() { return errorCode; }
    public void setErrorCode(String errorCode) { this.errorCode = errorCode; }
    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
    public String getRawContent() { return rawContent; }
    public void setRawContent(String rawContent) { this.rawContent = rawContent; }
    public String getRawResponse() { return rawResponse; }
    public void setRawResponse(String rawResponse) { this.rawResponse = rawResponse; }
    public JSONObject getJsonContent() { return jsonContent; }
    public void setJsonContent(JSONObject jsonContent) { this.jsonContent = jsonContent; }
    public String getModelName() { return modelName; }
    public void setModelName(String modelName) { this.modelName = modelName; }
    public long getLatencyMs() { return latencyMs; }
    public void setLatencyMs(long latencyMs) { this.latencyMs = latencyMs; }
    public int getRetryCount() { return retryCount; }
    public void setRetryCount(int retryCount) { this.retryCount = retryCount; }
    public String getPromptTemplateKey() { return promptTemplateKey; }
    public void setPromptTemplateKey(String promptTemplateKey) { this.promptTemplateKey = promptTemplateKey; }
    public String getPromptTemplateVersion() { return promptTemplateVersion; }
    public void setPromptTemplateVersion(String promptTemplateVersion) { this.promptTemplateVersion = promptTemplateVersion; }
    public boolean isPromptTemplateFallback() { return promptTemplateFallback; }
    public void setPromptTemplateFallback(boolean promptTemplateFallback) { this.promptTemplateFallback = promptTemplateFallback; }
}
