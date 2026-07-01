package com.ruoyi.system.service.agent;

import java.util.Map;
import com.ruoyi.system.domain.agent.AgentPromptTemplate;
import com.ruoyi.system.domain.agent.AgentResolvedPrompt;

/**
 * Agent prompt template service.
 */
public interface IAgentPromptTemplateService
{
    public AgentPromptTemplate selectEnabledTemplate(String templateKey, String scenario);

    public AgentResolvedPrompt resolve(String templateKey, String scenario, Map<String, Object> variables,
            String fallbackContent);
}
