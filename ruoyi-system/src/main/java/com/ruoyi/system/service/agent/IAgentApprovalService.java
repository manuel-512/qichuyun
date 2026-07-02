package com.ruoyi.system.service.agent;

import com.ruoyi.system.domain.agent.AgentApproval;
import com.ruoyi.system.domain.agent.SalesAgentAdoptRequest;
import com.ruoyi.system.domain.agent.SalesAgentAdoptResponse;
import java.util.List;

/**
 * Agent approval service.
 */
public interface IAgentApprovalService
{
    public AgentApproval createAdoptionApproval(SalesAgentAdoptRequest request, Long runId);

    public List<AgentApproval> listMyApprovals(String status, Integer limit);

    public SalesAgentAdoptResponse approve(Long approvalId, Long executionRunId);

    public AgentApproval reject(Long approvalId, String reason);

    public AgentApproval cancel(Long approvalId, String reason);
}
