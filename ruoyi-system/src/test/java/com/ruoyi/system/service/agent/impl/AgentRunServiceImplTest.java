package com.ruoyi.system.service.agent.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import com.ruoyi.system.domain.agent.AgentRun;
import com.ruoyi.system.mapper.AgentRunMapper;

/**
 * Agent run audit service tests.
 */
public class AgentRunServiceImplTest
{
    @InjectMocks
    private AgentRunServiceImpl agentRunService;

    @Mock
    private AgentRunMapper agentRunMapper;

    @BeforeEach
    public void setUp()
    {
        MockitoAnnotations.openMocks(this);
        when(agentRunMapper.insertAgentRun(any(AgentRun.class))).thenAnswer(invocation -> {
            AgentRun run = invocation.getArgument(0);
            run.setId(100L);
            return 1;
        });
    }

    @Test
    public void startRun_shouldInsertRunningRecordWithUtf8Snapshot()
    {
        Map<String, Object> input = new HashMap<>();
        input.put("message", "请生成今日跟进建议");

        AgentRun run = agentRunService.startRun("sales_follow", "sales_agent_chat", input, "销售Agent对话");

        assertEquals(100L, run.getId());
        assertTrue(run.getRunNo().startsWith("AR"));
        assertEquals("running", run.getStatus());
        assertTrue(run.getInputSnapshot().contains("请生成今日跟进建议"));
        assertEquals("销售Agent对话", run.getRemark());
        verify(agentRunMapper).insertAgentRun(any(AgentRun.class));
    }

    @Test
    public void completeRun_shouldUpdateCompletedRecord()
    {
        AgentRun run = new AgentRun();
        run.setId(100L);
        Map<String, Object> output = new HashMap<>();
        output.put("answer", "已生成建议");

        agentRunService.completeRun(run, output, "deepseek-chat", 123L);

        ArgumentCaptor<AgentRun> captor = ArgumentCaptor.forClass(AgentRun.class);
        verify(agentRunMapper).updateAgentRun(captor.capture());
        AgentRun updated = captor.getValue();
        assertEquals("completed", updated.getStatus());
        assertEquals("deepseek-chat", updated.getModelName());
        assertEquals(123L, updated.getLatencyMs());
        assertTrue(updated.getOutputSnapshot().contains("已生成建议"));
    }

    @Test
    public void failRun_shouldUpdateFailedRecord()
    {
        AgentRun run = new AgentRun();
        run.setId(100L);

        agentRunService.failRun(run, "LLM_EMPTY", "模型暂无响应", null);

        ArgumentCaptor<AgentRun> captor = ArgumentCaptor.forClass(AgentRun.class);
        verify(agentRunMapper).updateAgentRun(captor.capture());
        AgentRun updated = captor.getValue();
        assertEquals("failed", updated.getStatus());
        assertEquals("LLM_EMPTY", updated.getErrorCode());
        assertEquals("模型暂无响应", updated.getErrorMessage());
    }

    @Test
    public void disabledRun_shouldInsertDisabledRecord()
    {
        AgentRun run = agentRunService.disabledRun("sales_follow", "today_priority", null, "今日优先跟进场景暂未启用");

        assertEquals(100L, run.getId());
        assertEquals("disabled", run.getStatus());
        assertEquals("AGENT_DISABLED", run.getErrorCode());
        assertEquals("今日优先跟进场景暂未启用", run.getErrorMessage());
    }

    @Test
    public void startRun_mapperFailure_shouldNotThrow()
    {
        when(agentRunMapper.insertAgentRun(any(AgentRun.class))).thenThrow(new RuntimeException("db down"));

        AgentRun run = agentRunService.startRun("sales_follow", "sales_agent_chat", null, null);

        assertNull(run.getId());
        assertNotNull(run.getRunNo());
        assertEquals("running", run.getStatus());
    }
}
