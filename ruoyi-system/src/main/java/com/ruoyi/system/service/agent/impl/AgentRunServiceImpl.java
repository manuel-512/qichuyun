package com.ruoyi.system.service.agent.impl;

import java.util.UUID;
import com.alibaba.fastjson2.JSON;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.system.domain.agent.AgentRun;
import com.ruoyi.system.mapper.AgentRunMapper;
import com.ruoyi.system.service.agent.IAgentRunService;

/**
 * Agent run audit service implementation.
 */
@Service
public class AgentRunServiceImpl implements IAgentRunService
{
    private static final int SNAPSHOT_MAX_LENGTH = 20000;
    private static final int ERROR_MESSAGE_MAX_LENGTH = 500;

    @Autowired
    private AgentRunMapper agentRunMapper;

    @Override
    public AgentRun startRun(String agentType, String scenario, Object inputSnapshot, String remark)
    {
        AgentRun run = buildBaseRun(agentType, scenario, inputSnapshot, remark);
        run.setStatus("running");
        safeInsert(run);
        return run;
    }

    @Override
    public AgentRun disabledRun(String agentType, String scenario, Object inputSnapshot, String message)
    {
        AgentRun run = buildBaseRun(agentType, scenario, inputSnapshot, message);
        run.setStatus("disabled");
        run.setErrorCode("AGENT_DISABLED");
        run.setErrorMessage(truncate(message, ERROR_MESSAGE_MAX_LENGTH));
        safeInsert(run);
        return run;
    }

    @Override
    public void completeRun(AgentRun run, Object outputSnapshot, String modelName, Long latencyMs)
    {
        if (run == null || run.getId() == null)
        {
            return;
        }
        run.setStatus("completed");
        run.setModelName(modelName);
        run.setLatencyMs(latencyMs);
        run.setOutputSnapshot(toSnapshot(outputSnapshot));
        run.setUpdateBy(getCurrentUsername());
        safeUpdate(run);
    }

    @Override
    public void failRun(AgentRun run, String errorCode, String errorMessage, Object outputSnapshot)
    {
        if (run == null || run.getId() == null)
        {
            return;
        }
        run.setStatus("failed");
        run.setErrorCode(truncate(errorCode, 64));
        run.setErrorMessage(truncate(errorMessage, ERROR_MESSAGE_MAX_LENGTH));
        run.setOutputSnapshot(toSnapshot(outputSnapshot));
        run.setUpdateBy(getCurrentUsername());
        safeUpdate(run);
    }

    private AgentRun buildBaseRun(String agentType, String scenario, Object inputSnapshot, String remark)
    {
        AgentRun run = new AgentRun();
        run.setRunNo("AR" + System.currentTimeMillis() + UUID.randomUUID().toString().replace("-", "").substring(0, 8));
        run.setAgentType(isBlank(agentType) ? "sales_follow" : agentType);
        run.setScenario(isBlank(scenario) ? "unknown" : scenario);
        run.setUserId(getCurrentUserId());
        run.setUserName(getCurrentUsername());
        run.setInputSnapshot(toSnapshot(inputSnapshot));
        run.setCreateBy(getCurrentUsername());
        run.setUpdateBy(getCurrentUsername());
        run.setRemark(truncate(remark, ERROR_MESSAGE_MAX_LENGTH));
        return run;
    }

    private void safeInsert(AgentRun run)
    {
        try
        {
            agentRunMapper.insertAgentRun(run);
        }
        catch (Exception e)
        {
            run.setId(null);
        }
    }

    private void safeUpdate(AgentRun run)
    {
        try
        {
            agentRunMapper.updateAgentRun(run);
        }
        catch (Exception e)
        {
            // Agent run log is audit telemetry; it must not block the CRM workflow.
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
            return truncate(JSON.toJSONString(value), SNAPSHOT_MAX_LENGTH);
        }
        catch (Exception e)
        {
            return truncate(String.valueOf(value), SNAPSHOT_MAX_LENGTH);
        }
    }

    private Long getCurrentUserId()
    {
        try
        {
            return SecurityUtils.getUserId();
        }
        catch (Exception e)
        {
            return 0L;
        }
    }

    private String getCurrentUsername()
    {
        try
        {
            return SecurityUtils.getUsername();
        }
        catch (Exception e)
        {
            return "agent";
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
