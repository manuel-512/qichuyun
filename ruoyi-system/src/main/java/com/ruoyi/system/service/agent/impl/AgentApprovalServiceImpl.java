package com.ruoyi.system.service.agent.impl;

import java.util.Date;
import java.util.List;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.system.domain.agent.AgentApproval;
import com.ruoyi.system.domain.agent.SalesAgentAdoptRequest;
import com.ruoyi.system.domain.agent.SalesAgentAdoptResponse;
import com.ruoyi.system.mapper.AgentApprovalMapper;
import com.ruoyi.system.service.agent.IAgentApprovalService;
import com.ruoyi.system.service.agent.ISalesAgentAdoptionService;

/**
 * Agent approval service implementation.
 */
@Service
public class AgentApprovalServiceImpl implements IAgentApprovalService
{
    private static final int DEFAULT_LIMIT = 20;
    private static final int MAX_LIMIT = 100;

    @Autowired
    private AgentApprovalMapper agentApprovalMapper;

    @Autowired
    private ISalesAgentAdoptionService salesAgentAdoptionService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AgentApproval createAdoptionApproval(SalesAgentAdoptRequest request, Long runId)
    {
        if (request == null || request.getCustomerId() == null)
        {
            throw new IllegalArgumentException("请先选择客户");
        }
        if (isBlank(request.getContent()))
        {
            throw new IllegalArgumentException("请提供待确认的Agent内容");
        }

        SalesAgentAdoptRequest snapshot = copyRequest(request);
        snapshot.setRunId(runId);

        Date now = new Date();
        AgentApproval approval = new AgentApproval();
        approval.setRunId(runId);
        approval.setApprovalType(resolveApprovalType(snapshot));
        approval.setTargetType("customer");
        approval.setTargetId(snapshot.getCustomerId());
        approval.setApprovalStatus("pending");
        approval.setRequestContent(JSON.toJSONString(snapshot));
        approval.setRequesterId(getCurrentUserId());
        approval.setRequesterName(getCurrentUsername());
        approval.setCreateBy(getCurrentUsername());
        approval.setCreateTime(now);
        approval.setRemark(buildCreateRemark(snapshot));
        agentApprovalMapper.insertAgentApproval(approval);
        return approval;
    }

    @Override
    public List<AgentApproval> listMyApprovals(String status, Integer limit)
    {
        return agentApprovalMapper.selectByRequester(getCurrentUserId(), normalizeStatus(status), normalizeLimit(limit));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SalesAgentAdoptResponse approve(Long approvalId, Long executionRunId)
    {
        AgentApproval approval = requireOwnedApprovalForUpdate(approvalId);
        if (!"pending".equals(approval.getApprovalStatus()))
        {
            SalesAgentAdoptResponse response = new SalesAgentAdoptResponse();
            response.setSuccess(false);
            response.setErrorCode("APPROVAL_NOT_PENDING");
            response.setErrorMessage("该确认单已处理，请刷新后查看最新状态");
            return response;
        }

        SalesAgentAdoptRequest request = parseAdoptRequest(approval);
        request.setRunId(executionRunId != null ? executionRunId : approval.getRunId());
        SalesAgentAdoptResponse response = salesAgentAdoptionService.adopt(request);
        Date now = new Date();

        AgentApproval update = new AgentApproval();
        update.setId(approval.getId());
        update.setRunId(request.getRunId());
        update.setApproverId(getCurrentUserId());
        update.setApproverName(getCurrentUsername());
        update.setApprovedTime(now);
        update.setUpdateBy(getCurrentUsername());
            update.setResultContent(JSON.toJSONString(response));
        if (response.isSuccess())
        {
            update.setApprovalStatus("executed");
            update.setExecutedTime(now);
            update.setRemark("已确认并执行");
        }
        else
        {
            update.setApprovalStatus("approved");
            update.setRemark("已确认，执行失败：" + truncate(response.getErrorMessage(), 120));
        }
        agentApprovalMapper.updateAgentApproval(update);

        response.setApprovalId(approval.getId());
        response.setApprovalStatus(update.getApprovalStatus());
        return response;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AgentApproval reject(Long approvalId, String reason)
    {
        AgentApproval approval = requireOwnedApprovalForUpdate(approvalId);
        if (!"pending".equals(approval.getApprovalStatus()))
        {
            return approval;
        }
        AgentApproval update = buildDecisionUpdate(approval, "rejected", reason);
        agentApprovalMapper.updateAgentApproval(update);
        return agentApprovalMapper.selectById(approvalId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AgentApproval cancel(Long approvalId, String reason)
    {
        AgentApproval approval = requireOwnedApprovalForUpdate(approvalId);
        if (!"pending".equals(approval.getApprovalStatus()))
        {
            return approval;
        }
        AgentApproval update = buildDecisionUpdate(approval, "cancelled", reason);
        agentApprovalMapper.updateAgentApproval(update);
        return agentApprovalMapper.selectById(approvalId);
    }

    private AgentApproval requireOwnedApprovalForUpdate(Long approvalId)
    {
        if (approvalId == null)
        {
            throw new IllegalArgumentException("确认单ID不能为空");
        }
        AgentApproval approval = agentApprovalMapper.selectByIdForUpdate(approvalId);
        if (approval == null || approval.getRequesterId() == null || !approval.getRequesterId().equals(getCurrentUserId()))
        {
            throw new IllegalArgumentException("确认单不存在或无权操作");
        }
        return approval;
    }

    private SalesAgentAdoptRequest parseAdoptRequest(AgentApproval approval)
    {
        try
        {
            SalesAgentAdoptRequest request = JSONObject.parseObject(approval.getRequestContent(), SalesAgentAdoptRequest.class);
            return request == null ? new SalesAgentAdoptRequest() : request;
        }
        catch (Exception e)
        {
            throw new IllegalArgumentException("确认单内容无法解析");
        }
    }

    private AgentApproval buildDecisionUpdate(AgentApproval approval, String status, String reason)
    {
        Date now = new Date();
        JSONObject result = new JSONObject();
        result.put("success", true);
        result.put("approvalId", approval.getId());
        result.put("approvalStatus", status);
        result.put("reason", isBlank(reason) ? "" : reason.trim());

        AgentApproval update = new AgentApproval();
        update.setId(approval.getId());
        update.setApprovalStatus(status);
        update.setApproverId(getCurrentUserId());
        update.setApproverName(getCurrentUsername());
        update.setApprovedTime(now);
        update.setResultContent(result.toJSONString());
        update.setUpdateBy(getCurrentUsername());
        update.setRemark(isBlank(reason) ? resolveDecisionRemark(status) : truncate(reason.trim(), 160));
        return update;
    }

    private SalesAgentAdoptRequest copyRequest(SalesAgentAdoptRequest request)
    {
        SalesAgentAdoptRequest copy = new SalesAgentAdoptRequest();
        copy.setRunId(request.getRunId());
        copy.setConversationId(request.getConversationId());
        copy.setCustomerId(request.getCustomerId());
        copy.setActionType(request.getActionType());
        copy.setTitle(request.getTitle());
        copy.setContent(request.getContent());
        copy.setFeedbackReason(request.getFeedbackReason());
        copy.setFeedbackReasonText(request.getFeedbackReasonText());
        copy.setSourceType(request.getSourceType());
        copy.setSourcePayload(request.getSourcePayload());
        copy.setCreateTodo(request.isCreateTodo());
        return copy;
    }

    private String resolveApprovalType(SalesAgentAdoptRequest request)
    {
        if (request.isCreateTodo())
        {
            return "agent_follow_todo";
        }
        if ("today_priority_ignored".equals(request.getActionType()) || "customer_context_ignored".equals(request.getActionType()))
        {
            return "agent_feedback";
        }
        return "agent_adoption";
    }

    private String buildCreateRemark(SalesAgentAdoptRequest request)
    {
        if (request.isCreateTodo())
        {
            return "待确认后创建或更新销售跟进待办";
        }
        return "待确认后记录Agent建议采纳";
    }

    private String resolveDecisionRemark(String status)
    {
        if ("rejected".equals(status))
        {
            return "已驳回";
        }
        if ("cancelled".equals(status))
        {
            return "已取消";
        }
        return "已处理";
    }

    private String normalizeStatus(String status)
    {
        if (isBlank(status))
        {
            return "";
        }
        String value = status.trim();
        if ("pending".equals(value) || "approved".equals(value) || "rejected".equals(value)
                || "cancelled".equals(value) || "executed".equals(value))
        {
            return value;
        }
        return "";
    }

    private int normalizeLimit(Integer limit)
    {
        if (limit == null || limit <= 0)
        {
            return DEFAULT_LIMIT;
        }
        return Math.min(limit, MAX_LIMIT);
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

    private boolean isBlank(String value)
    {
        return value == null || value.trim().isEmpty();
    }

    private String truncate(String value, int maxLength)
    {
        if (value == null || value.length() <= maxLength)
        {
            return value;
        }
        return value.substring(0, Math.max(0, maxLength - 1)) + "...";
    }
}
