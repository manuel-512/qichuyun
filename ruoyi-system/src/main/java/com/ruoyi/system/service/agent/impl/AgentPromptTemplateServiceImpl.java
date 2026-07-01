package com.ruoyi.system.service.agent.impl;

import java.util.Map;
import com.alibaba.fastjson2.JSON;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.system.domain.agent.AgentPromptTemplate;
import com.ruoyi.system.domain.agent.AgentResolvedPrompt;
import com.ruoyi.system.mapper.AgentPromptTemplateMapper;
import com.ruoyi.system.service.agent.IAgentPromptTemplateService;

/**
 * Agent prompt template service implementation.
 */
@Service
public class AgentPromptTemplateServiceImpl implements IAgentPromptTemplateService
{
    private static final Logger log = LoggerFactory.getLogger(AgentPromptTemplateServiceImpl.class);

    @Autowired
    private AgentPromptTemplateMapper agentPromptTemplateMapper;

    @Override
    public AgentPromptTemplate selectEnabledTemplate(String templateKey, String scenario)
    {
        if (isBlank(templateKey))
        {
            return null;
        }
        try
        {
            return agentPromptTemplateMapper.selectEnabledTemplate(templateKey, scenario);
        }
        catch (Exception e)
        {
            log.warn("Read Agent prompt template failed: templateKey={}, scenario={}", templateKey, scenario, e);
            return null;
        }
    }

    @Override
    public AgentResolvedPrompt resolve(String templateKey, String scenario, Map<String, Object> variables,
            String fallbackContent)
    {
        AgentPromptTemplate template = selectEnabledTemplate(templateKey, scenario);
        if (template == null && !isBlank(scenario))
        {
            template = selectEnabledTemplate(templateKey, null);
        }
        if (template == null || isBlank(template.getTemplateContent()))
        {
            return AgentResolvedPrompt.fallback(templateKey, scenario, fallbackContent);
        }

        AgentResolvedPrompt prompt = new AgentResolvedPrompt();
        prompt.setTemplateKey(template.getTemplateKey());
        prompt.setVersionNo(template.getVersionNo());
        prompt.setScenario(template.getScenario());
        prompt.setContent(render(template.getTemplateContent(), variables));
        prompt.setFallback(false);
        return prompt;
    }

    private String render(String templateContent, Map<String, Object> variables)
    {
        String content = templateContent == null ? "" : templateContent;
        if (variables == null || variables.isEmpty())
        {
            return content;
        }
        for (Map.Entry<String, Object> entry : variables.entrySet())
        {
            String key = entry.getKey();
            if (isBlank(key))
            {
                continue;
            }
            content = content.replace("{{" + key + "}}", stringify(entry.getValue()));
        }
        return content;
    }

    private String stringify(Object value)
    {
        if (value == null)
        {
            return "";
        }
        if (value instanceof CharSequence || value instanceof Number || value instanceof Boolean)
        {
            return String.valueOf(value);
        }
        return JSON.toJSONString(value);
    }

    private boolean isBlank(String value)
    {
        return value == null || value.trim().isEmpty();
    }
}
