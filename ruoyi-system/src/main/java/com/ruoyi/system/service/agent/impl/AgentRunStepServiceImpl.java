package com.ruoyi.system.service.agent.impl;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import com.alibaba.fastjson2.JSON;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.system.domain.agent.AgentRun;
import com.ruoyi.system.domain.agent.AgentRunStep;
import com.ruoyi.system.mapper.AgentRunStepMapper;
import com.ruoyi.system.service.agent.IAgentRunStepService;

/**
 * Agent run step audit service implementation.
 */
@Service
public class AgentRunStepServiceImpl implements IAgentRunStepService
{
    private static final int TITLE_MAX_LENGTH = 200;
    private static final int TEXT_MAX_LENGTH = 2000;
    private static final int PAYLOAD_MAX_LENGTH = 30000;

    @Autowired
    private AgentRunStepMapper agentRunStepMapper;

    @Override
    public void recordStep(AgentRun run, Integer stepNo, String eventName, Object payload)
    {
        if (run == null || run.getId() == null || isBlank(eventName))
        {
            return;
        }
        AgentRunStep step = new AgentRunStep();
        step.setRunId(run.getId());
        step.setRunNo(run.getRunNo());
        step.setAgentType(run.getAgentType());
        step.setScenario(run.getScenario());
        step.setStepNo(stepNo == null || stepNo <= 0 ? 1 : stepNo);
        step.setStreamSeq(extractInteger(payload, "seq"));
        step.setEventName(truncate(eventName, 64));
        step.setEventType(resolveEventType(eventName));
        step.setStepTitle(truncate(extractString(payload, "title"), TITLE_MAX_LENGTH));
        step.setStepContent(truncate(extractString(payload, "content"), TEXT_MAX_LENGTH));
        step.setDeltaContent(truncate(extractString(payload, "delta"), TEXT_MAX_LENGTH));
        step.setToolName(truncate(extractString(payload, "toolName"), 128));
        step.setStepStatus(resolveStepStatus(eventName));
        step.setPayloadJson(toSnapshot(payload));
        step.setUserId(run.getUserId());
        step.setUserName(run.getUserName());
        step.setCreateBy(isBlank(run.getUserName()) ? "agent" : run.getUserName());
        safeInsert(step);
    }

    @Override
    public List<AgentRunStep> listByRunId(Long runId, Integer limit)
    {
        if (runId == null)
        {
            return Collections.emptyList();
        }
        int normalizedLimit = limit == null || limit <= 0 ? 300 : Math.min(limit, 1000);
        return agentRunStepMapper.selectByRunId(runId, normalizedLimit);
    }

    private void safeInsert(AgentRunStep step)
    {
        try
        {
            agentRunStepMapper.insertAgentRunStep(step);
        }
        catch (Exception e)
        {
            // Step telemetry must never block the Agent response stream.
        }
    }

    private String resolveEventType(String eventName)
    {
        if (eventName == null)
        {
            return "event";
        }
        if (eventName.startsWith("analysis_step"))
        {
            return "analysis";
        }
        if (eventName.startsWith("answer"))
        {
            return "answer";
        }
        if (eventName.startsWith("tool") || "card_ready".equals(eventName))
        {
            return "tool";
        }
        if ("stream_fallback".equals(eventName))
        {
            return "fallback";
        }
        if ("done".equals(eventName) || "error".equals(eventName))
        {
            return "terminal";
        }
        return "event";
    }

    private String resolveStepStatus(String eventName)
    {
        if ("error".equals(eventName))
        {
            return "failed";
        }
        if ("done".equals(eventName) || eventName.endsWith("_done") || "card_ready".equals(eventName))
        {
            return "completed";
        }
        if (eventName.endsWith("_start"))
        {
            return "started";
        }
        return "streaming";
    }

    @SuppressWarnings("unchecked")
    private String extractString(Object payload, String key)
    {
        if (!(payload instanceof Map) || isBlank(key))
        {
            return null;
        }
        Object value = ((Map<String, Object>) payload).get(key);
        return value == null ? null : String.valueOf(value);
    }

    @SuppressWarnings("unchecked")
    private Integer extractInteger(Object payload, String key)
    {
        if (!(payload instanceof Map) || isBlank(key))
        {
            return null;
        }
        Object value = ((Map<String, Object>) payload).get(key);
        if (value instanceof Number)
        {
            return ((Number) value).intValue();
        }
        if (value == null)
        {
            return null;
        }
        try
        {
            return Integer.valueOf(String.valueOf(value));
        }
        catch (Exception e)
        {
            return null;
        }
    }

    private String toSnapshot(Object value)
    {
        if (value == null)
        {
            return null;
        }
        try
        {
            return truncate(JSON.toJSONString(value), PAYLOAD_MAX_LENGTH);
        }
        catch (Exception e)
        {
            return truncate(String.valueOf(value), PAYLOAD_MAX_LENGTH);
        }
    }

    private String truncate(String value, int maxLength)
    {
        if (value == null || value.length() <= maxLength)
        {
            return value;
        }
        return value.substring(0, maxLength);
    }

    private boolean isBlank(String value)
    {
        return value == null || value.trim().isEmpty();
    }
}
