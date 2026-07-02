package com.ruoyi.system.service.agent.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import com.ruoyi.system.domain.agent.AgentPromptTemplate;
import com.ruoyi.system.domain.agent.AgentResolvedPrompt;
import com.ruoyi.system.mapper.AgentPromptTemplateMapper;

/**
 * Agent prompt template service tests.
 */
public class AgentPromptTemplateServiceImplTest
{
    @InjectMocks
    private AgentPromptTemplateServiceImpl service;

    @Mock
    private AgentPromptTemplateMapper agentPromptTemplateMapper;

    @BeforeEach
    public void setUp()
    {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    public void resolve_enabledTemplate_shouldRenderVariablesAndKeepMetadata()
    {
        AgentPromptTemplate template = new AgentPromptTemplate();
        template.setTemplateKey("sales_follow_draft.user");
        template.setScenario("sales_follow_draft");
        template.setVersionNo("v2");
        template.setTemplateContent("payload={{payload}}, name={{name}}");
        when(agentPromptTemplateMapper.selectEnabledTemplate(eq("sales_follow_draft.user"), eq("sales_follow_draft")))
                .thenReturn(template);

        Map<String, Object> variables = new HashMap<>();
        variables.put("payload", "{\"customerId\":1}");
        variables.put("name", "demo");

        AgentResolvedPrompt prompt = service.resolve("sales_follow_draft.user", "sales_follow_draft",
                variables, "fallback");

        assertFalse(prompt.isFallback());
        assertEquals("sales_follow_draft.user", prompt.getTemplateKey());
        assertEquals("v2", prompt.getVersionNo());
        assertEquals("payload={\"customerId\":1}, name=demo", prompt.getContent());
    }

    @Test
    public void resolve_missingTemplate_shouldUseFallback()
    {
        when(agentPromptTemplateMapper.selectEnabledTemplate(eq("missing"), eq("scenario"))).thenReturn(null);

        AgentResolvedPrompt prompt = service.resolve("missing", "scenario", null, "fallback prompt");

        assertTrue(prompt.isFallback());
        assertEquals("missing", prompt.getTemplateKey());
        assertEquals("fallback prompt", prompt.getContent());
    }

    @Test
    public void resolve_scenarioTemplateMissing_shouldFallbackToAnyEnabledSameKey()
    {
        AgentPromptTemplate template = new AgentPromptTemplate();
        template.setTemplateKey("sales_follow_draft.system");
        template.setScenario("sales_follow_draft");
        template.setVersionNo("v1");
        template.setTemplateContent("generic template");
        when(agentPromptTemplateMapper.selectEnabledTemplate(eq("sales_follow_draft.system"), eq("sales_audio_follow_draft")))
                .thenReturn(null);
        when(agentPromptTemplateMapper.selectEnabledTemplate(eq("sales_follow_draft.system"), eq(null)))
                .thenReturn(template);

        AgentResolvedPrompt prompt = service.resolve("sales_follow_draft.system", "sales_audio_follow_draft",
                null, "fallback");

        assertFalse(prompt.isFallback());
        assertEquals("sales_follow_draft", prompt.getScenario());
        assertEquals("generic template", prompt.getContent());
    }
}
