package com.ruoyi.system.service.agent.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import com.ruoyi.system.domain.agent.AgentRun;
import com.ruoyi.system.domain.agent.AgentRunStep;
import com.ruoyi.system.mapper.AgentRunStepMapper;

/**
 * Agent run step audit service tests.
 */
public class AgentRunStepServiceImplTest
{
    @InjectMocks
    private AgentRunStepServiceImpl agentRunStepService;

    @Mock
    private AgentRunStepMapper agentRunStepMapper;

    @BeforeEach
    public void setUp()
    {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    public void recordStep_streamPayload_shouldPersistUtf8Fields()
    {
        AgentRun run = buildRun();
        Map<String, Object> payload = new HashMap<>();
        payload.put("seq", 7);
        payload.put("title", "开始分析");
        payload.put("content", "正在读取客户画像");
        payload.put("delta", "客户意向较高");
        payload.put("toolName", "queryCustomerContext");

        agentRunStepService.recordStep(run, 3, "analysis_step_delta", payload);

        ArgumentCaptor<AgentRunStep> captor = ArgumentCaptor.forClass(AgentRunStep.class);
        verify(agentRunStepMapper).insertAgentRunStep(captor.capture());
        AgentRunStep step = captor.getValue();
        assertEquals(100L, step.getRunId());
        assertEquals(Integer.valueOf(3), step.getStepNo());
        assertEquals(Integer.valueOf(7), step.getStreamSeq());
        assertEquals("analysis", step.getEventType());
        assertEquals("streaming", step.getStepStatus());
        assertEquals("开始分析", step.getStepTitle());
        assertEquals("客户意向较高", step.getDeltaContent());
        assertTrue(step.getPayloadJson().contains("正在读取客户画像"));
    }

    @Test
    public void recordStep_missingRun_shouldIgnore()
    {
        agentRunStepService.recordStep(null, 1, "answer_delta", Collections.emptyMap());

        verify(agentRunStepMapper, never()).insertAgentRunStep(any());
    }

    @Test
    public void recordStep_mapperFailure_shouldNotThrow()
    {
        AgentRun run = buildRun();
        when(agentRunStepMapper.insertAgentRunStep(any())).thenThrow(new RuntimeException("db down"));

        agentRunStepService.recordStep(run, 1, "answer_delta", Collections.singletonMap("delta", "回答"));

        verify(agentRunStepMapper).insertAgentRunStep(any());
    }

    @Test
    public void listByRunId_shouldNormalizeLimit()
    {
        when(agentRunStepMapper.selectByRunId(100L, 300)).thenReturn(Collections.emptyList());

        List<AgentRunStep> steps = agentRunStepService.listByRunId(100L, -1);

        assertTrue(steps.isEmpty());
        verify(agentRunStepMapper).selectByRunId(100L, 300);
    }

    private AgentRun buildRun()
    {
        AgentRun run = new AgentRun();
        run.setId(100L);
        run.setRunNo("AR100");
        run.setAgentType("sales_follow");
        run.setScenario("sales_agent_chat_stream");
        run.setUserId(1L);
        run.setUserName("测试用户");
        return run;
    }
}
