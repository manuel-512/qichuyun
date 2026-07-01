package com.ruoyi.web.controller.system;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.async.AsyncRequestNotUsableException;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.system.domain.agent.AgentConversation;
import com.ruoyi.system.domain.agent.AgentApproval;
import com.ruoyi.system.domain.agent.AgentApprovalDecisionRequest;
import com.ruoyi.system.domain.agent.AgentMessage;
import com.ruoyi.system.domain.agent.AgentRun;
import com.ruoyi.system.domain.agent.SalesAgentAdoptResponse;
import com.ruoyi.system.domain.agent.SalesAgentFollowPrefillResponse;
import com.ruoyi.system.domain.agent.SalesAgentChatRequest;
import com.ruoyi.system.domain.agent.SalesAgentAdoptRequest;
import com.ruoyi.system.domain.agent.SalesAgentChatResponse;
import com.ruoyi.system.domain.agent.SalesAgentClosureMetricsResponse;
import com.ruoyi.system.domain.agent.SalesAudioFollowDraftRequest;
import com.ruoyi.system.domain.agent.SalesFollowDraftRequest;
import com.ruoyi.system.domain.agent.SalesFollowDraftResponse;
import com.ruoyi.system.mapper.AgentConversationMapper;
import com.ruoyi.system.mapper.AgentMessageMapper;
import com.ruoyi.system.mapper.AgentRunMapper;
import com.ruoyi.system.service.IAgentConfigService;
import com.ruoyi.system.service.agent.IAgentRunService;
import com.ruoyi.system.service.agent.IAgentRunStepService;
import com.ruoyi.system.service.agent.IAgentApprovalService;
import com.ruoyi.system.service.agent.IAgentLlmGateway;
import com.ruoyi.system.service.agent.ISalesAgentAdoptionService;
import com.ruoyi.system.service.agent.ISalesAudioFollowDraftService;
import com.ruoyi.system.service.agent.ISalesAgentChatService;
import com.ruoyi.system.service.agent.ISalesAgentRecommendationService;
import com.ruoyi.system.service.agent.ISalesAgentSilentCustomerService;
import com.ruoyi.system.service.agent.ISalesFollowDraftService;

/**
 * 销售跟进Agent最小控制器
 */
@RestController
@RequestMapping("/system/agent/sales")
public class AgentSalesController extends BaseController
{
    private static class StreamClientDisconnectedException extends RuntimeException
    {
        private static final long serialVersionUID = 1L;

        StreamClientDisconnectedException(Throwable cause)
        {
            super(cause);
        }
    }

    @Autowired
    private IAgentConfigService agentConfigService;

    @Autowired
    private IAgentLlmGateway agentLlmGateway;

    @Autowired
    private IAgentRunService agentRunService;

    @Autowired
    private IAgentRunStepService agentRunStepService;

    @Autowired
    private ISalesAgentRecommendationService salesAgentRecommendationService;

    @Autowired
    private ISalesAgentSilentCustomerService salesAgentSilentCustomerService;

    @Autowired
    private ISalesAgentChatService salesAgentChatService;

    @Autowired
    private ISalesFollowDraftService salesFollowDraftService;

    @Autowired
    private ISalesAudioFollowDraftService salesAudioFollowDraftService;

    @Autowired
    private ISalesAgentAdoptionService salesAgentAdoptionService;

    @Autowired
    private IAgentApprovalService agentApprovalService;

    @Autowired
    private AgentConversationMapper agentConversationMapper;

    @Autowired
    private AgentMessageMapper agentMessageMapper;

    @Autowired
    private AgentRunMapper agentRunMapper;

    @PreAuthorize("@ss.hasPermi('system:customer:query')")
    @GetMapping("/status")
    public AjaxResult status()
    {
        return success(agentConfigService.getSalesFollowStatus());
    }

    @PreAuthorize("@ss.hasPermi('system:customer:query')")
    @GetMapping("/llm/status")
    public AjaxResult llmStatus()
    {
        return success(agentLlmGateway.getStatus());
    }

    @PreAuthorize("@ss.hasPermi('system:customer:query')")
    @GetMapping("/today-priority")
    public AjaxResult todayPriority(@RequestParam(value = "limit", required = false, defaultValue = "10") Integer limit,
            @RequestParam(value = "refresh", required = false, defaultValue = "false") Boolean refresh)
    {
        Map<String, Object> input = new HashMap<>();
        input.put("limit", limit);
        input.put("refresh", refresh);
        if (!agentConfigService.isTodayPriorityAvailableForCurrentUser())
        {
            AgentRun run = agentRunService.disabledRun("sales_follow", "today_priority", input, "今日优先跟进场景暂未启用");
            Map<String, Object> data = new HashMap<>();
            data.put("enabled", false);
            data.put("rows", java.util.Collections.emptyList());
            data.put("message", "今日优先跟进场景暂未启用");
            putRun(data, run);
            return success(data);
        }
        AgentRun run = agentRunService.startRun("sales_follow", "today_priority", input, "今日优先跟进推荐");
        Map<String, Object> data = new HashMap<>();
        try
        {
            data.put("enabled", true);
            data.put("rows", salesAgentRecommendationService.recommendTodayPriority(limit == null ? 10 : limit, Boolean.TRUE.equals(refresh)));
            data.put("cachedByUserAndDay", !Boolean.TRUE.equals(refresh));
            data.put("message", "今日优先跟进推荐已生成");
            putRun(data, run);
            agentRunService.completeRun(run, data, null, null);
            return success(data);
        }
        catch (Exception e)
        {
            agentRunService.failRun(run, "TODAY_PRIORITY_ERROR", e.getMessage(), data);
            throw e;
        }
    }

    @PreAuthorize("@ss.hasPermi('system:customer:query')")
    @GetMapping("/silent-customers")
    public AjaxResult silentCustomers(@RequestParam(value = "days", required = false, defaultValue = "14") Integer days,
            @RequestParam(value = "limit", required = false, defaultValue = "10") Integer limit,
            @RequestParam(value = "refresh", required = false, defaultValue = "false") Boolean refresh)
    {
        Map<String, Object> input = new HashMap<>();
        input.put("days", days);
        input.put("limit", limit);
        input.put("refresh", refresh);
        if (!agentConfigService.isSalesFollowAgentAvailableForCurrentUser())
        {
            AgentRun run = agentRunService.disabledRun("sales_follow", "silent_customers", input, "起初小云暂未开放");
            Map<String, Object> data = new HashMap<>();
            data.put("enabled", false);
            data.put("rows", java.util.Collections.emptyList());
            data.put("message", "起初小云暂未开放");
            putRun(data, run);
            return success(data);
        }
        AgentRun run = agentRunService.startRun("sales_follow", "silent_customers", input, "沉默客户唤醒建议");
        Map<String, Object> data = new HashMap<>();
        try
        {
            data.put("enabled", true);
            data.put("days", days);
            data.put("rows", salesAgentSilentCustomerService.recommendSilentCustomers(days, limit, refresh));
            data.put("message", "沉默客户唤醒建议已生成");
            putRun(data, run);
            agentRunService.completeRun(run, data, null, null);
            return success(data);
        }
        catch (Exception e)
        {
            agentRunService.failRun(run, "SILENT_CUSTOMERS_ERROR", e.getMessage(), data);
            throw e;
        }
    }

    @PreAuthorize("@ss.hasPermi('system:customer:query')")
    @PostMapping("/chat")
    public AjaxResult chat(@RequestBody SalesAgentChatRequest request)
    {
        if (!agentConfigService.isSalesFollowAgentAvailableForCurrentUser())
        {
            AgentRun run = agentRunService.disabledRun("sales_follow", "sales_agent_chat", request, "起初小云暂未开放");
            Map<String, Object> data = new HashMap<>();
            data.put("success", false);
            data.put("errorCode", "AGENT_DISABLED");
            data.put("errorMessage", "起初小云暂未开放");
            putRun(data, run);
            return success(data);
        }
        AgentRun run = agentRunService.startRun("sales_follow", resolveScenario(request, "sales_agent_chat"), request, "起初小云对话");
        try
        {
            SalesAgentChatResponse response = salesAgentChatService.chat(request);
            attachRun(response, run);
            if (response.isSuccess())
            {
                agentRunService.completeRun(run, response, response.getModelName(), response.getLatencyMs());
            }
            else
            {
                agentRunService.failRun(run, response.getErrorCode(), response.getErrorMessage(), response);
            }
            return success(response);
        }
        catch (Exception e)
        {
            agentRunService.failRun(run, "CHAT_ERROR", e.getMessage(), null);
            throw e;
        }
    }

    @PreAuthorize("@ss.hasPermi('system:customer:query')")
    @PostMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter chatStream(@RequestBody SalesAgentChatRequest request, HttpServletResponse servletResponse)
    {
        servletResponse.setCharacterEncoding("UTF-8");
        servletResponse.setContentType(MediaType.TEXT_EVENT_STREAM_VALUE + ";charset=UTF-8");
        servletResponse.setHeader("Cache-Control", "no-cache, no-transform");
        servletResponse.setHeader("Connection", "keep-alive");
        servletResponse.setHeader("X-Accel-Buffering", "no");
        SseEmitter emitter = new SseEmitter(120000L);
        SecurityContext securityContext = SecurityContextHolder.getContext();
        CompletableFuture.runAsync(() -> {
            SecurityContextHolder.setContext(securityContext);
            AgentRun run = null;
            AtomicInteger auditStepNo = new AtomicInteger(0);
            try
            {
                if (!agentConfigService.isSalesFollowAgentAvailableForCurrentUser())
                {
                    run = agentRunService.disabledRun("sales_follow", "sales_agent_chat_stream", request, "起初小云暂未开放");
                    Map<String, Object> data = new HashMap<>();
                    data.put("success", false);
                    data.put("errorCode", "AGENT_DISABLED");
                    data.put("errorMessage", "起初小云暂未开放");
                    putRun(data, run);
                    sendStreamAnswer(emitter, servletResponse, run, auditStepNo, data.get("errorMessage").toString());
                    sendAuditedStreamEvent(emitter, servletResponse, run, auditStepNo, "error", data);
                    sendAuditedStreamEvent(emitter, servletResponse, run, auditStepNo, "done", data);
                    emitter.complete();
                    return;
                }

                run = agentRunService.startRun("sales_follow", resolveScenario(request, "sales_agent_chat_stream"), request, "起初小云流式对话");
                AgentRun streamRun = run;
                SalesAgentChatResponse response = salesAgentChatService.chatStream(request, (eventName, data) -> {
                    try
                    {
                        sendAuditedStreamEvent(emitter, servletResponse, streamRun, auditStepNo, eventName, data);
                    }
                    catch (Exception e)
                    {
                        if (isClientDisconnected(e))
                        {
                            throw new StreamClientDisconnectedException(e);
                        }
                        throw new RuntimeException(e);
                    }
                });
                attachRun(response, run);
                if (response.isSuccess())
                {
                    agentRunService.completeRun(run, response, response.getModelName(), response.getLatencyMs());
                }
                else
                {
                    agentRunService.failRun(run, response.getErrorCode(), response.getErrorMessage(), response);
                }
                sendAuditedStreamEvent(emitter, servletResponse, run, auditStepNo, "done", response);
                emitter.complete();
            }
            catch (Exception e)
            {
                if (isClientDisconnected(e))
                {
                    if (run != null)
                    {
                        agentRunService.failRun(run, "CLIENT_DISCONNECTED", "客户端已断开SSE连接", null);
                    }
                    emitter.complete();
                    return;
                }
                if (run != null)
                {
                    agentRunService.failRun(run, "STREAM_CHAT_ERROR", e.getMessage(), null);
                }
                try
                {
                    Map<String, Object> data = new HashMap<>();
                    data.put("success", false);
                    data.put("errorCode", "STREAM_CHAT_ERROR");
                    data.put("errorMessage", e.getMessage());
                    putRun(data, run);
                    sendStreamAnswer(emitter, servletResponse, run, auditStepNo, e.getMessage());
                    sendAuditedStreamEvent(emitter, servletResponse, run, auditStepNo, "error", data);
                    sendAuditedStreamEvent(emitter, servletResponse, run, auditStepNo, "done", data);
                }
                catch (Exception ignored)
                {
                }
                emitter.complete();
            }
            finally
            {
                SecurityContextHolder.clearContext();
            }
        });
        return emitter;
    }

    @PreAuthorize("@ss.hasPermi('system:customer:query')")
    @PostMapping("/follow-draft")
    public AjaxResult followDraft(@RequestBody SalesFollowDraftRequest request)
    {
        if (!agentConfigService.isSalesFollowAgentAvailableForCurrentUser())
        {
            AgentRun run = agentRunService.disabledRun("sales_follow", "sales_follow_draft", request, "起初小云暂未开放");
            Map<String, Object> data = new HashMap<>();
            data.put("success", false);
            data.put("errorCode", "AGENT_DISABLED");
            data.put("errorMessage", "起初小云暂未开放");
            putRun(data, run);
            return success(data);
        }
        AgentRun run = agentRunService.startRun("sales_follow", resolveScenario(request, "sales_follow_draft"), request, "跟进草稿生成");
        try
        {
            SalesFollowDraftResponse response = salesFollowDraftService.generateDraft(request);
            attachRun(response, run);
            if (response.isSuccess())
            {
                agentRunService.completeRun(run, response, response.getModelName(), response.getLatencyMs());
            }
            else
            {
                agentRunService.failRun(run, response.getErrorCode(), response.getErrorMessage(), response);
            }
            return success(response);
        }
        catch (Exception e)
        {
            agentRunService.failRun(run, "FOLLOW_DRAFT_ERROR", e.getMessage(), null);
            throw e;
        }
    }

    @PreAuthorize("@ss.hasPermi('system:customer:query')")
    @PostMapping("/audio-follow-draft")
    public AjaxResult audioFollowDraft(@RequestBody SalesAudioFollowDraftRequest request)
    {
        if (!agentConfigService.isSalesFollowAgentAvailableForCurrentUser())
        {
            AgentRun run = agentRunService.disabledRun("sales_follow", "sales_audio_follow_draft", request, "起初小云暂未开放");
            Map<String, Object> data = new HashMap<>();
            data.put("success", false);
            data.put("errorCode", "AGENT_DISABLED");
            data.put("errorMessage", "起初小云暂未开放");
            putRun(data, run);
            return success(data);
        }
        AgentRun run = agentRunService.startRun("sales_follow", "sales_audio_follow_draft", request, "通话后跟进草稿生成");
        try
        {
            SalesFollowDraftResponse response = salesAudioFollowDraftService.generateAudioDraft(request);
            attachRun(response, run);
            if (response.isSuccess())
            {
                agentRunService.completeRun(run, response, response.getModelName(), response.getLatencyMs());
            }
            else
            {
                agentRunService.failRun(run, response.getErrorCode(), response.getErrorMessage(), response);
            }
            return success(response);
        }
        catch (Exception e)
        {
            agentRunService.failRun(run, "AUDIO_FOLLOW_DRAFT_ERROR", e.getMessage(), null);
            throw e;
        }
    }

    @PreAuthorize("@ss.hasPermi('system:customer:query')")
    @GetMapping("/follow-prefill")
    public AjaxResult followPrefill(@RequestParam("customerId") Long customerId,
            @RequestParam(value = "todoId", required = false) Long todoId)
    {
        SalesAgentFollowPrefillResponse response = salesAgentAdoptionService.getFollowPrefill(customerId, todoId);
        return success(response);
    }

    @PreAuthorize("@ss.hasPermi('system:customer:query')")
    @GetMapping("/closure-metrics")
    public AjaxResult closureMetrics(@RequestParam(value = "days", required = false, defaultValue = "30") Integer days)
    {
        SalesAgentClosureMetricsResponse response = salesAgentAdoptionService.getClosureMetrics(days);
        return success(response);
    }

    @PreAuthorize("@ss.hasPermi('system:customer:query')")
    @PostMapping("/approval-request")
    public AjaxResult createApprovalRequest(@RequestBody SalesAgentAdoptRequest request)
    {
        if (!agentConfigService.isSalesFollowAgentAvailableForCurrentUser())
        {
            AgentRun run = agentRunService.disabledRun("sales_follow", "sales_agent_approval_request", request, "起初小云暂未开放");
            Map<String, Object> data = new HashMap<>();
            data.put("success", false);
            data.put("errorCode", "AGENT_DISABLED");
            data.put("errorMessage", "起初小云暂未开放");
            putRun(data, run);
            return success(data);
        }
        AgentRun run = agentRunService.startRun("sales_follow", "sales_agent_approval_request", request, "创建Agent人工确认单");
        Map<String, Object> data = new HashMap<>();
        try
        {
            if (request != null)
            {
                request.setRunId(run.getId());
            }
            AgentApproval approval = agentApprovalService.createAdoptionApproval(request, run.getId());
            data.put("success", true);
            data.put("approvalId", approval.getId());
            data.put("approvalStatus", approval.getApprovalStatus());
            data.put("approvalType", approval.getApprovalType());
            data.put("targetType", approval.getTargetType());
            data.put("targetId", approval.getTargetId());
            data.put("message", "已创建Agent人工确认单");
            putRun(data, run);
            agentRunService.completeRun(run, data, null, null);
            return success(data);
        }
        catch (IllegalArgumentException e)
        {
            data.put("success", false);
            data.put("errorCode", "APPROVAL_REQUEST_INVALID");
            data.put("errorMessage", e.getMessage());
            putRun(data, run);
            agentRunService.failRun(run, "APPROVAL_REQUEST_INVALID", e.getMessage(), data);
            return success(data);
        }
        catch (Exception e)
        {
            data.put("success", false);
            data.put("errorCode", "APPROVAL_REQUEST_ERROR");
            data.put("errorMessage", "创建确认单失败，请稍后再试");
            putRun(data, run);
            agentRunService.failRun(run, "APPROVAL_REQUEST_ERROR", e.getMessage(), data);
            return success(data);
        }
    }

    @PreAuthorize("@ss.hasPermi('system:customer:query')")
    @GetMapping("/approvals")
    public AjaxResult approvals(@RequestParam(value = "status", required = false, defaultValue = "pending") String status,
            @RequestParam(value = "limit", required = false, defaultValue = "20") Integer limit)
    {
        return success(agentApprovalService.listMyApprovals(status, limit));
    }

    @PreAuthorize("@ss.hasPermi('system:customer:query')")
    @PostMapping("/approvals/{approvalId}/approve")
    public AjaxResult approveApproval(@PathVariable("approvalId") Long approvalId)
    {
        if (!agentConfigService.isSalesFollowAgentAvailableForCurrentUser())
        {
            AgentRun run = agentRunService.disabledRun("sales_follow", "sales_agent_approval_execute", approvalId, "起初小云暂未开放");
            Map<String, Object> data = new HashMap<>();
            data.put("success", false);
            data.put("errorCode", "AGENT_DISABLED");
            data.put("errorMessage", "起初小云暂未开放");
            putRun(data, run);
            return success(data);
        }
        AgentRun run = agentRunService.startRun("sales_follow", "sales_agent_approval_execute", approvalId, "确认并执行Agent动作");
        try
        {
            SalesAgentAdoptResponse response = agentApprovalService.approve(approvalId, run.getId());
            attachRun(response, run);
            if (response.isSuccess())
            {
                agentRunService.completeRun(run, response, null, null);
            }
            else
            {
                agentRunService.failRun(run, response.getErrorCode(), response.getErrorMessage(), response);
            }
            return success(response);
        }
        catch (IllegalArgumentException e)
        {
            SalesAgentAdoptResponse response = new SalesAgentAdoptResponse();
            response.setSuccess(false);
            response.setErrorCode("APPROVAL_FORBIDDEN");
            response.setErrorMessage(e.getMessage());
            attachRun(response, run);
            agentRunService.failRun(run, "APPROVAL_FORBIDDEN", e.getMessage(), response);
            return success(response);
        }
        catch (Exception e)
        {
            SalesAgentAdoptResponse response = new SalesAgentAdoptResponse();
            response.setSuccess(false);
            response.setErrorCode("APPROVAL_EXECUTE_ERROR");
            response.setErrorMessage("确认执行失败，请稍后再试");
            attachRun(response, run);
            agentRunService.failRun(run, "APPROVAL_EXECUTE_ERROR", e.getMessage(), response);
            return success(response);
        }
    }

    @PreAuthorize("@ss.hasPermi('system:customer:query')")
    @PostMapping("/approvals/{approvalId}/reject")
    public AjaxResult rejectApproval(@PathVariable("approvalId") Long approvalId,
            @RequestBody(required = false) AgentApprovalDecisionRequest request)
    {
        return approvalDecision(approvalId, request, "reject");
    }

    @PreAuthorize("@ss.hasPermi('system:customer:query')")
    @PostMapping("/approvals/{approvalId}/cancel")
    public AjaxResult cancelApproval(@PathVariable("approvalId") Long approvalId,
            @RequestBody(required = false) AgentApprovalDecisionRequest request)
    {
        return approvalDecision(approvalId, request, "cancel");
    }

    private AjaxResult approvalDecision(Long approvalId, AgentApprovalDecisionRequest request, String decision)
    {
        Map<String, Object> data = new HashMap<>();
        try
        {
            String reason = request == null ? "" : request.getReason();
            AgentApproval approval = "reject".equals(decision)
                    ? agentApprovalService.reject(approvalId, reason)
                    : agentApprovalService.cancel(approvalId, reason);
            data.put("success", true);
            data.put("approvalId", approval.getId());
            data.put("approvalStatus", approval.getApprovalStatus());
            data.put("message", "reject".equals(decision) ? "已驳回确认单" : "已取消确认单");
            return success(data);
        }
        catch (IllegalArgumentException e)
        {
            data.put("success", false);
            data.put("errorCode", "APPROVAL_FORBIDDEN");
            data.put("errorMessage", e.getMessage());
            return success(data);
        }
    }

    @PreAuthorize("@ss.hasPermi('system:customer:query')")
    @PostMapping("/adopt")
    public AjaxResult adopt(@RequestBody SalesAgentAdoptRequest request)
    {
        if (!agentConfigService.isSalesFollowAgentAvailableForCurrentUser())
        {
            AgentRun run = agentRunService.disabledRun("sales_follow", "sales_agent_adopt", request, "起初小云暂未开放");
            Map<String, Object> data = new HashMap<>();
            data.put("success", false);
            data.put("errorCode", "AGENT_DISABLED");
            data.put("errorMessage", "起初小云暂未开放");
            putRun(data, run);
            return success(data);
        }
        AgentRun run = agentRunService.startRun("sales_follow", "sales_agent_adopt", request, "采纳Agent建议");
        try
        {
            if (request != null)
            {
                request.setRunId(run.getId());
            }
            SalesAgentAdoptResponse response = salesAgentAdoptionService.adopt(request);
            attachRun(response, run);
            if (response.isSuccess())
            {
                agentRunService.completeRun(run, response, null, null);
            }
            else
            {
                agentRunService.failRun(run, response.getErrorCode(), response.getErrorMessage(), response);
            }
            return success(response);
        }
        catch (Exception e)
        {
            SalesAgentAdoptResponse response = new SalesAgentAdoptResponse();
            response.setSuccess(false);
            response.setErrorCode("ADOPT_ERROR");
            response.setErrorMessage("采纳记录请求失败，请稍后再试");
            attachRun(response, run);
            agentRunService.failRun(run, "ADOPT_ERROR", e.getMessage(), response);
            return success(response);
        }
    }

    @PreAuthorize("@ss.hasPermi('system:customer:query')")
    @PostMapping("/feedback")
    public AjaxResult feedback(@RequestBody SalesAgentAdoptRequest request)
    {
        if (!agentConfigService.isSalesFollowAgentAvailableForCurrentUser())
        {
            AgentRun run = agentRunService.disabledRun("sales_follow", "sales_agent_feedback", request, "起初小云暂未开放");
            Map<String, Object> data = new HashMap<>();
            data.put("success", false);
            data.put("errorCode", "AGENT_DISABLED");
            data.put("errorMessage", "起初小云暂未开放");
            putRun(data, run);
            return success(data);
        }
        AgentRun run = agentRunService.startRun("sales_follow", "sales_agent_feedback", request, "记录Agent反馈");
        try
        {
            if (request != null)
            {
                request.setRunId(run.getId());
            }
            SalesAgentAdoptResponse response = salesAgentAdoptionService.recordFeedback(request);
            attachRun(response, run);
            if (response.isSuccess())
            {
                agentRunService.completeRun(run, response, null, null);
            }
            else
            {
                agentRunService.failRun(run, response.getErrorCode(), response.getErrorMessage(), response);
            }
            return success(response);
        }
        catch (Exception e)
        {
            SalesAgentAdoptResponse response = new SalesAgentAdoptResponse();
            response.setSuccess(false);
            response.setErrorCode("FEEDBACK_ERROR");
            response.setErrorMessage("反馈记录请求失败，请稍后再试");
            attachRun(response, run);
            agentRunService.failRun(run, "FEEDBACK_ERROR", e.getMessage(), response);
            return success(response);
        }
    }

    @PreAuthorize("@ss.hasPermi('system:customer:query')")
    @PostMapping("/feedback/restore")
    public AjaxResult restoreFeedback(@RequestBody SalesAgentAdoptRequest request)
    {
        if (!agentConfigService.isSalesFollowAgentAvailableForCurrentUser())
        {
            AgentRun run = agentRunService.disabledRun("sales_follow", "sales_agent_feedback_restore", request, "起初小云暂未开放");
            Map<String, Object> data = new HashMap<>();
            data.put("success", false);
            data.put("errorCode", "AGENT_DISABLED");
            data.put("errorMessage", "起初小云暂未开放");
            putRun(data, run);
            return success(data);
        }
        AgentRun run = agentRunService.startRun("sales_follow", "sales_agent_feedback_restore", request, "\u6062\u590dAgent\u63a8\u8350");
        try
        {
            if (request != null)
            {
                request.setRunId(run.getId());
            }
            SalesAgentAdoptResponse response = salesAgentAdoptionService.restoreFeedback(request);
            attachRun(response, run);
            if (response.isSuccess())
            {
                agentRunService.completeRun(run, response, null, null);
            }
            else
            {
                agentRunService.failRun(run, response.getErrorCode(), response.getErrorMessage(), response);
            }
            return success(response);
        }
        catch (Exception e)
        {
            SalesAgentAdoptResponse response = new SalesAgentAdoptResponse();
            response.setSuccess(false);
            response.setErrorCode("RESTORE_FEEDBACK_ERROR");
            response.setErrorMessage("\u6062\u590d\u63a8\u8350\u8bf7\u6c42\u5931\u8d25\uff0c\u8bf7\u7a0d\u540e\u518d\u8bd5");
            attachRun(response, run);
            agentRunService.failRun(run, "RESTORE_FEEDBACK_ERROR", e.getMessage(), response);
            return success(response);
        }
    }

    @PreAuthorize("@ss.hasPermi('system:customer:query')")
    @GetMapping("/feedback/ignored")
    public AjaxResult ignoredFeedback(@RequestParam(value = "limit", required = false, defaultValue = "20") Integer limit)
    {
        if (!agentConfigService.isSalesFollowAgentAvailableForCurrentUser())
        {
            Map<String, Object> data = new HashMap<>();
            data.put("success", false);
            data.put("errorCode", "AGENT_DISABLED");
            data.put("errorMessage", "起初小云暂未开放");
            return success(data);
        }
        return success(salesAgentAdoptionService.listRecentIgnoredFeedback(limit));
    }

    @PreAuthorize("@ss.hasPermi('system:customer:query')")
    @GetMapping("/conversations")
    public AjaxResult conversations(@RequestParam(value = "limit", required = false, defaultValue = "20") Integer limit,
            @RequestParam(value = "pageNum", required = false) Integer pageNum,
            @RequestParam(value = "pageSize", required = false) Integer pageSize)
    {
        int normalizedPageSize = pageSize == null || pageSize <= 0
                ? (limit == null || limit <= 0 ? 20 : limit)
                : pageSize;
        normalizedPageSize = Math.min(normalizedPageSize, 50);
        int normalizedPageNum = pageNum == null || pageNum <= 0 ? 1 : pageNum;
        int offset = (normalizedPageNum - 1) * normalizedPageSize;
        return success(agentConversationMapper.selectByUserId(SecurityUtils.getUserId(), normalizedPageSize, offset));
    }

    @PreAuthorize("@ss.hasPermi('system:customer:query')")
    @GetMapping("/runs/{runId}/steps")
    public AjaxResult runSteps(@PathVariable("runId") Long runId,
            @RequestParam(value = "limit", required = false, defaultValue = "300") Integer limit)
    {
        AgentRun run = agentRunMapper.selectById(runId);
        if (run == null || run.getUserId() == null || !run.getUserId().equals(SecurityUtils.getUserId()))
        {
            return error("运行记录不存在或无权访问");
        }
        return success(agentRunStepService.listByRunId(runId, limit));
    }

    @PreAuthorize("@ss.hasPermi('system:customer:query')")
    @GetMapping("/conversations/{conversationId}/messages")
    public AjaxResult messages(@PathVariable("conversationId") Long conversationId)
    {
        AgentConversation conversation = agentConversationMapper.selectById(conversationId);
        if (conversation == null || conversation.getUserId() == null || !conversation.getUserId().equals(SecurityUtils.getUserId())
                || !"active".equals(conversation.getStatus()))
        {
            return error("会话不存在或无权访问");
        }
        List<AgentMessage> messages = agentMessageMapper.selectByConversationId(conversationId, 100);
        java.util.Collections.reverse(messages);
        return success(messages);
    }

    @PreAuthorize("@ss.hasPermi('system:customer:query')")
    @DeleteMapping("/conversations/{conversationId}")
    public AjaxResult archiveConversation(@PathVariable("conversationId") Long conversationId)
    {
        AgentConversation conversation = agentConversationMapper.selectById(conversationId);
        if (conversation == null || conversation.getUserId() == null || !conversation.getUserId().equals(SecurityUtils.getUserId()))
        {
            return error("会话不存在或无权操作");
        }
        if (!"active".equals(conversation.getStatus()))
        {
            return success("会话已归档");
        }
        int rows = agentConversationMapper.archiveByIdAndUserId(conversationId, SecurityUtils.getUserId());
        return rows > 0 ? success("归档成功") : error("归档失败，请刷新后重试");
    }

    private void putRun(Map<String, Object> data, AgentRun run)
    {
        if (data == null || run == null)
        {
            return;
        }
        data.put("runId", run.getId());
        data.put("runNo", run.getRunNo());
    }

    private void sendStreamEvent(SseEmitter emitter, String eventName, Object data) throws java.io.IOException
    {
        emitter.send(SseEmitter.event()
                .name(eventName)
                .data(data, MediaType.APPLICATION_JSON));
    }

    private void sendStreamEvent(SseEmitter emitter, HttpServletResponse servletResponse, String eventName, Object data) throws java.io.IOException
    {
        sendStreamEvent(emitter, eventName, data);
        servletResponse.flushBuffer();
    }

    private void sendAuditedStreamEvent(SseEmitter emitter, HttpServletResponse servletResponse, AgentRun run,
            AtomicInteger auditStepNo, String eventName, Object data) throws java.io.IOException
    {
        Object payload = attachRunToStreamPayload(data, run);
        agentRunStepService.recordStep(run, nextAuditStepNo(auditStepNo), eventName, payload);
        sendStreamEvent(emitter, servletResponse, eventName, payload);
    }

    private void sendStreamAnswer(SseEmitter emitter, HttpServletResponse servletResponse, AgentRun run,
            AtomicInteger auditStepNo, String text) throws java.io.IOException
    {
        String content = text == null || text.trim().isEmpty() ? "起初小云暂时无法回答，请稍后再试。" : text;
        sendAuditedStreamEvent(emitter, servletResponse, run, auditStepNo, "answer_start", streamPayload("answer_start", "回答", ""));
        Map<String, Object> delta = streamPayload("answer_delta", "回答", content);
        delta.put("delta", content);
        sendAuditedStreamEvent(emitter, servletResponse, run, auditStepNo, "answer_delta", delta);
    }

    private boolean isClientDisconnected(Throwable throwable)
    {
        Throwable current = throwable;
        while (current != null)
        {
            if (current instanceof StreamClientDisconnectedException || current instanceof AsyncRequestNotUsableException
                    || current instanceof java.io.IOException)
            {
                return true;
            }
            String message = current.getMessage();
            if (message != null && (message.contains("Broken pipe") || message.contains("disconnected client")))
            {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    @SuppressWarnings("unchecked")
    private Object attachRunToStreamPayload(Object data, AgentRun run)
    {
        if (data instanceof Map && run != null)
        {
            Map<String, Object> map = (Map<String, Object>) data;
            map.putIfAbsent("runId", run.getId());
            map.putIfAbsent("runNo", run.getRunNo());
        }
        return data;
    }

    private Integer nextAuditStepNo(AtomicInteger auditStepNo)
    {
        if (auditStepNo == null)
        {
            return 1;
        }
        return auditStepNo.incrementAndGet();
    }

    private Map<String, Object> streamPayload(String type, String title, String content)
    {
        Map<String, Object> data = new HashMap<>();
        data.put("type", type);
        data.put("title", title);
        data.put("content", content);
        data.put("timestamp", System.currentTimeMillis());
        return data;
    }

    private String describeIntent(SalesAgentChatRequest request)
    {
        String text = request == null || request.getMessage() == null ? "" : request.getMessage();
        if (containsAny(text, "\u5ba2\u6237\u4f18\u5148\u7ea7", "\u4f18\u5148\u7ea7\u60c5\u51b5", "\u4f18\u5148\u7ea7\u6392\u5e8f",
                "\u4f18\u5148\u7ea7\u6392\u540d", "\u8ddf\u8fdb\u4f18\u5148\u7ea7", "\u6240\u6709\u5ba2\u6237\u4f18\u5148",
                "\u5168\u90e8\u5ba2\u6237\u4f18\u5148", "\u5ba2\u6237\u6392\u540d", "\u4f18\u5148\u5ba2\u6237"))
        {
            return "\u5224\u65ad\u4e3a\u201c\u4eca\u65e5\u4f18\u5148\u8ddf\u8fdb\u63a8\u8350\u201d\uff0c\u4f1a\u4f18\u5148\u8bfb\u53d6\u5ba2\u6237\u8bc4\u5206\u3001\u6c89\u9ed8\u65f6\u95f4\u3001\u6210\u4ea4\u72b6\u6001\u548c\u516c\u6d77\u72b6\u6001\u3002";
        }
        if (containsAny(text, "今天该跟进谁", "优先跟进", "今日优先", "推荐客户", "排名"))
        {
            return "判断为“今日优先跟进推荐”，会优先读取客户评分、沉默时间、成交状态和公海状态。";
        }
        if (containsAny(text, "跟进草稿", "生成草稿", "写跟进", "话术"))
        {
            return "判断为“跟进内容生成”，会结合当前客户上下文生成可人工确认的草稿或话术。";
        }
        if (request != null && request.getCustomerId() != null)
        {
            return "判断为“客户上下文问答”，会优先基于当前选中客户进行分析。";
        }
        return "判断为普通销售跟进问答，会给出通用但可执行的建议。";
    }

    private String describeContextScope(SalesAgentChatRequest request)
    {
        if (request != null && request.getCustomerId() != null)
        {
            return "已带入当前客户，将读取客户画像、最近跟进和通话摘要作为分析依据。";
        }
        return "当前未指定客户，将先根据问题类型判断是否需要查询今日推荐客户。";
    }

    private boolean mayUseTool(SalesAgentChatRequest request)
    {
        if (request != null && request.getCustomerId() != null)
        {
            return true;
        }
        String text = request == null ? "" : request.getMessage();
        if (containsAny(text, "\u5ba2\u6237\u4f18\u5148\u7ea7", "\u4f18\u5148\u7ea7\u60c5\u51b5", "\u4f18\u5148\u7ea7\u6392\u5e8f",
                "\u4f18\u5148\u7ea7\u6392\u540d", "\u8ddf\u8fdb\u4f18\u5148\u7ea7", "\u6240\u6709\u5ba2\u6237\u4f18\u5148",
                "\u5168\u90e8\u5ba2\u6237\u4f18\u5148", "\u5ba2\u6237\u6392\u540d", "\u4f18\u5148\u5ba2\u6237"))
        {
            return true;
        }
        return containsAny(text, "今天该跟进谁", "优先跟进", "今日优先", "推荐客户", "排名");
    }

    private String describeToolResult(SalesAgentChatResponse response)
    {
        if (response == null || response.getToolName() == null)
        {
            return "业务数据读取完成。";
        }
        if ("recommendTodayPriority".equals(response.getToolName()))
        {
            return "已生成今日优先客户推荐列表，后续会按推荐原因和行动价值进行说明。";
        }
        if ("queryCustomerContext".equals(response.getToolName()))
        {
            return "已读取当前客户资料、AI画像、最近跟进和通话摘要。";
        }
        if ("generateFollowDraft".equals(response.getToolName()))
        {
            return "已基于当前客户上下文生成跟进草稿，等待人工确认后再采纳。";
        }
        return "业务工具执行完成。";
    }

    private String buildReasoningSummary(SalesAgentChatResponse response, SalesAgentChatRequest request)
    {
        if (response != null && "recommendTodayPriority".equals(response.getToolName()))
        {
            return "综合客户价值、AI评分、规则评分、沉默天数、成交状态和公海状态，优先挑选更适合今天复联或推进的客户。";
        }
        if (response != null && "generateFollowDraft".equals(response.getToolName()))
        {
            return "先确认客户当前阶段和最近互动，再组织跟进内容、下一步计划和建议话术。";
        }
        if (request != null && request.getCustomerId() != null)
        {
            return "基于当前客户上下文进行判断，优先使用系统已有事实，避免编造客户信息。";
        }
        return "基于问题意图和销售跟进场景整理结论，输出可执行的下一步建议。";
    }

    private boolean containsAny(String text, String... keywords)
    {
        if (text == null)
        {
            return false;
        }
        for (String keyword : keywords)
        {
            if (keyword != null && !keyword.isEmpty() && text.contains(keyword))
            {
                return true;
            }
        }
        return false;
    }

    private void attachRun(SalesAgentChatResponse response, AgentRun run)
    {
        if (response == null || run == null)
        {
            return;
        }
        response.setRunId(run.getId());
        response.setRunNo(run.getRunNo());
    }

    private void attachRun(SalesFollowDraftResponse response, AgentRun run)
    {
        if (response == null || run == null)
        {
            return;
        }
        response.setRunId(run.getId());
        response.setRunNo(run.getRunNo());
    }

    private void attachRun(SalesAgentAdoptResponse response, AgentRun run)
    {
        if (response == null || run == null)
        {
            return;
        }
        response.setRunId(run.getId());
        response.setRunNo(run.getRunNo());
    }

    private String resolveScenario(SalesAgentChatRequest request, String defaultScenario)
    {
        if (request != null && request.getScenario() != null && !request.getScenario().trim().isEmpty())
        {
            return request.getScenario();
        }
        return defaultScenario;
    }

    private String resolveScenario(SalesFollowDraftRequest request, String defaultScenario)
    {
        if (request != null && request.getScenario() != null && !request.getScenario().trim().isEmpty())
        {
            return request.getScenario();
        }
        return defaultScenario;
    }
}
