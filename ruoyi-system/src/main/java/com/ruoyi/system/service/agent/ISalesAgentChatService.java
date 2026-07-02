package com.ruoyi.system.service.agent;

import com.ruoyi.system.domain.agent.SalesAgentChatRequest;
import com.ruoyi.system.domain.agent.SalesAgentChatResponse;

/**
 * Sales Agent chat service.
 */
public interface ISalesAgentChatService
{
    public SalesAgentChatResponse chat(SalesAgentChatRequest request);

    public SalesAgentChatResponse chatStream(SalesAgentChatRequest request, AgentStreamCallback callback);
}
