package com.ruoyi.system.service.agent.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Map;
import com.alibaba.fastjson2.JSONObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import com.ruoyi.system.config.AiLlmConfig;
import com.ruoyi.system.domain.agent.AgentLlmRequest;
import com.ruoyi.system.domain.agent.AgentLlmResponse;

/**
 * Agent LLM网关单元测试
 */
public class AgentLlmGatewayImplTest
{
    private AgentLlmGatewayImpl gateway;
    private AiLlmConfig config;

    @BeforeEach
    public void setUp()
    {
        gateway = new AgentLlmGatewayImpl();
        config = new AiLlmConfig();
        ReflectionTestUtils.setField(gateway, "aiLlmConfig", config);
    }

    @Test
    public void parseJsonObject_plainJson_shouldSuccess()
    {
        JSONObject result = gateway.parseJsonObject("{\"score\":88,\"level\":\"A\"}");

        assertNotNull(result);
        assertEquals(88, result.getIntValue("score"));
        assertEquals("A", result.getString("level"));
    }

    @Test
    public void parseJsonObject_markdownFence_shouldSuccess()
    {
        JSONObject result = gateway.parseJsonObject("```json\n{\"nextAction\":\"电话跟进\"}\n```");

        assertNotNull(result);
        assertEquals("电话跟进", result.getString("nextAction"));
    }

    @Test
    public void parseJsonObject_textWithJson_shouldExtractObject()
    {
        JSONObject result = gateway.parseJsonObject("分析结果如下：{\"risk\":\"low\",\"reason\":\"客户近期有互动\"}，请参考。");

        assertNotNull(result);
        assertEquals("low", result.getString("risk"));
        assertEquals("客户近期有互动", result.getString("reason"));
    }

    @Test
    public void parseJsonObject_invalidJson_shouldReturnNull()
    {
        assertNull(gateway.parseJsonObject("不是JSON"));
    }

    @Test
    public void chat_configUnavailable_shouldFailWithoutNetworkCall()
    {
        AgentLlmRequest request = new AgentLlmRequest();
        request.setScenario("today_priority");
        request.setUserPrompt("请输出JSON");
        request.setPromptTemplateKey("sales_agent_today_priority_rerank.system,sales_agent_today_priority_rerank.user");
        request.setPromptTemplateVersion("v1,v1");

        AgentLlmResponse response = gateway.chat(request);

        assertFalse(response.isSuccess());
        assertEquals("CONFIG_UNAVAILABLE", response.getErrorCode());
        assertEquals("LLM未启用", response.getErrorMessage());
        assertEquals("sales_agent_today_priority_rerank.system,sales_agent_today_priority_rerank.user", response.getPromptTemplateKey());
        assertEquals("v1,v1", response.getPromptTemplateVersion());
    }

    @Test
    public void getStatus_shouldMaskApiKey()
    {
        config.setEnabled(true);
        config.setApiKey("test-key");
        config.setApiUrl("https://example.com/v1/chat/completions");
        config.setModel("qwen-test");

        Map<String, Object> status = gateway.getStatus();

        assertEquals(true, status.get("enabled"));
        assertEquals(true, status.get("available"));
        assertEquals(true, status.get("apiKeyConfigured"));
        assertFalse(status.containsKey("apiKey"));
        assertEquals("qwen-test", status.get("model"));
    }

    @Test
    public void chat_circuitOpen_shouldReturnFallbackWithoutNetworkCall()
    {
        config.setEnabled(true);
        config.setApiKey("test-key");
        config.setApiUrl("https://example.com/v1/chat/completions");
        config.setModel("qwen-test");

        AgentLlmRequest request = new AgentLlmRequest();
        request.setScenario("today_priority");
        request.setUserPrompt("请推荐今日优先客户");

        String circuitKey = "tongyi|qwen-test|today_priority";
        ReflectionTestUtils.invokeMethod(gateway, "recordLlmFailure", circuitKey, "TIMEOUT", "timeout");
        ReflectionTestUtils.invokeMethod(gateway, "recordLlmFailure", circuitKey, "TIMEOUT", "timeout");
        ReflectionTestUtils.invokeMethod(gateway, "recordLlmFailure", circuitKey, "TIMEOUT", "timeout");

        AgentLlmResponse response = gateway.chat(request);

        assertFalse(response.isSuccess());
        assertEquals("LLM_CIRCUIT_OPEN", response.getErrorCode());
        assertEquals("模型连续失败，已临时切换为规则模式，请稍后再试", response.getErrorMessage());
    }

    @Test
    public void thinkingPolicy_deepseekV4LevelAnalysis_shouldUseHigh()
    {
        config.setProvider("deepseek");
        config.setModel("deepseek-v4-flash");

        assertEquals(true, config.supportsThinking());
        assertEquals(true, config.shouldUseThinking("level_analysis", null, "客户画像和多条跟进记录"));
        assertEquals("high", config.resolveReasoningEffort("level_analysis", null, null, "客户画像和多条跟进记录"));
    }

    @Test
    public void thinkingPolicy_callSummary_shouldDisable()
    {
        config.setProvider("deepseek");
        config.setModel("deepseek-v4-flash");

        assertEquals(false, config.shouldUseThinking("call_summary", null, "请总结通话内容"));
    }

    @Test
    public void thinkingPolicy_nonDeepseekModel_shouldNotSupport()
    {
        config.setProvider("tongyi");
        config.setModel("qwen-turbo");

        assertEquals(false, config.supportsThinking());
        assertEquals(false, config.shouldUseThinking("level_analysis", null, "客户画像和多条跟进记录"));
    }
}
