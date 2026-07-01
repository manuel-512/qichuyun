package com.ruoyi.system.service.agent;

import java.util.Map;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.system.domain.agent.AgentLlmRequest;
import com.ruoyi.system.domain.agent.AgentLlmResponse;

/**
 * Agent统一LLM网关
 */
public interface IAgentLlmGateway
{
    public AgentLlmResponse chat(AgentLlmRequest request);

    public AgentLlmResponse chatStream(AgentLlmRequest request, AgentStreamCallback callback);

    public JSONObject parseJsonObject(String content);

    public Map<String, Object> getStatus();
}
