package com.ruoyi.system.service.agent.impl;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.system.domain.agent.AgentConversation;
import com.ruoyi.system.domain.agent.AgentLlmRequest;
import com.ruoyi.system.domain.agent.AgentLlmResponse;
import com.ruoyi.system.domain.agent.AgentMessage;
import com.ruoyi.system.domain.agent.SalesAgentChatRequest;
import com.ruoyi.system.domain.agent.SalesAgentChatResponse;
import com.ruoyi.system.domain.agent.SalesAgentAdoptRequest;
import com.ruoyi.system.domain.agent.SalesAgentAdoptResponse;
import com.ruoyi.system.domain.agent.SalesAudioFollowDraftRequest;
import com.ruoyi.system.domain.agent.SalesFollowDraftRequest;
import com.ruoyi.system.domain.agent.SalesFollowDraftResponse;
import com.ruoyi.system.domain.agent.SalesPriorityRecommendation;
import com.ruoyi.system.mapper.AgentConversationMapper;
import com.ruoyi.system.mapper.AgentMessageMapper;
import com.ruoyi.system.service.agent.AgentStreamCallback;
import com.ruoyi.system.service.agent.IAgentLlmGateway;
import com.ruoyi.system.service.agent.ISalesAgentAdoptionService;
import com.ruoyi.system.service.agent.ISalesAgentChatService;
import com.ruoyi.system.service.agent.ISalesAgentRecommendationService;
import com.ruoyi.system.service.agent.ISalesAudioFollowDraftService;
import com.ruoyi.system.service.agent.ISalesAgentToolService;
import com.ruoyi.system.service.agent.ISalesFollowDraftService;

/**
 * ChatGPT-like Sales Agent chat service.
 */
@Service
public class SalesAgentChatServiceImpl implements ISalesAgentChatService
{
    private static final int MAX_MESSAGE_LENGTH = 1000;
    private static final int ANSWER_STREAM_CHUNK_SIZE = 4;
    private static final long ANALYSIS_STREAM_EVENT_PAUSE_MS = 18L;
    private static final String LOCAL_FALLBACK_MODEL = "local-sales-agent-fallback";
    private static final String ACTION_STATUS_PENDING = "pending";
    private static final String ACTION_STATUS_EXECUTED = "executed";
    private static final String ACTION_STATUS_CANCELLED = "cancelled";
    private static final String ACTION_KIND_CUSTOMER_TODO = "create_customer_todo";
    private static final String ACTION_KIND_PRIORITY_TODOS = "create_priority_todos";

    private static class CustomerReference
    {
        private Long customerId;
        private String customerName;
    }

    @Autowired
    private IAgentLlmGateway agentLlmGateway;

    @Autowired
    private AgentConversationMapper agentConversationMapper;

    @Autowired
    private AgentMessageMapper agentMessageMapper;

    @Autowired
    private ISalesAgentToolService salesAgentToolService;

    @Autowired
    private ISalesAgentRecommendationService salesAgentRecommendationService;

    @Autowired
    private ISalesFollowDraftService salesFollowDraftService;

    @Autowired
    private ISalesAudioFollowDraftService salesAudioFollowDraftService;

    @Autowired
    private ISalesAgentAdoptionService salesAgentAdoptionService;

    @Override
    public SalesAgentChatResponse chat(SalesAgentChatRequest request)
    {
        SalesAgentChatResponse result = new SalesAgentChatResponse();
        String message = request == null ? null : request.getMessage();
        if (isBlank(message))
        {
            result.setSuccess(false);
            result.setErrorCode("EMPTY_MESSAGE");
            result.setErrorMessage("请输入你想让起初小云协助处理的问题");
            return result;
        }
        if (message.length() > MAX_MESSAGE_LENGTH)
        {
            result.setSuccess(false);
            result.setErrorCode("MESSAGE_TOO_LONG");
            result.setErrorMessage("问题内容过长，请控制在1000字以内");
            return result;
        }
        request = ensureRequest(request, message);
        resolveImplicitCustomerContext(request);

        AgentConversation conversation = resolveConversation(request, message);
        resolveConversationCustomerContext(request, conversation, message);
        result.setConversationId(conversation.getId());
        result.setConversationNo(conversation.getConversationNo());
        saveMessage(conversation.getId(), "user", message, null, null, null, null, null);

        String intent = resolveIntent(request, message);
        result.setIntent(intent);
        SalesAgentChatResponse toolResponse = tryExecuteToolIntent(request, conversation, message, intent, result, true);
        if (toolResponse != null)
        {
            return toolResponse;
        }

        JSONObject businessContext = buildBusinessContext(request);
        List<AgentMessage> history = loadRecentHistory(conversation.getId());

        AgentLlmRequest llmRequest = new AgentLlmRequest();
        llmRequest.setScenario(resolveScenario(request));
        llmRequest.setSystemPrompt(buildSystemPrompt());
        llmRequest.setUserPrompt(buildUserPrompt(request, businessContext, history));
        llmRequest.setJsonMode(true);
        llmRequest.setTemperature(0.2D);
        llmRequest.setMaxTokens("chat".equals(intent) ? 900 : 1800);
        llmRequest.setThinkingMode("chat".equals(intent) ? "disabled" : "auto");

        AgentLlmResponse llmResponse = agentLlmGateway.chat(llmRequest);
        result.setModelName(llmResponse == null ? null : llmResponse.getModelName());
        result.setLatencyMs(llmResponse == null ? 0L : llmResponse.getLatencyMs());
        if (llmResponse == null || !llmResponse.isSuccess() || llmResponse.getJsonContent() == null)
        {
            if ("chat".equals(intent))
            {
                applyLocalChatFallback(result, request, llmResponse);
                saveMessage(conversation.getId(), "assistant", result.getAnswer(), buildStreamContentJson(result, intent, request),
                        result.getModelName(), result.getLatencyMs(), 1, null);
                agentConversationMapper.touchConversation(conversation.getId(), 2);
                return result;
            }
            result.setSuccess(false);
            result.setErrorCode(llmResponse == null ? "LLM_EMPTY" : llmResponse.getErrorCode());
            result.setErrorMessage(llmResponse == null ? "模型暂无响应" : llmResponse.getErrorMessage());
            saveMessage(conversation.getId(), "assistant", result.getErrorMessage(), null, result.getModelName(), result.getLatencyMs(), 0, result.getErrorCode());
            agentConversationMapper.touchConversation(conversation.getId(), 2);
            return result;
        }
        SalesAgentChatResponse response = applyJsonResponse(result, llmResponse.getJsonContent());
        applyChatTrustMetadata(response, businessContext);
        validateBusinessAnswer(response, businessContext);
        JSONObject contentJson = llmResponse.getJsonContent();
        appendTrustMetadata(contentJson, response);
        saveMessage(conversation.getId(), "assistant", response.getAnswer(), contentJson.toJSONString(), response.getModelName(), response.getLatencyMs(), response.isSuccess() ? 1 : 0, response.getErrorCode());
        agentConversationMapper.touchConversation(conversation.getId(), 2);
        return response;
    }

    @Override
    public SalesAgentChatResponse chatStream(SalesAgentChatRequest request, AgentStreamCallback callback)
    {
        SalesAgentChatResponse result = new SalesAgentChatResponse();
        String message = request == null ? null : request.getMessage();
        AtomicInteger sequence = new AtomicInteger(0);
        emitAnalysisStep(callback, sequence, "开始分析", "正在理解你的跟进问题，并准备读取相关业务上下文。");
        if (isBlank(message))
        {
            result.setSuccess(false);
            result.setErrorCode("EMPTY_MESSAGE");
            result.setErrorMessage("请输入你想让起初小云协助处理的问题");
            emitAnswerStart(callback, sequence);
            emitAnswerDelta(callback, sequence, result.getErrorMessage());
            return result;
        }
        if (message.length() > MAX_MESSAGE_LENGTH)
        {
            result.setSuccess(false);
            result.setErrorCode("MESSAGE_TOO_LONG");
            result.setErrorMessage("问题内容过长，请控制在1000字以内");
            emitAnswerStart(callback, sequence);
            emitAnswerDelta(callback, sequence, result.getErrorMessage());
            return result;
        }
        request = ensureRequest(request, message);
        Map<String, Object> resolvedCustomer = resolveImplicitCustomerContext(request);
        if (resolvedCustomer != null)
        {
            emitAnalysisStep(callback, sequence, "识别客户上下文",
                    "已从问题中识别到客户“" + resolvedCustomer.get("customerName") + "”，正在读取该客户资料。");
        }

        AgentConversation conversation = resolveConversation(request, message);
        Map<String, Object> resolvedConversationCustomer = resolveConversationCustomerContext(request, conversation, message);
        if (resolvedConversationCustomer != null)
        {
            emitAnalysisStep(callback, sequence, "承接上一轮客户",
                    "已根据上一轮结果识别到客户“" + resolvedConversationCustomer.get("customerName") + "”，本轮将基于该客户继续处理。");
        }
        result.setConversationId(conversation.getId());
        result.setConversationNo(conversation.getConversationNo());
        saveMessage(conversation.getId(), "user", message, null, null, null, null, null);

        String intent = resolveIntent(request, message);
        result.setIntent(intent);
        emitAnalysisStep(callback, sequence, "识别问题意图", describeIntent(intent, request));
        emitAnalysisStep(callback, sequence, "准备业务上下文", describeContextScope(request));
        if (!"chat".equals(intent))
        {
            emit(callback, "tool_start", streamPayload(sequence, "tool_start", "读取业务数据", "正在查询客户画像、跟进记录或今日优先客户推荐。"));
            emit(callback, "tool_delta", streamPayload(sequence, "tool_delta", "读取业务数据", "业务工具已启动，正在等待查询结果。"));
        }
        String toolStepId = null;
        if (!"chat".equals(intent))
        {
            toolStepId = "step-" + sequence.incrementAndGet();
            emitAnalysisStepStart(callback, sequence, toolStepId, "\u8bfb\u53d6\u4e1a\u52a1\u6570\u636e");
            emitAnalysisStepDelta(callback, sequence, toolStepId, "\u8bfb\u53d6\u4e1a\u52a1\u6570\u636e", "\u6b63\u5728\u8c03\u7528\u5ba2\u6237\u3001\u8ddf\u8fdb\u548c\u63a8\u8350\u5de5\u5177\u3002");
        }
        SalesAgentChatResponse toolResponse = tryExecuteToolIntent(request, conversation, message, intent, result, false);
        if (toolResponse != null)
        {
            if (toolStepId != null)
            {
                emitAnalysisStepDelta(callback, sequence, toolStepId, "\u8bfb\u53d6\u4e1a\u52a1\u6570\u636e", describeToolResult(toolResponse));
                emitAnalysisStepDone(callback, sequence, toolStepId, "\u8bfb\u53d6\u4e1a\u52a1\u6570\u636e");
            }
            emitToolResult(callback, sequence, toolResponse);
            emitAnalysisStep(callback, sequence, "推导摘要", buildReasoningSummary(toolResponse, request));
            if (shouldStreamToolNarrative(toolResponse))
            {
                return streamToolNarrative(request, conversation, toolResponse, sequence, callback);
            }
            emitAnswerStart(callback, sequence);
            emitAnswerByChunks(callback, sequence, toolResponse.getAnswer());
            saveAssistantToolMessage(conversation, toolResponse, request);
            return toolResponse;
        }

        emitAnalysisStep(callback, sequence, "整理回答思路", "正在结合当前会话和客户上下文形成销售建议。");
        JSONObject businessContext = buildBusinessContext(request);
        List<AgentMessage> history = loadRecentHistory(conversation.getId());

        AgentLlmRequest llmRequest = new AgentLlmRequest();
        llmRequest.setScenario(resolveScenario(request));
        llmRequest.setSystemPrompt(buildStreamingSystemPrompt());
        llmRequest.setUserPrompt(buildStreamingUserPrompt(request, businessContext, history));
        llmRequest.setJsonMode(false);
        llmRequest.setTemperature(0.2D);
        llmRequest.setMaxTokens("chat".equals(intent) ? 900 : 1800);
        llmRequest.setThinkingMode("chat".equals(intent) ? "disabled" : "auto");

        emitAnalysisStep(callback, sequence, "推导摘要", buildReasoningSummary(null, request));
        String generationStepId = "step-" + sequence.incrementAndGet();
        emitAnalysisStepStart(callback, sequence, generationStepId, "\u8c03\u7528\u6a21\u578b\u751f\u6210\u56de\u7b54");
        emitAnalysisStepDelta(callback, sequence, generationStepId, "\u8c03\u7528\u6a21\u578b\u751f\u6210\u56de\u7b54", "\u5df2\u5411\u5927\u6a21\u578b\u53d1\u8d77\u6d41\u5f0f\u8bf7\u6c42\uff0c\u6b63\u5728\u7b49\u5f85\u9996\u4e2a\u8f93\u51fa\u7247\u6bb5\u3002");
        boolean[] firstAnswerDelta = new boolean[] { true };
        String modelReasoningStepId = "model-reasoning-" + sequence.incrementAndGet();
        boolean[] publicModelProgressSent = new boolean[] { false };
        emitAnalysisStepStart(callback, sequence, modelReasoningStepId, "\u6a21\u578b\u5b9e\u65f6\u5206\u6790");
        emitAnalysisStepDelta(callback, sequence, modelReasoningStepId, "\u6a21\u578b\u5b9e\u65f6\u5206\u6790",
                "\u6b63\u5728\u7efc\u5408\u4e1a\u52a1\u4e0a\u4e0b\u6587\u3001\u5ba2\u6237\u72b6\u6001\u548c\u5386\u53f2\u5bf9\u8bdd\uff0c\u7ec4\u7ec7\u53ef\u6267\u884c\u7684\u9500\u552e\u5efa\u8bae\u3002");
        StringBuilder answer = new StringBuilder();
        AgentLlmResponse llmResponse = agentLlmGateway.chatStream(llmRequest, (eventName, data) -> {
            if ("model_reasoning_delta".equals(eventName))
            {
                if (!publicModelProgressSent[0])
                {
                    publicModelProgressSent[0] = true;
                    emitAnalysisStepDelta(callback, sequence, modelReasoningStepId, "\u6a21\u578b\u5b9e\u65f6\u5206\u6790",
                            "\u5df2\u8fdb\u5165\u6a21\u578b\u63a8\u7406\u9636\u6bb5\uff0c\u6b63\u5728\u68b3\u7406\u4f18\u5148\u7ea7\u4f9d\u636e\u3001\u98ce\u9669\u70b9\u548c\u4e0b\u4e00\u6b65\u8ddf\u8fdb\u52a8\u4f5c\u3002");
                }
                return;
            }
            if ("answer_delta".equals(eventName))
            {
                String delta = sanitizeAnswerText(data == null ? "" : String.valueOf(data));
                if (firstAnswerDelta[0] && !isBlank(delta))
                {
                    firstAnswerDelta[0] = false;
                    emitAnalysisStepDelta(callback, sequence, generationStepId, "\u8c03\u7528\u6a21\u578b\u751f\u6210\u56de\u7b54", "\u5df2\u6536\u5230\u6a21\u578b\u9996\u4e2a\u56de\u7b54\u7247\u6bb5\uff0c\u6b63\u5728\u6301\u7eed\u8f93\u51fa\u3002");
                }
                answer.append(delta);
            }
        });
        emitAnalysisStepDone(callback, sequence, generationStepId, "\u8c03\u7528\u6a21\u578b\u751f\u6210\u56de\u7b54");
        emitAnalysisStepDone(callback, sequence, modelReasoningStepId, "\u6a21\u578b\u5b9e\u65f6\u5206\u6790");
        if (llmResponse == null || !llmResponse.isSuccess())
        {
            emitStreamFallback(callback, sequence, llmResponse);
            llmResponse = agentLlmGateway.chat(llmRequest);
            if (llmResponse != null && llmResponse.isSuccess())
            {
                answer.setLength(0);
                answer.append(sanitizeAnswerText(llmResponse.getRawContent()));
            }
        }
        result.setModelName(llmResponse == null ? null : llmResponse.getModelName());
        result.setLatencyMs(llmResponse == null ? 0L : llmResponse.getLatencyMs());
        if (llmResponse == null || !llmResponse.isSuccess() || isBlank(answer.toString()))
        {
            if ("chat".equals(intent))
            {
                applyLocalChatFallback(result, request, llmResponse);
                emitAnswerStart(callback, sequence);
                emitAnswerByChunks(callback, sequence, result.getAnswer());
                saveMessage(conversation.getId(), "assistant", result.getAnswer(), buildStreamContentJson(result, intent, request),
                        result.getModelName(), result.getLatencyMs(), 1, null);
                agentConversationMapper.touchConversation(conversation.getId(), 2);
                return result;
            }
            result.setSuccess(false);
            result.setErrorCode(llmResponse == null ? "LLM_EMPTY" : llmResponse.getErrorCode());
            result.setErrorMessage(llmResponse == null ? "模型暂无响应" : llmResponse.getErrorMessage());
            emitAnswerStart(callback, sequence);
            emitAnswerDelta(callback, sequence, result.getErrorMessage());
            saveMessage(conversation.getId(), "assistant", result.getErrorMessage(), null, result.getModelName(), result.getLatencyMs(), 0, result.getErrorCode());
            agentConversationMapper.touchConversation(conversation.getId(), 2);
            return result;
        }
        result.setSuccess(true);
        result.setAnswer(sanitizeAnswerText(answer.toString()));
        result.setSuggestions(defaultStreamSuggestions(request));
        applyChatTrustMetadata(result, businessContext);
        validateBusinessAnswer(result, businessContext);
        emitAnswerStart(callback, sequence);
        emitAnswerByChunks(callback, sequence, result.getAnswer());
        saveMessage(conversation.getId(), "assistant", result.getAnswer(), buildStreamContentJson(result, intent, request), result.getModelName(), result.getLatencyMs(), 1, null);
        agentConversationMapper.touchConversation(conversation.getId(), 2);
        return result;
    }

    private SalesAgentChatRequest ensureRequest(SalesAgentChatRequest request, String message)
    {
        SalesAgentChatRequest normalized = request == null ? new SalesAgentChatRequest() : request;
        if (isBlank(normalized.getMessage()))
        {
            normalized.setMessage(message);
        }
        return normalized;
    }

    private Map<String, Object> resolveImplicitCustomerContext(SalesAgentChatRequest request)
    {
        if (request == null || request.getCustomerId() != null)
        {
            return null;
        }
        String candidate = extractCustomerNameCandidate(request.getMessage());
        if (isBlank(candidate))
        {
            return null;
        }
        List<Map<String, Object>> customers = salesAgentToolService.searchCustomers(candidate, 3);
        if (customers == null || customers.isEmpty())
        {
            return null;
        }
        Map<String, Object> customer = customers.get(0);
        Object id = customer.get("id");
        if (id instanceof Number)
        {
            request.setCustomerId(((Number) id).longValue());
            return customer;
        }
        if (id != null)
        {
            try
            {
                request.setCustomerId(Long.valueOf(String.valueOf(id)));
                return customer;
            }
            catch (Exception ignored)
            {
                return null;
            }
        }
        return null;
    }

    private Map<String, Object> resolveConversationCustomerContext(SalesAgentChatRequest request,
            AgentConversation conversation, String message)
    {
        if (request == null || request.getCustomerId() != null || conversation == null || conversation.getId() == null)
        {
            return null;
        }
        Integer ordinal = resolveReferencedCustomerOrdinal(message);
        if (ordinal == null)
        {
            return null;
        }
        List<AgentMessage> messages = agentMessageMapper.selectByConversationId(conversation.getId(), 12);
        CustomerReference reference = findCustomerReference(messages, ordinal);
        if (reference == null || reference.customerId == null)
        {
            return null;
        }
        request.setCustomerId(reference.customerId);
        if (conversation.getCustomerId() == null)
        {
            conversation.setCustomerId(reference.customerId);
            agentConversationMapper.updateAgentConversation(conversation);
        }
        Map<String, Object> resolved = new HashMap<>();
        resolved.put("id", reference.customerId);
        resolved.put("customerId", reference.customerId);
        resolved.put("customerName", isBlank(reference.customerName) ? "\u4e0a\u4e00\u8f6e\u9009\u4e2d\u5ba2\u6237" : reference.customerName);
        return resolved;
    }

    private Integer resolveReferencedCustomerOrdinal(String message)
    {
        String text = message == null ? "" : message.trim().toLowerCase();
        if (isBlank(text) || !hasCustomerReferenceAction(text))
        {
            return null;
        }
        Integer explicit = extractExplicitCustomerOrdinal(text);
        if (explicit != null)
        {
            return explicit;
        }
        if (containsAny(text, "\u8fd9\u4e2a\u5ba2\u6237", "\u8be5\u5ba2\u6237", "\u8fd9\u4e2a\u4eba", "\u8fd9\u4e2a", "\u521a\u624d\u90a3\u4e2a",
                "\u4e0a\u9762\u90a3\u4e2a", "\u524d\u9762\u90a3\u4e2a", "\u4ed6", "\u5979", "\u5b83"))
        {
            return 1;
        }
        return null;
    }

    private boolean hasCustomerReferenceAction(String text)
    {
        return containsAny(text, "\u5ba2\u6237", "\u8ddf\u8fdb", "\u8bdd\u672f", "\u8349\u7a3f", "\u5f00\u573a\u767d", "\u5f85\u529e",
                "\u5206\u6790", "\u8054\u7cfb", "\u63a8\u8fdb", "\u590d\u8054", "\u98ce\u9669", "\u610f\u5411", "\u4e0d\u56de\u590d",
                "\u4ed6", "\u5979", "\u5b83", "\u8fd9\u4e2a", "\u8be5");
    }

    private Integer extractExplicitCustomerOrdinal(String text)
    {
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("\u7b2c\\s*(\\d{1,2})\\s*(\u4e2a|\u4f4d|\u540d|\u53f7)?").matcher(text);
        if (matcher.find())
        {
            return parsePositiveOrdinal(matcher.group(1));
        }
        matcher = java.util.regex.Pattern.compile("(\\d{1,2})\\s*(\u53f7|\u4e2a|\u4f4d|\u540d)").matcher(text);
        if (matcher.find())
        {
            return parsePositiveOrdinal(matcher.group(1));
        }
        String[] chineseOrdinals = new String[] { "\u4e00", "\u4e8c", "\u4e24", "\u4e09", "\u56db", "\u4e94", "\u516d", "\u4e03", "\u516b", "\u4e5d", "\u5341" };
        for (int i = 0; i < chineseOrdinals.length; i++)
        {
            String value = chineseOrdinals[i];
            int ordinal = "\u4e24".equals(value) ? 2 : i + 1;
            if (containsAny(text, "\u7b2c" + value + "\u4e2a", "\u7b2c" + value + "\u4f4d", "\u7b2c" + value + "\u540d", "\u7b2c" + value + "\u53f7"))
            {
                return ordinal;
            }
        }
        return null;
    }

    private Integer parsePositiveOrdinal(String value)
    {
        try
        {
            int ordinal = Integer.parseInt(value);
            return ordinal > 0 && ordinal <= 20 ? ordinal : null;
        }
        catch (Exception ignored)
        {
            return null;
        }
    }

    private CustomerReference findCustomerReference(List<AgentMessage> messages, int ordinal)
    {
        if (messages == null || messages.isEmpty() || ordinal <= 0)
        {
            return null;
        }
        for (AgentMessage message : messages)
        {
            if (message == null || !"assistant".equals(message.getRole()) || isBlank(message.getContentJson()))
            {
                continue;
            }
            List<CustomerReference> references = extractCustomerReferences(message.getContentJson());
            if (references.size() >= ordinal)
            {
                return references.get(ordinal - 1);
            }
        }
        return null;
    }

    private List<CustomerReference> extractCustomerReferences(String contentJson)
    {
        if (isBlank(contentJson))
        {
            return Collections.emptyList();
        }
        try
        {
            JSONObject content = JSON.parseObject(contentJson);
            List<CustomerReference> references = new ArrayList<>();
            appendCustomerReferences(references, content.get("customerRefs"));
            if (references.isEmpty())
            {
                appendCustomerReferences(references, content.get("toolResult"));
            }
            return references;
        }
        catch (Exception ignored)
        {
            return Collections.emptyList();
        }
    }

    private JSONArray buildCustomerReferenceJson(SalesAgentChatResponse response, SalesAgentChatRequest request)
    {
        List<CustomerReference> references = new ArrayList<>();
        if (response != null)
        {
            appendCustomerReferences(references, response.getToolResult());
        }
        if (request != null && request.getCustomerId() != null && references.isEmpty())
        {
            CustomerReference reference = new CustomerReference();
            reference.customerId = request.getCustomerId();
            reference.customerName = null;
            addCustomerReference(references, reference);
        }
        JSONArray array = new JSONArray();
        for (int i = 0; i < references.size(); i++)
        {
            CustomerReference reference = references.get(i);
            JSONObject item = new JSONObject();
            item.put("index", i + 1);
            item.put("customerId", reference.customerId);
            item.put("customerName", reference.customerName);
            array.add(item);
        }
        return array;
    }

    @SuppressWarnings("unchecked")
    private void appendCustomerReferences(List<CustomerReference> references, Object value)
    {
        if (references == null || value == null)
        {
            return;
        }
        if (value instanceof SalesPriorityRecommendation)
        {
            SalesPriorityRecommendation item = (SalesPriorityRecommendation) value;
            CustomerReference reference = new CustomerReference();
            reference.customerId = item.getCustomerId();
            reference.customerName = item.getCustomerName();
            addCustomerReference(references, reference);
            return;
        }
        if (value instanceof JSONArray)
        {
            JSONArray array = (JSONArray) value;
            for (int i = 0; i < array.size(); i++)
            {
                appendCustomerReferences(references, array.get(i));
            }
            return;
        }
        if (value instanceof Iterable)
        {
            for (Object item : (Iterable<?>) value)
            {
                appendCustomerReferences(references, item);
            }
            return;
        }
        if (value instanceof JSONObject)
        {
            appendCustomerReferenceObject(references, (JSONObject) value);
            return;
        }
        if (value instanceof Map)
        {
            JSONObject json = new JSONObject();
            json.putAll((Map<String, Object>) value);
            appendCustomerReferenceObject(references, json);
        }
    }

    private void appendCustomerReferenceObject(List<CustomerReference> references, JSONObject json)
    {
        if (json == null)
        {
            return;
        }
        CustomerReference reference = new CustomerReference();
        reference.customerId = longValue(json, "customerId");
        if (reference.customerId == null)
        {
            reference.customerId = longValue(json, "id");
        }
        reference.customerName = textValue(json, "customerName", textValue(json, "name", null));
        addCustomerReference(references, reference);
        appendCustomerReferences(references, json.get("customer"));
        appendCustomerReferences(references, json.get("toolResult"));
        appendCustomerReferences(references, json.get("rows"));
    }

    private void addCustomerReference(List<CustomerReference> references, CustomerReference reference)
    {
        if (references == null || reference == null || reference.customerId == null)
        {
            return;
        }
        for (CustomerReference existing : references)
        {
            if (reference.customerId.equals(existing.customerId))
            {
                return;
            }
        }
        references.add(reference);
    }

    private String extractCustomerNameCandidate(String message)
    {
        String text = message == null ? "" : message.trim();
        if (isBlank(text))
        {
            return null;
        }
        String[] starts = new String[] { "\u6839\u636e", "\u7ed9", "\u5e2e", "\u4e3a", "\u9488\u5bf9", "\u57fa\u4e8e" };
        String[] ends = new String[] { "\u8fd9\u4e2a\u5ba2\u6237", "\u8be5\u5ba2\u6237", "\u5ba2\u6237", "\u751f\u6210", "\u5199", "\u505a", "\u6765", "\u7684" };
        for (String start : starts)
        {
            int startIndex = text.indexOf(start);
            if (startIndex < 0)
            {
                continue;
            }
            int from = startIndex + start.length();
            int endIndex = findNearestEnd(text, from, ends);
            String candidate = cleanupCustomerNameCandidate(text.substring(from, endIndex < 0 ? text.length() : endIndex));
            if (!isBlank(candidate))
            {
                return candidate;
            }
        }
        int customerIndex = text.indexOf("\u5ba2\u6237");
        if (customerIndex > 0)
        {
            int from = Math.max(0, customerIndex - 12);
            String candidate = cleanupCustomerNameCandidate(text.substring(from, customerIndex));
            if (!isBlank(candidate))
            {
                return candidate;
            }
        }
        return null;
    }

    private int findNearestEnd(String text, int from, String[] ends)
    {
        int nearest = -1;
        for (String end : ends)
        {
            int index = text.indexOf(end, from);
            if (index >= 0 && (nearest < 0 || index < nearest))
            {
                nearest = index;
            }
        }
        return nearest;
    }

    private String cleanupCustomerNameCandidate(String value)
    {
        if (value == null)
        {
            return null;
        }
        String candidate = value.replaceAll("[\\s，。！？、；：,.!?;:]+", "");
        candidate = candidate.replaceAll("^(一下|我|这个|该|客户|能不能|可以|请)+", "");
        candidate = candidate.replaceAll("(这个|该|客户|一下|吗|呢|吧)+$", "");
        if (candidate.length() < 2 || candidate.length() > 30)
        {
            return null;
        }
        return candidate;
    }

    private AgentConversation resolveConversation(SalesAgentChatRequest request, String message)
    {
        Long userId = getCurrentUserId();
        if (request != null && request.getConversationId() != null)
        {
            AgentConversation existing = agentConversationMapper.selectById(request.getConversationId());
            if (existing != null && "active".equals(existing.getStatus()) && (existing.getUserId() == null || existing.getUserId().equals(userId)))
            {
                if (request.getCustomerId() != null && existing.getCustomerId() == null)
                {
                    existing.setCustomerId(request.getCustomerId());
                    agentConversationMapper.updateAgentConversation(existing);
                }
                return existing;
            }
        }
        AgentConversation conversation = new AgentConversation();
        conversation.setConversationNo("AC" + System.currentTimeMillis() + UUID.randomUUID().toString().replace("-", "").substring(0, 8));
        conversation.setAgentType("sales_follow");
        conversation.setScenario(resolveScenario(request));
        conversation.setTitle(buildTitle(message));
        conversation.setUserId(userId);
        conversation.setUserName(getCurrentUsername());
        conversation.setCustomerId(request == null ? null : request.getCustomerId());
        conversation.setStatus("active");
        conversation.setMessageCount(0);
        conversation.setLastMessageTime(new Date());
        conversation.setCreateBy(getCurrentUsername());
        agentConversationMapper.insertAgentConversation(conversation);
        return conversation;
    }

    private SalesAgentChatResponse tryExecuteToolIntent(SalesAgentChatRequest request, AgentConversation conversation,
            String message, String intent, SalesAgentChatResponse result, boolean saveImmediately)
    {
        if ("chat".equals(intent))
        {
            return null;
        }
        if ("customer_overview".equals(intent))
        {
            int limit = resolvePriorityRecommendationLimit(message);
            List<Map<String, Object>> customers = salesAgentToolService.searchCustomers("", Math.max(20, limit));
            List<?> priorityRows = salesAgentRecommendationService.recommendTodayPriority(limit, false);
            result.setSuccess(true);
            result.setIntent(intent);
            result.setToolName("recommendTodayPriority");
            result.setToolResult(priorityRows);
            result.setAnswer(buildCustomerOverviewAnswer(customers, priorityRows, limit, message));
            result.setSuggestions(java.util.Arrays.asList("\u5e2e\u6211\u7ed9\u7b2c\u4e00\u4e2a\u91cd\u70b9\u5ba2\u6237\u751f\u6210\u8ddf\u8fdb\u8349\u7a3f", "\u628a\u8fd9\u4e9b\u91cd\u70b9\u5ba2\u6237\u90fd\u521b\u5efa\u5f85\u529e"));
            applyToolTrustMetadata(result);
            validateBusinessAnswer(result, null);
            if (saveImmediately)
            {
                saveAssistantToolMessage(conversation, result, request);
            }
            return result;
        }
        if ("batch_priority_todo".equals(intent))
        {
            int limit = Math.min(resolvePriorityRecommendationLimit(message), 5);
            List<?> rows = salesAgentRecommendationService.recommendTodayPriority(limit, false);
            result.setSuccess(true);
            result.setIntent(intent);
            result.setToolName("createPriorityTodos");
            result.setToolResult(rows);
            result.setAnswer(createPriorityTodosFromRecommendations(conversation, rows, limit));
            result.setSuggestions(java.util.Arrays.asList("\u67e5\u770b\u4eca\u65e5\u4f18\u5148\u5ba2\u6237", "\u5e2e\u6211\u7ed9\u7b2c\u4e00\u4e2a\u5ba2\u6237\u751f\u6210\u8ddf\u8fdb\u8349\u7a3f"));
            applyToolTrustMetadata(result);
            validateBusinessAnswer(result, null);
            if (saveImmediately)
            {
                saveAssistantToolMessage(conversation, result, request);
            }
            return result;
        }
        if ("today_priority".equals(intent))
        {
            int limit = resolvePriorityRecommendationLimit(message);
            List<?> rows = salesAgentRecommendationService.recommendTodayPriority(limit, false);
            result.setSuccess(true);
            result.setIntent(intent);
            result.setToolName("recommendTodayPriority");
            result.setToolResult(rows);
            result.setAnswer(buildPriorityToolAnswer(rows, limit));
            result.setSuggestions(java.util.Arrays.asList("\u5e2e\u6211\u7ed9\u7b2c\u4e00\u4e2a\u5ba2\u6237\u751f\u6210\u8ddf\u8fdb\u8349\u7a3f", "\u5e2e\u6211\u751f\u6210\u7535\u8bdd\u5f00\u573a\u767d"));
            applyToolTrustMetadata(result);
            validateBusinessAnswer(result, null);
            if (saveImmediately)
            {
                saveAssistantToolMessage(conversation, result, request);
            }
            return result;
        }
        if ("customer_context".equals(intent))
        {
            Long customerId = request == null ? null : request.getCustomerId();
            if (customerId == null)
            {
                return missingCustomerResponse(conversation, result, intent, saveImmediately);
            }
            JSONObject context = buildBusinessContext(request);
            result.setSuccess(true);
            result.setIntent(intent);
            result.setToolName("queryCustomerContext");
            result.setToolResult(context);
            JSONObject enhancement = tryBuildCustomerContextEnhancement(request, context, result);
            result.setAnswer(buildCustomerContextToolAnswer(context, enhancement));
            result.setSuggestions(java.util.Arrays.asList("\u57fa\u4e8e\u8fd9\u4e2a\u5ba2\u6237\u751f\u6210\u8ddf\u8fdb\u8349\u7a3f", "\u5e2e\u6211\u751f\u6210\u5ba2\u6237\u5f02\u8bae\u5904\u7406\u8bdd\u672f"));
            applyChatTrustMetadata(result, context);
            validateBusinessAnswer(result, context);
            if (saveImmediately)
            {
                saveAssistantToolMessage(conversation, result, request);
            }
            return result;
        }
        if ("follow_draft".equals(intent))
        {
            Long customerId = request == null ? null : request.getCustomerId();
            if (customerId == null)
            {
                return missingCustomerResponse(conversation, result, intent, saveImmediately);
            }
            SalesFollowDraftRequest draftRequest = new SalesFollowDraftRequest();
            draftRequest.setConversationId(conversation.getId());
            draftRequest.setCustomerId(customerId);
            draftRequest.setAudioRecordId(request == null ? null : request.getAudioRecordId());
            draftRequest.setUserRequirement(message);
            draftRequest.setScenario(request != null && request.getAudioRecordId() != null ? "sales_audio_follow_draft" : "sales_follow_draft");
            SalesFollowDraftResponse draft = request != null && request.getAudioRecordId() != null
                    ? generateAudioDraft(conversation, request, message)
                    : salesFollowDraftService.generateDraft(draftRequest);
            result.setSuccess(draft.isSuccess());
            result.setIntent(intent);
            result.setToolName("generateFollowDraft");
            result.setDraft(draft);
            result.setToolResult(draft);
            result.setErrorCode(draft.getErrorCode());
            result.setErrorMessage(draft.getErrorMessage());
            result.setModelName(draft.getModelName());
            result.setLatencyMs(draft.getLatencyMs());
            result.setAnswer(draft.isSuccess() ? buildDraftToolAnswer(draft) : draft.getErrorMessage());
            result.setSuggestions(draft.isSuccess() ? java.util.Arrays.asList("\u7ee7\u7eed\u4f18\u5316\u8fd9\u4efd\u8349\u7a3f", "\u5e2e\u6211\u751f\u6210\u7535\u8bdd\u5f00\u573a\u767d") : Collections.emptyList());
            applyDraftTrustMetadata(result, draft);
            validateBusinessAnswer(result, null);
            if (saveImmediately && !draft.isSuccess())
            {
                saveAssistantToolMessage(conversation, result, request);
            }
            return result;
        }
        return null;
    }

    private String buildCustomerContextToolAnswer(JSONObject context)
    {
        return buildCustomerContextToolAnswer(context, null);
    }

    private String buildCustomerContextToolAnswer(JSONObject context, JSONObject enhancement)
    {
        JSONObject customer = toJSONObject(context == null ? null : context.get("customer"));
        JSONObject customerAi = toJSONObject(context == null ? null : context.get("customerAi"));
        JSONArray recentFollows = toJSONArray(context == null ? null : context.get("recentFollows"));
        JSONArray recentAudioSummaries = toJSONArray(context == null ? null : context.get("recentAudioSummaries"));
        String customerName = textValue(customer, "customerName", "\u5f53\u524d\u5ba2\u6237");
        List<String> customerFacts = new ArrayList<>();
        addIfPresentUnique(customerFacts, "\u72b6\u6001" + customerStatusLabel(intValue(customer, "customerStatus")));
        addIfPresentUnique(customerFacts, textValue(customer, "intention", null) == null ? null : "\u610f\u5411" + textValue(customer, "intention", ""));
        addIfPresentUnique(customerFacts, textValue(customer, "industryType", null) == null ? null : "\u884c\u4e1a" + textValue(customer, "industryType", ""));
        addIfPresentUnique(customerFacts, textValue(customer, "requiredArea", null) == null ? null : "\u9700\u6c42\u9762\u79ef" + textValue(customer, "requiredArea", ""));
        addIfPresentUnique(customerFacts, Integer.valueOf(1).equals(intValue(customer, "isInPool")) ? "\u5f53\u524d\u5728\u516c\u6d77\u6c60" : null);
        addIfPresentUnique(customerFacts, textValue(customer, "ownerName", null) == null ? null : "\u5f52\u5c5e" + textValue(customer, "ownerName", ""));

        List<String> aiFacts = new ArrayList<>();
        addIfPresentUnique(aiFacts, intValue(customerAi, "aiScore") == null ? null : "AI\u8bc4\u5206" + intValue(customerAi, "aiScore") + "\u5206");
        addIfPresentUnique(aiFacts, textValue(customerAi, "aiLevel", null) == null ? null : "AI\u7b49\u7ea7" + textValue(customerAi, "aiLevel", ""));
        addIfPresentUnique(aiFacts, textValue(customerAi, "riskLevel", null) == null ? null : "\u98ce\u9669" + riskLevelLabel(textValue(customerAi, "riskLevel", null)));
        addIfPresentUnique(aiFacts, textValue(customerAi, "suggestion", null) == null ? null : textValue(customerAi, "suggestion", ""));

        JSONObject latestFollow = recentFollows == null || recentFollows.isEmpty() ? null : toJSONObject(recentFollows.get(0));
        JSONObject latestAudio = recentAudioSummaries == null || recentAudioSummaries.isEmpty() ? null : toJSONObject(recentAudioSummaries.get(0));
        StringBuilder builder = new StringBuilder();
        builder.append("\u5df2\u8bfb\u53d6\u5ba2\u6237\u201c").append(customerName).append("\u201d\u7684\u4e0a\u4e0b\u6587\u3002\n\n");
        appendContextLine(builder, "\u5ba2\u6237\u73b0\u72b6", customerFacts.isEmpty() ? "\u7cfb\u7edf\u6682\u672a\u63d0\u4f9b\u5b8c\u6574\u5ba2\u6237\u8d44\u6599" : String.join("\uff1b", customerFacts));
        appendContextLine(builder, "AI\u753b\u50cf", aiFacts.isEmpty() ? "\u7cfb\u7edf\u6682\u672a\u63d0\u4f9bAI\u753b\u50cf" : String.join("\uff1b", aiFacts));
        appendContextLine(builder, "\u6700\u8fd1\u8ddf\u8fdb", buildLatestFollowSummary(latestFollow, recentFollows == null ? 0 : recentFollows.size()));
        appendContextLine(builder, "\u901a\u8bdd\u6458\u8981", buildLatestAudioSummary(latestAudio, recentAudioSummaries == null ? 0 : recentAudioSummaries.size()));
        appendContextLine(builder, "\u5173\u952e\u5224\u65ad", buildCustomerKeyJudgment(customer, customerAi, latestFollow, latestAudio, enhancement));
        appendContextLine(builder, "\u8ddf\u8fdb\u98ce\u9669", buildCustomerRiskSummary(customer, customerAi, latestFollow));
        appendContextLine(builder, "\u4eca\u5929\u52a8\u4f5c", buildCustomerNextAction(customer, customerAi, latestFollow, enhancement));
        appendContextLine(builder, "\u5efa\u8bae\u8bdd\u672f", buildCustomerSuggestedScript(customer, customerAi, latestFollow, latestAudio, enhancement));
        appendContextLine(builder, "\u9700\u4eba\u5de5\u786e\u8ba4", buildCustomerManualCheckSummary(customer, customerAi, latestFollow, enhancement));
        return builder.toString().trim();
    }

    private JSONObject tryBuildCustomerContextEnhancement(SalesAgentChatRequest request, JSONObject context, SalesAgentChatResponse result)
    {
        if (context == null || context.isEmpty() || agentLlmGateway == null)
        {
            return null;
        }
        try
        {
            AgentLlmRequest llmRequest = new AgentLlmRequest();
            llmRequest.setScenario("sales_customer_context_plan");
            llmRequest.setSystemPrompt(buildCustomerContextEnhancementSystemPrompt());
            llmRequest.setUserPrompt(buildCustomerContextEnhancementPrompt(request, context));
            llmRequest.setJsonMode(true);
            llmRequest.setTemperature(0.2D);
            llmRequest.setMaxTokens(900);
            llmRequest.setThinkingMode("auto");
            AgentLlmResponse llmResponse = agentLlmGateway.chat(llmRequest);
            if (llmResponse == null || !llmResponse.isSuccess() || llmResponse.getJsonContent() == null)
            {
                return null;
            }
            if (result != null)
            {
                result.setModelName(llmResponse.getModelName());
                result.setLatencyMs(llmResponse.getLatencyMs());
            }
            return llmResponse.getJsonContent();
        }
        catch (Exception ignored)
        {
            return null;
        }
    }

    private String buildCustomerContextEnhancementSystemPrompt()
    {
        return "你是销售主管型客户跟进分析助手。你只能基于输入的客户资料、AI画像、最近跟进和通话摘要给建议，不能编造客户事实。"
                + "必须输出严格JSON，字段为keyJudgment、todayAction、suggestedScript、manualCheckItems。"
                + "如果客户在公海池，todayAction必须先确认认领或分配权限，不能直接建议联系客户。"
                + "如果客户已成交，不要按拓展客户推进，应转为交付、复购或维护建议。"
                + "如果风险等级高，话术要低压、确认式，不能催促成交。";
    }

    private String buildCustomerContextEnhancementPrompt(SalesAgentChatRequest request, JSONObject context)
    {
        JSONObject payload = new JSONObject();
        payload.put("message", request == null ? "" : request.getMessage());
        payload.put("customerId", request == null ? null : request.getCustomerId());
        payload.put("businessContext", context);
        return "请把以下客户上下文整理成单客户今日跟进方案增强字段。"
                + "返回JSON示例：{\"keyJudgment\":\"一句关键判断\",\"todayAction\":\"今天最应该做的动作\",\"suggestedScript\":\"销售可直接使用的话术\",\"manualCheckItems\":[\"需确认项\"]}。"
                + "不要输出Markdown，不要输出内部字段名解释，不要把不存在的信息当事实。上下文：" + payload.toJSONString();
    }

    private String buildCustomerKeyJudgment(JSONObject customer, JSONObject customerAi, JSONObject latestFollow,
            JSONObject latestAudio, JSONObject enhancement)
    {
        if (Integer.valueOf(2).equals(intValue(customer, "customerStatus")))
        {
            return "\u5ba2\u6237\u5df2\u6210\u4ea4\uff0c\u4eca\u5929\u4e0d\u6309\u62d3\u5c55\u8ddf\u8fdb\u5904\u7406\uff0c\u5efa\u8bae\u8f6c\u5411\u4ea4\u4ed8\u6ee1\u610f\u5ea6\u3001\u590d\u8d2d\u6216\u8f6c\u4ecb\u7ef4\u62a4\u3002";
        }
        if (Integer.valueOf(1).equals(intValue(customer, "isInPool")))
        {
            return "\u5ba2\u6237\u5f53\u524d\u5728\u516c\u6d77\u6c60\uff0c\u5173\u952e\u4e0d\u662f\u7acb\u5373\u8054\u7cfb\uff0c\u800c\u662f\u5148\u786e\u8ba4\u662f\u5426\u53ef\u8ba4\u9886\u6216\u5df2\u5206\u914d\u7ed9\u5f53\u524d\u9500\u552e\u3002";
        }
        String enhanced = textValue(enhancement, "keyJudgment", null);
        if (!isBlank(enhanced))
        {
            return enhanced;
        }
        if (isHighRisk(customerAi))
        {
            return "\u7cfb\u7edf\u6807\u8bb0\u8be5\u5ba2\u6237AI\u98ce\u9669\u8f83\u9ad8\uff0c\u4eca\u5929\u7684\u91cd\u70b9\u662f\u5148\u590d\u6838\u98ce\u9669\u539f\u56e0\uff0c\u518d\u7528\u4f4e\u538b\u65b9\u5f0f\u505a\u6709\u6548\u590d\u8054\u3002";
        }
        if (latestAudio != null && !isBlank(textValue(latestAudio, "summary", null)))
        {
            return "\u6700\u8fd1\u901a\u8bdd\u5df2\u7559\u4e0b\u6709\u6548\u4fe1\u53f7\uff0c\u4eca\u5929\u5e94\u56f4\u7ed5\u901a\u8bdd\u91cc\u7684\u627f\u8bfa\u3001\u7591\u95ee\u6216\u4e0b\u4e00\u6b65\u7ee7\u7eed\u63a8\u8fdb\u3002";
        }
        if (latestFollow == null)
        {
            return "\u7cfb\u7edf\u6682\u672a\u67e5\u5230\u6700\u8fd1\u8ddf\u8fdb\u8bb0\u5f55\uff0c\u9700\u5148\u5efa\u7acb\u9996\u6b21\u6709\u6548\u6c9f\u901a\u548c\u5ba2\u6237\u80cc\u666f\u3002";
        }
        return "\u5ba2\u6237\u5df2\u6709\u8ddf\u8fdb\u8bb0\u5f55\uff0c\u4eca\u5929\u5e94\u5ef6\u7eed\u6700\u8fd1\u4e00\u6b21\u6c9f\u901a\uff0c\u628a\u4e0b\u4e00\u6b65\u52a8\u4f5c\u843d\u5230\u7535\u8bdd\u3001\u5fae\u4fe1\u6216\u7ea6\u8bbf\u4e2d\u3002";
    }

    private String buildCustomerRiskSummary(JSONObject customer, JSONObject customerAi, JSONObject latestFollow)
    {
        List<String> risks = new ArrayList<>();
        if (Integer.valueOf(2).equals(intValue(customer, "customerStatus")))
        {
            addIfPresentUnique(risks, "\u5ba2\u6237\u5df2\u6210\u4ea4\uff0c\u4e0d\u5efa\u8bae\u7ee7\u7eed\u4f7f\u7528\u62d3\u5c55\u578b\u903c\u5355\u8bdd\u672f");
        }
        if (Integer.valueOf(1).equals(intValue(customer, "isInPool")))
        {
            addIfPresentUnique(risks, "\u516c\u6d77\u5ba2\u6237\u89e6\u8fbe\u524d\u9700\u786e\u8ba4\u8ba4\u9886\u6216\u5206\u914d\u6743\u9650");
        }
        if (isHighRisk(customerAi))
        {
            addIfPresentUnique(risks, "\u7cfb\u7edf\u6807\u8bb0\u4e3a\u9ad8\u98ce\u9669\uff0c\u9700\u5148\u6838\u5bf9AI\u98ce\u9669\u539f\u56e0\u548c\u6700\u8fd1\u4e00\u6b21\u6c9f\u901a");
        }
        if (latestFollow == null)
        {
            addIfPresentUnique(risks, "\u7f3a\u5c11\u6700\u8fd1\u8ddf\u8fdb\u8bb0\u5f55\uff0c\u5bb9\u6613\u51fa\u73b0\u8bdd\u672f\u4e0e\u5ba2\u6237\u5b9e\u9645\u9700\u6c42\u4e0d\u5339\u914d");
        }
        if (risks.isEmpty())
        {
            addIfPresentUnique(risks, "\u7cfb\u7edf\u6682\u672a\u63d0\u4f9b\u660e\u786e\u98ce\u9669\uff0c\u4ecd\u9700\u6838\u5bf9\u8054\u7cfb\u65b9\u5f0f\u548c\u6700\u8fd1\u8ddf\u8fdb\u8bb0\u5f55");
        }
        return String.join("\uff1b", risks);
    }

    private String buildCustomerNextAction(JSONObject customer, JSONObject customerAi, JSONObject latestFollow, JSONObject enhancement)
    {
        if (Integer.valueOf(2).equals(intValue(customer, "customerStatus")))
        {
            return "\u4eca\u5929\u4f18\u5148\u505a\u4ea4\u4ed8\u6216\u6ee1\u610f\u5ea6\u56de\u8bbf\uff0c\u786e\u8ba4\u662f\u5426\u6709\u590d\u8d2d\u3001\u589e\u8d2d\u6216\u8f6c\u4ecb\u673a\u4f1a\u3002";
        }
        if (Integer.valueOf(1).equals(intValue(customer, "isInPool")))
        {
            return "\u5148\u786e\u8ba4\u516c\u6d77\u8ba4\u9886\u6216\u5206\u914d\u6743\u9650\uff0c\u518d\u5b89\u6392\u5f53\u65e5\u89e6\u8fbe\uff0c\u907f\u514d\u8d8a\u6743\u8054\u7cfb\u3002";
        }
        String enhanced = textValue(enhancement, "todayAction", null);
        if (!isBlank(enhanced))
        {
            return enhanced;
        }
        return buildCustomerNextAction(customer, customerAi, latestFollow);
    }

    private String buildCustomerSuggestedScript(JSONObject customer, JSONObject customerAi, JSONObject latestFollow,
            JSONObject latestAudio, JSONObject enhancement)
    {
        String customerName = textValue(customer, "customerName", "\u60a8");
        if (Integer.valueOf(2).equals(intValue(customer, "customerStatus")))
        {
            return customerName + "\uff0c\u60a8\u597d\uff0c\u6211\u60f3\u56de\u8bbf\u4e00\u4e0b\u76ee\u524d\u4f7f\u7528/\u4ea4\u4ed8\u60c5\u51b5\uff0c\u770b\u770b\u8fd8\u6709\u6ca1\u6709\u9700\u8981\u6211\u4eec\u914d\u5408\u4f18\u5316\u7684\u5730\u65b9\uff0c\u4e5f\u987a\u4fbf\u786e\u8ba4\u540e\u7eed\u662f\u5426\u6709\u65b0\u7684\u573a\u5730\u6216\u670d\u52a1\u9700\u6c42\u3002";
        }
        if (Integer.valueOf(1).equals(intValue(customer, "isInPool")))
        {
            return "\u5185\u90e8\u5904\u7406\u5efa\u8bae\uff1a\u5148\u5728CRM\u786e\u8ba4\u5ba2\u6237\u662f\u5426\u53ef\u8ba4\u9886\u6216\u5df2\u5206\u914d\uff1b\u6743\u9650\u786e\u8ba4\u540e\uff0c\u518d\u7528\u4f4e\u538b\u590d\u8054\u8bdd\u672f\u8054\u7cfb\u5ba2\u6237\u3002";
        }
        if (!isHighRisk(customerAi))
        {
            String enhanced = textValue(enhancement, "suggestedScript", null);
            if (!isBlank(enhanced))
            {
                return enhanced;
            }
        }
        if (isHighRisk(customerAi))
        {
            return customerName + "\uff0c\u60a8\u597d\uff0c\u6211\u8fd9\u8fb9\u770b\u5230\u4e4b\u524d\u6709\u8fc7\u6c9f\u901a\u8bb0\u5f55\uff0c\u4eca\u5929\u5148\u4e0d\u6253\u6270\u60a8\u505a\u51b3\u5b9a\uff0c\u4e3b\u8981\u662f\u60f3\u786e\u8ba4\u4e00\u4e0b\u76ee\u524d\u9700\u6c42\u662f\u5426\u8fd8\u5728\uff0c\u54ea\u4e9b\u70b9\u9700\u8981\u6211\u8fd9\u8fb9\u91cd\u65b0\u68b3\u7406\u3002";
        }
        if (latestFollow == null)
        {
            return customerName + "\uff0c\u60a8\u597d\uff0c\u6211\u662fXX\u516c\u53f8\u7684\u9500\u552e\u3002\u770b\u5230\u60a8\u4e4b\u524d\u6709\u54a8\u8be2\u6216\u7559\u8d44\u8bb0\u5f55\uff0c\u60f3\u5148\u548c\u60a8\u786e\u8ba4\u4e00\u4e0b\u76ee\u524d\u662f\u5426\u8fd8\u6709\u9009\u5740/\u5165\u9a7b\u65b9\u9762\u7684\u9700\u6c42\u3002";
        }
        if (latestAudio != null && !isBlank(textValue(latestAudio, "summary", null)))
        {
            return customerName + "\uff0c\u60a8\u597d\uff0c\u6211\u6839\u636e\u4e0a\u6b21\u901a\u8bdd\u91cc\u63d0\u5230\u7684\u4fe1\u606f\u505a\u4e86\u4e00\u4e0b\u68b3\u7406\uff0c\u60f3\u548c\u60a8\u786e\u8ba4\u4e00\u4e0b\u5185\u90e8\u8bc4\u4f30\u8fdb\u5c55\uff0c\u770b\u770b\u4eca\u5929\u662f\u5426\u53ef\u4ee5\u628a\u4e0b\u4e00\u6b65\u5b9a\u4e0b\u6765\u3002";
        }
        return customerName + "\uff0c\u60a8\u597d\uff0c\u6211\u60f3\u5ef6\u7eed\u4e0a\u6b21\u6c9f\u901a\u7684\u9700\u6c42\uff0c\u548c\u60a8\u786e\u8ba4\u4e00\u4e0b\u76ee\u524d\u8fdb\u5ea6\u548c\u4e0b\u4e00\u6b65\u5b89\u6392\uff0c\u65b9\u4fbf\u6211\u8fd9\u8fb9\u7ed9\u60a8\u5339\u914d\u66f4\u51c6\u786e\u7684\u65b9\u6848\u3002";
    }

    private String buildCustomerManualCheckSummary(JSONObject customer, JSONObject customerAi, JSONObject latestFollow, JSONObject enhancement)
    {
        List<String> items = new ArrayList<>();
        if (Integer.valueOf(1).equals(intValue(customer, "isInPool")))
        {
            addIfPresentUnique(items, "\u516c\u6d77\u8ba4\u9886\u6216\u5206\u914d\u6743\u9650");
        }
        if (Integer.valueOf(2).equals(intValue(customer, "customerStatus")))
        {
            addIfPresentUnique(items, "\u5ba2\u6237\u6210\u4ea4\u540e\u7684\u4ea4\u4ed8\u72b6\u6001\u3001\u6ee1\u610f\u5ea6\u548c\u590d\u8d2d\u673a\u4f1a");
        }
        if (isHighRisk(customerAi))
        {
            addIfPresentUnique(items, "AI\u98ce\u9669\u539f\u56e0\u548c\u6700\u8fd1\u4e00\u6b21\u5ba2\u6237\u8868\u6001");
        }
        if (latestFollow == null)
        {
            addIfPresentUnique(items, "\u8054\u7cfb\u65b9\u5f0f\u3001\u5ba2\u6237\u80cc\u666f\u548c\u9996\u6b21\u6709\u6548\u8ddf\u8fdb\u8bb0\u5f55");
        }
        addIfPresentUnique(items, "\u6700\u8fd1\u8ddf\u8fdb\u8bb0\u5f55\u548c\u5ba2\u6237\u771f\u5b9e\u9700\u6c42\u662f\u5426\u4e00\u81f4");
        JSONArray enhancedItems = enhancement == null ? null : enhancement.getJSONArray("manualCheckItems");
        if (enhancedItems != null)
        {
            for (int i = 0; i < enhancedItems.size() && items.size() < 5; i++)
            {
                addIfPresentUnique(items, enhancedItems.getString(i));
            }
        }
        return String.join("\uff1b", items);
    }

    private void appendContextLine(StringBuilder builder, String title, String content)
    {
        builder.append(title).append("\uff1a").append(isBlank(content) ? "\u7cfb\u7edf\u6682\u672a\u63d0\u4f9b" : sanitizeAnswerText(content)).append("\n");
    }

    private String buildLatestFollowSummary(JSONObject latestFollow, int count)
    {
        if (latestFollow == null)
        {
            return "\u6682\u672a\u67e5\u5230\u6700\u8fd1\u8ddf\u8fdb\u8bb0\u5f55";
        }
        List<String> parts = new ArrayList<>();
        addIfPresentUnique(parts, "\u5171" + count + "\u6761");
        addIfPresentUnique(parts, textValue(latestFollow, "followTime", null) == null ? null : "\u6700\u8fd1\u65f6\u95f4" + shortDateText(textValue(latestFollow, "followTime", "")));
        addIfPresentUnique(parts, textValue(latestFollow, "followType", null) == null ? null : "\u65b9\u5f0f" + followTypeLabel(textValue(latestFollow, "followType", "")));
        addIfPresentUnique(parts, textValue(latestFollow, "followContent", null));
        addIfPresentUnique(parts, textValue(latestFollow, "customerSituation", null));
        return String.join("\uff1b", parts);
    }

    private String buildLatestAudioSummary(JSONObject latestAudio, int count)
    {
        if (latestAudio == null)
        {
            return "\u6682\u672a\u67e5\u5230\u901a\u8bdd\u6458\u8981";
        }
        List<String> parts = new ArrayList<>();
        addIfPresentUnique(parts, "\u5171" + count + "\u6761");
        addIfPresentUnique(parts, textValue(latestAudio, "createTime", null) == null ? null : "\u6700\u8fd1\u65f6\u95f4" + shortDateText(textValue(latestAudio, "createTime", "")));
        addIfPresentUnique(parts, textValue(latestAudio, "summary", null));
        addIfPresentUnique(parts, textValue(latestAudio, "aiAnalysis", null));
        return String.join("\uff1b", parts);
    }

    private String buildCustomerNextAction(JSONObject customer, JSONObject customerAi, JSONObject latestFollow)
    {
        if (Integer.valueOf(1).equals(intValue(customer, "isInPool")))
        {
            return "\u5148\u786e\u8ba4\u516c\u6d77\u8ba4\u9886\u6216\u5206\u914d\u6743\u9650\uff0c\u518d\u5b89\u6392\u5f53\u65e5\u89e6\u8fbe\uff0c\u907f\u514d\u8d8a\u6743\u8054\u7cfb\u3002";
        }
        if ("high".equals(textValue(customerAi, "riskLevel", null)))
        {
            return "\u4eca\u5929\u5148\u590d\u6838AI\u98ce\u9669\u539f\u56e0\u548c\u6700\u8fd1\u8ddf\u8fdb\u5185\u5bb9\uff0c\u7528\u4f4e\u538b\u8bdd\u672f\u505a\u4e00\u6b21\u6709\u6548\u590d\u8054\u3002";
        }
        if (latestFollow == null)
        {
            return "\u5148\u8865\u5168\u5ba2\u6237\u80cc\u666f\u548c\u8054\u7cfb\u4fe1\u606f\uff0c\u518d\u5b89\u6392\u9996\u6b21\u89e6\u8fbe\u5e76\u5199\u5165\u8ddf\u8fdb\u8bb0\u5f55\u3002";
        }
        return "\u57fa\u4e8e\u6700\u8fd1\u8ddf\u8fdb\u8bb0\u5f55\u7ee7\u7eed\u63a8\u8fdb\uff0c\u4eca\u5929\u660e\u786e\u4e00\u4e2a\u53ef\u843d\u5730\u7684\u4e0b\u4e00\u6b65\uff08\u7535\u8bdd\u3001\u5fae\u4fe1\u6216\u7ea6\u8bbf\uff09\u3002";
    }

    private SalesFollowDraftResponse generateAudioDraft(AgentConversation conversation, SalesAgentChatRequest request, String message)
    {
        SalesAudioFollowDraftRequest audioRequest = new SalesAudioFollowDraftRequest();
        audioRequest.setConversationId(conversation.getId());
        audioRequest.setCustomerId(request == null ? null : request.getCustomerId());
        audioRequest.setAudioRecordId(request == null ? null : request.getAudioRecordId());
        audioRequest.setUserRequirement(message);
        return salesAudioFollowDraftService.generateAudioDraft(audioRequest);
    }

    private String buildDraftToolAnswer(SalesFollowDraftResponse draft)
    {
        if (draft == null || !draft.isSuccess())
        {
            return draft == null ? "草稿生成失败，请稍后重试。" : draft.getErrorMessage();
        }
        StringBuilder builder = new StringBuilder();
        builder.append("已生成一份待人工确认的跟进草稿，未写入正式跟进记录。\n\n");
        appendSection(builder, "跟进内容", draft.getDraftContent());
        appendSection(builder, "客户情况", draft.getCustomerSituation());
        appendSection(builder, "跟进方式", draft.getFollowType());
        appendSection(builder, "下一步计划", draft.getNextPlan());
        appendSection(builder, "下次跟进", draft.getNextFollowTimeText());
        appendSection(builder, "建议话术", draft.getSuggestedScript());
        if (draft.getRisks() != null && !draft.getRisks().isEmpty())
        {
            appendSection(builder, "需人工核对", String.join("；", draft.getRisks()));
        }
        return builder.toString().trim();
    }

    private void appendSection(StringBuilder builder, String title, String content)
    {
        String value = sanitizeAnswerText(content);
        if (isBlank(value))
        {
            return;
        }
        builder.append(title).append("：").append(value).append("\n\n");
    }

    private String detectIntent(String message, Long customerId)
    {
        String text = message == null ? "" : message.toLowerCase();
        if (isBatchPriorityTodoIntent(text))
        {
            return "batch_priority_todo";
        }
        if (isTodayPriorityIntent(text))
        {
            return "today_priority";
        }
        if (isCustomerOverviewIntent(text) || isRiskOrFocusListIntent(text))
        {
            return "customer_overview";
        }
        if (isFollowDraftIntent(text))
        {
            return "follow_draft";
        }
        if (customerId != null && containsAny(text, "\u5ba2\u6237\u60c5\u51b5", "\u6700\u8fd1\u8ddf\u8fdb", "\u5386\u53f2\u8ddf\u8fdb", "\u901a\u8bdd\u6458\u8981", "\u5ba2\u6237\u753b\u50cf", "\u5ba2\u6237\u8d44\u6599",
                "\u5206\u6790", "\u8fd9\u4e2a\u5ba2\u6237", "\u8ddf\u8fdb\u5efa\u8bae", "\u600e\u4e48\u8ddf\u8fdb", "\u8be5\u600e\u4e48\u8ddf", "\u98ce\u9669", "\u610f\u5411", "\u4f18\u5148\u7ea7", "\u4e0b\u4e00\u6b65", "\u8bdd\u672f", "\u5f00\u573a\u767d"))
        {
            return "customer_context";
        }
        return "chat";
    }

    private String resolveIntent(SalesAgentChatRequest request, String message)
    {
        Long customerId = request == null ? null : request.getCustomerId();
        String deterministic = detectIntent(message, customerId);
        if (!"chat".equals(deterministic))
        {
            return deterministic;
        }
        if (isGeneralSalesAdviceIntent(message, customerId))
        {
            return "chat";
        }
        String routed = tryRouteIntentWithLlm(request, message);
        return isSupportedIntent(routed) ? routed : deterministic;
    }

    private String tryRouteIntentWithLlm(SalesAgentChatRequest request, String message)
    {
        if (agentLlmGateway == null || isBlank(message))
        {
            return null;
        }
        try
        {
            AgentLlmRequest routeRequest = new AgentLlmRequest();
            routeRequest.setScenario("sales_agent_intent_router");
            routeRequest.setSystemPrompt(buildIntentRouterSystemPrompt());
            routeRequest.setUserPrompt(buildIntentRouterUserPrompt(request, message));
            routeRequest.setJsonMode(true);
            routeRequest.setTemperature(0D);
            routeRequest.setMaxTokens(260);
            routeRequest.setThinkingMode("disabled");
            AgentLlmResponse routeResponse = agentLlmGateway.chat(routeRequest);
            if (routeResponse == null || !routeResponse.isSuccess() || routeResponse.getJsonContent() == null)
            {
                return null;
            }
            JSONObject json = routeResponse.getJsonContent();
            String intent = sanitizeAnswerText(json.getString("intent"));
            double confidence = doubleValue(json, "confidence", 0D);
            if (confidence < 0.55D || !isSupportedIntent(intent))
            {
                return null;
            }
            String customerName = sanitizeAnswerText(json.getString("customerName"));
            if (request != null && request.getCustomerId() == null && !isBlank(customerName))
            {
                applyCustomerCandidate(request, customerName);
            }
            if (("customer_context".equals(intent) || "follow_draft".equals(intent)) && (request == null || request.getCustomerId() == null))
            {
                return "chat";
            }
            if (!isRoutedIntentAllowed(intent, request, message))
            {
                return "chat";
            }
            return intent;
        }
        catch (Exception ignored)
        {
            return null;
        }
    }

    private String buildIntentRouterSystemPrompt()
    {
        return "你是起初小云的意图路由器，只做分类，不回答业务问题。"
                + "必须输出严格JSON：{\"intent\":\"...\",\"confidence\":0.0,\"customerName\":\"\"}。"
                + "intent只能是customer_overview、today_priority、customer_context、follow_draft、batch_priority_todo、chat。"
                + "customer_overview表示用户明确想看客户有哪些、客户盘点、客户分类、重点关注客户。"
                + "today_priority表示用户明确问今天优先跟进谁、跟进排序、推荐客户。"
                + "customer_context表示用户围绕某个具体客户问分析、风险、下一步、话术、怎么跟。"
                + "follow_draft表示用户明确要生成跟进草稿或跟进记录草稿。"
                + "batch_priority_todo表示用户要求把重点客户、今日优先客户、这些客户创建待办、安排任务、加入待办。"
                + "chat表示普通知识、闲聊、解释概念、写一般文案、销售方法咨询，或者意图不确定。"
                + "没有选中具体客户、也没有明确客户名时，像“客户意向度不高怎么办”“客户不感兴趣怎么聊”“预算犹豫怎么处理”这类销售方法咨询必须归为chat。"
                + "不要因为出现客户、意向、跟进等词就归为customer_overview或today_priority；只有明确索要客户列表、客户排序、重点客户或推荐客户时才选择列表类意图。"
                + "不要输出解释，不要输出Markdown。";
    }

    private boolean isRoutedIntentAllowed(String intent, SalesAgentChatRequest request, String message)
    {
        if ("chat".equals(intent))
        {
            return true;
        }
        String text = message == null ? "" : message.toLowerCase();
        if ("batch_priority_todo".equals(intent))
        {
            return isBatchPriorityTodoIntent(text);
        }
        if ("today_priority".equals(intent))
        {
            return isTodayPriorityIntent(text);
        }
        if ("customer_overview".equals(intent))
        {
            return isCustomerOverviewIntent(text) || isRiskOrFocusListIntent(text);
        }
        if ("customer_context".equals(intent))
        {
            return request != null && request.getCustomerId() != null;
        }
        if ("follow_draft".equals(intent))
        {
            return request != null && request.getCustomerId() != null && isFollowDraftIntent(text);
        }
        return false;
    }

    private String buildIntentRouterUserPrompt(SalesAgentChatRequest request, String message)
    {
        JSONObject payload = new JSONObject();
        payload.put("message", message);
        payload.put("hasSelectedCustomer", request != null && request.getCustomerId() != null);
        payload.put("customerId", request == null ? null : request.getCustomerId());
        payload.put("scenario", request == null ? null : request.getScenario());
        return payload.toJSONString();
    }

    private boolean isSupportedIntent(String intent)
    {
        return "customer_overview".equals(intent)
            || "today_priority".equals(intent)
            || "customer_context".equals(intent)
            || "follow_draft".equals(intent)
            || "batch_priority_todo".equals(intent)
            || "chat".equals(intent);
    }

    private boolean isBatchPriorityTodoIntent(String text)
    {
        if (isBlank(text))
        {
            return false;
        }
        boolean asksTodo = containsAny(text, "\u521b\u5efa\u5f85\u529e", "\u5efa\u5f85\u529e", "\u52a0\u5f85\u529e", "\u751f\u6210\u5f85\u529e", "\u5b89\u6392\u5f85\u529e",
                "\u521b\u5efa\u4efb\u52a1", "\u5efa\u4efb\u52a1", "\u5b89\u6392\u4efb\u52a1", "\u52a0\u5165\u4efb\u52a1", "\u5b89\u6392\u8ddf\u8fdb");
        boolean asksPriorityScope = containsAny(text, "\u91cd\u70b9\u5ba2\u6237", "\u91cd\u70b9\u5173\u6ce8", "\u4eca\u65e5\u4f18\u5148", "\u4eca\u5929\u4f18\u5148",
                "\u4f18\u5148\u5ba2\u6237", "\u63a8\u8350\u5ba2\u6237", "\u8fd9\u4e9b\u5ba2\u6237", "\u524d\u51e0\u4e2a\u5ba2\u6237", "\u9700\u8981\u5173\u6ce8\u7684\u5ba2\u6237");
        return asksTodo && asksPriorityScope;
    }

    private boolean isTodayPriorityIntent(String text)
    {
        if (isBlank(text))
        {
            return false;
        }
        if (isGeneralSalesAdviceIntent(text, null))
        {
            return false;
        }
        if (isToolMethodQuestion(text))
        {
            return false;
        }
        if (containsAny(text, "\u4eca\u5929\u8be5\u8ddf\u8fdb\u8c01", "\u4eca\u5929\u5e94\u8be5\u8ddf\u8fdb\u8c01", "\u4eca\u5929\u8981\u8ddf\u8fdb\u8c01",
                "\u4eca\u5929\u9700\u8981\u8ddf\u8fdb\u8c01", "\u4eca\u5929\u8ddf\u8fdb\u8c01", "\u4eca\u5929\u5e94\u8be5\u8ddf\u8fdb\u54ea\u4e9b\u5ba2\u6237",
                "\u4eca\u5929\u8981\u8ddf\u8fdb\u54ea\u4e9b\u5ba2\u6237", "\u4eca\u5929\u9700\u8981\u8ddf\u8fdb\u54ea\u4e9b\u5ba2\u6237", "\u4eca\u5929\u8ddf\u8fdb\u54ea\u4e9b\u5ba2\u6237",
                "\u4eca\u65e5\u5e94\u8be5\u8ddf\u8fdb\u54ea\u4e9b\u5ba2\u6237", "\u4eca\u65e5\u8ddf\u8fdb\u54ea\u4e9b\u5ba2\u6237", "\u4eca\u65e5\u4f18\u5148", "\u4eca\u5929\u4f18\u5148",
                "\u8be5\u5148\u8ddf\u8c01", "\u5148\u8ddf\u8c01", "\u5148\u8054\u7cfb\u8c01", "\u5148\u63a8\u8fdb\u8c01", "\u63a8\u8350\u5ba2\u6237", "\u63a8\u8350\u51e0\u4e2a\u5ba2\u6237",
                "\u5ba2\u6237\u6392\u540d", "\u5ba2\u6237\u6392\u5e8f", "\u8ddf\u8fdb\u6392\u5e8f", "\u8ddf\u8fdb\u6392\u540d", "\u4f18\u5148\u7ea7\u6392\u5e8f", "\u4f18\u5148\u7ea7\u6392\u540d",
                "\u6240\u6709\u5ba2\u6237\u4f18\u5148", "\u5168\u90e8\u5ba2\u6237\u4f18\u5148", "top n", "top\u5ba2\u6237"))
        {
            return true;
        }
        boolean asksTarget = containsAny(text, "\u8c01", "\u54ea\u4e9b", "\u54ea\u51e0\u4e2a", "\u54ea\u4e2a", "\u540d\u5355", "\u5217\u8868",
                "\u6392\u5e8f", "\u6392\u540d", "\u63a8\u8350", "top");
        boolean priorityScope = containsAny(text, "\u4f18\u5148\u8ddf\u8fdb", "\u4f18\u5148\u5904\u7406", "\u4f18\u5148\u770b",
                "\u4f18\u5148\u5ba2\u6237", "\u8ddf\u8fdb\u4f18\u5148\u7ea7", "\u5148\u8ddf", "\u5148\u8054\u7cfb", "\u5148\u63a8\u8fdb");
        boolean customerScope = containsAny(text, "\u5ba2\u6237", "\u5355\u5b50", "\u5546\u673a", "\u7ebf\u7d22");
        return asksTarget && priorityScope && customerScope;
    }

    private boolean isToolMethodQuestion(String text)
    {
        if (isBlank(text))
        {
            return false;
        }
        boolean methodSignal = containsAny(text, "\u600e\u4e48\u5224\u65ad", "\u5982\u4f55\u5224\u65ad", "\u5224\u65ad\u6807\u51c6", "\u5224\u65ad\u903b\u8f91",
                "\u600e\u4e48\u7b97", "\u5982\u4f55\u7b97", "\u600e\u4e48\u6392", "\u5982\u4f55\u6392", "\u6392\u5e8f\u89c4\u5219", "\u6392\u540d\u89c4\u5219",
                "\u600e\u4e48\u5206", "\u5982\u4f55\u5206", "\u5206\u5c42\u6807\u51c6", "\u8bc4\u5206\u89c4\u5219", "\u8bc4\u5206\u6807\u51c6");
        boolean dataActionSignal = containsAny(text, "\u54ea\u4e9b", "\u54ea\u51e0\u4e2a", "\u8c01", "\u540d\u5355", "\u5217\u8868",
                "\u5e2e\u6211\u6392", "\u7ed9\u6211\u6392", "\u6392\u4e00\u4e0b", "\u67e5\u4e00\u4e0b", "\u770b\u4e00\u4e0b", "\u63a8\u8350");
        return methodSignal && !dataActionSignal;
    }

    private boolean isFollowDraftIntent(String text)
    {
        if (isBlank(text))
        {
            return false;
        }
        return containsAny(text, "\u8ddf\u8fdb\u8349\u7a3f", "\u751f\u6210\u8349\u7a3f", "\u5199\u8ddf\u8fdb",
                "\u8ddf\u8fdb\u8bb0\u5f55\u8349\u7a3f", "\u751f\u6210\u8ddf\u8fdb\u8bb0\u5f55", "\u5199\u4e00\u6761\u8ddf\u8fdb\u8bb0\u5f55");
    }

    private boolean isGeneralSalesAdviceIntent(String message, Long customerId)
    {
        if (customerId != null || isBlank(message))
        {
            return false;
        }
        String text = message.toLowerCase();
        if (isBatchPriorityTodoIntent(text) || isCustomerOverviewIntent(text))
        {
            return false;
        }
        boolean asksHowToHandle = containsAny(text, "怎么办", "怎么处理", "如何处理", "怎么应对", "如何应对",
                "怎么跟", "怎么聊", "怎么推进", "怎么转化", "怎么判断", "如何判断", "怎么提高", "如何提高",
                "怎么提升", "如何提升", "话术", "策略", "方法", "建议", "异议处理", "判断标准");
        boolean lowIntentOrObjection = containsAny(text, "意向度不高", "意向不高", "低意向", "没意向", "没有意向",
                "不感兴趣", "兴趣不大", "没兴趣", "预算不足", "预算不够", "嫌贵", "价格高", "不回复",
                "犹豫", "观望", "抗拒", "推脱", "拖着", "再看看", "没需求", "需求不明确", "流失风险",
                "客户风险", "优先级", "客户分层", "客户评分");
        boolean genericCustomerQuestion = containsAny(text, "客户", "对方", "意向", "需求", "预算", "异议");
        boolean asksForSpecificList = containsAny(text, "哪些客户", "哪个客户", "客户有哪些", "有哪些客户",
                "客户列表", "客户排名", "推荐客户", "优先客户", "重点客户", "重点关注");
        return asksHowToHandle && genericCustomerQuestion && !asksForSpecificList
                && (lowIntentOrObjection || containsAny(text, "怎么跟进客户", "如何跟进客户", "跟进客户"));
    }

    private void applyCustomerCandidate(SalesAgentChatRequest request, String customerName)
    {
        if (request == null || request.getCustomerId() != null || isBlank(customerName))
        {
            return;
        }
        try
        {
            List<Map<String, Object>> customers = salesAgentToolService.searchCustomers(customerName, 3);
            if (customers == null || customers.isEmpty())
            {
                return;
            }
            Object id = customers.get(0).get("id");
            if (id instanceof Number)
            {
                request.setCustomerId(((Number) id).longValue());
            }
            else if (id != null)
            {
                request.setCustomerId(Long.valueOf(String.valueOf(id)));
            }
        }
        catch (Exception ignored)
        {
        }
    }

    private boolean isCustomerOverviewIntent(String text)
    {
        if (isBlank(text))
        {
            return false;
        }
        boolean asksCustomerScope = containsAny(text, "\u5ba2\u6237\u6709\u54ea\u4e9b", "\u6709\u54ea\u4e9b\u5ba2\u6237", "\u54ea\u4e9b\u5ba2\u6237", "\u5ba2\u6237\u5217\u8868",
                "\u5f53\u524d\u5ba2\u6237", "\u73b0\u5728\u5ba2\u6237", "\u624b\u4e0a\u5ba2\u6237", "\u6211\u7684\u5ba2\u6237", "\u6240\u6709\u5ba2\u6237", "\u5168\u90e8\u5ba2\u6237",
                "\u5ba2\u6237\u6982\u89c8", "\u5ba2\u6237\u76d8\u70b9", "\u5ba2\u6237\u60c5\u51b5");
        boolean asksFocus = containsAny(text, "\u91cd\u70b9\u5173\u6ce8", "\u91cd\u70b9\u5ba2\u6237", "\u9700\u8981\u5173\u6ce8", "\u9700\u5173\u6ce8", "\u5173\u6ce8\u8c01",
                "\u5173\u6ce8\u54ea\u4e9b", "\u4f18\u5148\u5904\u7406", "\u4f18\u5148\u770b", "\u5148\u770b\u8c01", "\u5148\u5904\u7406\u8c01", "\u8981\u7d27\u7684\u5ba2\u6237");
        if (asksCustomerScope && asksFocus)
        {
            return true;
        }
        return asksCustomerScope && containsAny(text, "\u73b0\u5728", "\u76ee\u524d", "\u5f53\u524d", "\u4eca\u5929", "\u8fd1\u671f", "\u624b\u4e0a", "\u6211\u7684", "\u6709\u54ea\u4e9b", "\u5217\u8868", "\u6982\u89c8", "\u76d8\u70b9");
    }

    private boolean isRiskOrFocusListIntent(String text)
    {
        if (isBlank(text))
        {
            return false;
        }
        if (isGeneralSalesAdviceIntent(text, null))
        {
            return false;
        }
        boolean asksList = containsAny(text, "\u54ea\u4e9b", "\u54ea\u51e0\u4e2a", "\u54ea\u4e2a", "\u8c01", "\u540d\u5355", "\u5217\u8868",
                "\u627e\u51fa", "\u6311\u51fa", "\u7b5b\u51fa", "\u770b\u4e00\u4e0b", "\u76ef\u4e00\u4e0b");
        boolean targetScope = containsAny(text, "\u5ba2\u6237", "\u5355\u5b50", "\u5546\u673a", "\u7ebf\u7d22", "\u9700\u8981\u5173\u6ce8", "\u91cd\u70b9\u5173\u6ce8");
        boolean riskOrFocus = containsAny(text, "\u4e0d\u7a33", "\u98ce\u9669\u9ad8", "\u9ad8\u98ce\u9669", "\u6d41\u5931\u98ce\u9669",
                "\u5feb\u6d41\u5931", "\u5f88\u4e45\u6ca1\u8ddf", "\u6c89\u9ed8", "\u91cd\u70b9\u5173\u6ce8", "\u91cd\u70b9\u76ef",
                "\u5148\u76ef", "\u5148\u770b", "\u8981\u7d27", "\u7740\u6025", "\u4f18\u5148\u5904\u7406", "\u9700\u8981\u5173\u6ce8")
                || isLowIntentListQuestion(text);
        return asksList && targetScope && riskOrFocus;
    }

    private boolean isLowIntentListQuestion(String text)
    {
        if (isBlank(text))
        {
            return false;
        }
        boolean asksList = containsAny(text, "\u54ea\u4e9b", "\u54ea\u51e0\u4e2a", "\u54ea\u4e2a", "\u8c01", "\u540d\u5355", "\u5217\u8868",
                "\u627e\u51fa", "\u6311\u51fa", "\u7b5b\u51fa", "\u770b\u8d77\u6765", "\u770b\u4e00\u4e0b");
        boolean customerScope = containsAny(text, "\u5ba2\u6237", "\u5355\u5b50", "\u5546\u673a", "\u7ebf\u7d22");
        boolean lowIntentSignal = containsAny(text, "\u4e0d\u7b97\u6709\u610f\u5411", "\u8fd8\u4e0d\u7b97\u6709\u610f\u5411", "\u6ca1\u6709\u610f\u5411",
                "\u6ca1\u610f\u5411", "\u65e0\u610f\u5411", "\u4f4e\u610f\u5411", "\u610f\u5411\u4e0d\u9ad8", "\u610f\u5411\u5ea6\u4e0d\u9ad8",
                "\u610f\u5411\u5f31", "\u4e0d\u611f\u5174\u8da3", "\u5174\u8da3\u4e0d\u5927", "\u9700\u6c42\u4e0d\u660e\u786e");
        return asksList && customerScope && lowIntentSignal;
    }

    private int resolvePriorityRecommendationLimit(String message)
    {
        String text = message == null ? "" : message.toLowerCase();
        if (containsAny(text, "\u6240\u6709", "\u5168\u90e8", "\u5168\u91cf", "\u6574\u4f53", "\u60c5\u51b5", "\u6982\u89c8", "all", "overview"))
        {
            return 50;
        }
        Integer requested = extractFirstPositiveInteger(text);
        if (requested != null)
        {
            return Math.max(1, Math.min(50, requested));
        }
        return 10;
    }

    private Integer extractFirstPositiveInteger(String text)
    {
        if (isBlank(text))
        {
            return null;
        }
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("\\d+").matcher(text);
        if (!matcher.find())
        {
            return null;
        }
        try
        {
            int value = Integer.parseInt(matcher.group());
            return value > 0 ? value : null;
        }
        catch (Exception ignored)
        {
            return null;
        }
    }

    private String buildCustomerOverviewAnswer(List<Map<String, Object>> customers, List<?> priorityRows, int limit, String message)
    {
        int customerCount = customers == null ? 0 : customers.size();
        int priorityCount = priorityRows == null ? 0 : priorityRows.size();
        if (customerCount <= 0 && priorityCount <= 0)
        {
            return "\u6211\u5df2\u5c1d\u8bd5\u8bfb\u53d6\u5f53\u524d\u6743\u9650\u8303\u56f4\u5185\u7684\u5ba2\u6237\u548c\u91cd\u70b9\u5173\u6ce8\u6e05\u5355\uff0c\u4f46\u6682\u672a\u67e5\u5230\u53ef\u7528\u5ba2\u6237\u3002\u8bf7\u68c0\u67e5\u5ba2\u6237\u5f52\u5c5e\u3001\u516c\u6d77\u6743\u9650\u6216\u6570\u636e\u6743\u9650\u8bbe\u7f6e\u3002";
        }

        StringBuilder builder = new StringBuilder();
        builder.append("\u7ed3\u8bba\uff1a\u6211\u5df2\u6309\u4f60\u5f53\u524d\u6743\u9650\u8bfb\u53d6\u5ba2\u6237\u6570\u636e\u3002");
        if (customerCount > 0)
        {
            builder.append("\u76ee\u524d\u53ef\u89c1\u5ba2\u6237\u5148\u5c55\u793a").append(customerCount)
                    .append("\u4e2a\uff0c\u91cd\u70b9\u5173\u6ce8\u6e05\u5355\u5df2\u6309\u4ef7\u503c\u3001\u6c89\u9ed8\u5929\u6570\u3001\u98ce\u9669\u548c\u4e0b\u4e00\u6b65\u52a8\u4f5c\u91cd\u6392\u5e8f\u3002");
        }
        if (priorityCount > 0)
        {
            SalesPriorityRecommendation firstItem = firstPriorityRecommendation(priorityRows);
            builder.append("\u6700\u5efa\u8bae\u5148\u770b");
            if (firstItem != null)
            {
                builder.append("\u201c").append(displayCustomerName(firstItem)).append("\u201d");
            }
            else
            {
                builder.append("\u524d").append(Math.min(3, priorityCount)).append("\u4e2a\u91cd\u70b9\u5ba2\u6237");
            }
            builder.append("\u3002");
        }
        builder.append("\n\n");

        if (customerCount > 0)
        {
            appendCustomerOverviewStats(builder, customers);
            appendCustomerDataQualitySummary(builder, customers, priorityRows);
            builder.append("\n\u5ba2\u6237\u6982\u89c8\uff1a\n");
            int overviewCount = Math.min(8, customerCount);
            for (int i = 0; i < overviewCount; i++)
            {
                appendCustomerOverviewRow(builder, customers.get(i), i + 1);
            }
            if (customerCount > overviewCount)
            {
                builder.append("\u8fd8\u6709").append(customerCount - overviewCount).append("\u4e2a\u5ba2\u6237\u672a\u5728\u6b64\u5904\u5c55\u5f00\uff0c\u53ef\u4ee5\u7ee7\u7eed\u95ee\u201c\u628a\u5168\u90e8\u5ba2\u6237\u6309\u98ce\u9669\u5206\u7ec4\u201d\u3002\n");
            }
            builder.append("\n");
        }

        if (isLowIntentListQuestion(message))
        {
            appendLowIntentCustomerSummary(builder, priorityRows, customers);
        }

        if (priorityCount > 0)
        {
            builder.append("\u9700\u8981\u91cd\u70b9\u5173\u6ce8\uff1a\n");
            int summaryCount = Math.min(5, priorityCount);
            for (int i = 0; i < summaryCount; i++)
            {
                Object row = priorityRows.get(i);
                if (row instanceof SalesPriorityRecommendation)
                {
                    appendPriorityRecommendationSummary(builder, (SalesPriorityRecommendation) row, i + 1);
                }
            }
            builder.append("\u4e0b\u65b9\u63a8\u8350\u5361\u7247\u53ef\u76f4\u63a5\u9009\u5ba2\u6237\u3001\u751f\u6210\u8349\u7a3f\u6216\u521b\u5efa\u5f85\u529e\u3002");
        }
        else
        {
            builder.append("\u6682\u65f6\u6ca1\u6709\u751f\u6210\u91cd\u70b9\u5173\u6ce8\u5361\u7247\uff0c\u4f46\u5efa\u8bae\u5148\u68c0\u67e5\u672a\u6210\u4ea4\u3001\u516c\u6d77\u3001\u957f\u65f6\u95f4\u672a\u8ddf\u8fdb\u7684\u5ba2\u6237\u3002");
        }
        return builder.toString().trim();
    }

    private void appendCustomerOverviewStats(StringBuilder builder, List<Map<String, Object>> customers)
    {
        int openCount = 0;
        int closedCount = 0;
        int poolCount = 0;
        for (Map<String, Object> row : customers)
        {
            JSONObject customer = toJSONObject(row);
            if (Integer.valueOf(2).equals(intValue(customer, "customerStatus")))
            {
                closedCount++;
            }
            else
            {
                openCount++;
            }
            if (Integer.valueOf(1).equals(intValue(customer, "isInPool")))
            {
                poolCount++;
            }
        }
        builder.append("\u5ba2\u6237\u76d8\u70b9\uff1a\u672a\u6210\u4ea4/\u8ddf\u8fdb\u4e2d").append(openCount)
                .append("\u4e2a\uff0c\u5df2\u6210\u4ea4").append(closedCount)
                .append("\u4e2a\uff0c\u516c\u6d77\u6216\u9700\u6743\u9650\u786e\u8ba4").append(poolCount)
                .append("\u4e2a\u3002\n");
    }

    private void appendCustomerDataQualitySummary(StringBuilder builder, List<Map<String, Object>> customers, List<?> priorityRows)
    {
        int weakNameCount = 0;
        int missingIntentionCount = 0;
        int missingFollowCount = 0;
        int poolCount = 0;
        if (customers != null)
        {
            for (Map<String, Object> row : customers)
            {
                JSONObject customer = toJSONObject(row);
                String customerName = textValue(customer, "customerName", "");
                if (isWeakCustomerName(customerName))
                {
                    weakNameCount++;
                }
                if (isBlank(customer.getString("intention")))
                {
                    missingIntentionCount++;
                }
                if (isBlank(textValue(customer, "lastFollowTime", "")))
                {
                    missingFollowCount++;
                }
                if (Integer.valueOf(1).equals(intValue(customer, "isInPool")))
                {
                    poolCount++;
                }
            }
        }

        int missingAiCount = 0;
        List<String> recommendationMissing = new ArrayList<>();
        if (priorityRows != null)
        {
            for (Object row : priorityRows)
            {
                if (!(row instanceof SalesPriorityRecommendation))
                {
                    continue;
                }
                SalesPriorityRecommendation item = (SalesPriorityRecommendation) row;
                if (item.getAiScore() == null && isBlank(item.getAiLevel()))
                {
                    missingAiCount++;
                }
                addAllUnique(recommendationMissing, item.getMissingInfo(), 4);
            }
        }

        List<String> issues = new ArrayList<>();
        addCountIssue(issues, weakNameCount, "\u5ba2\u6237\u540d\u79f0\u8fc7\u77ed\u6216\u4e0d\u89c4\u8303");
        addCountIssue(issues, missingIntentionCount, "\u7f3a\u5c11\u610f\u5411\u5b57\u6bb5");
        addCountIssue(issues, missingFollowCount, "\u7f3a\u5c11\u6700\u8fd1\u8ddf\u8fdb\u65f6\u95f4");
        addCountIssue(issues, poolCount, "\u5904\u4e8e\u516c\u6d77\u6216\u9700\u786e\u8ba4\u6743\u9650");
        addCountIssue(issues, missingAiCount, "\u7f3a\u5c11AI\u753b\u50cf");
        addAllUnique(issues, recommendationMissing, 6);

        if (issues.isEmpty())
        {
            builder.append("\u6570\u636e\u8d28\u91cf\uff1a\u57fa\u7840\u5b57\u6bb5\u8f83\u5b8c\u6574\uff0c\u672c\u6b21\u5224\u65ad\u4e3b\u8981\u4f9d\u636e\u5ba2\u6237\u72b6\u6001\u3001\u610f\u5411\u3001\u8ddf\u8fdb\u65f6\u95f4\u3001\u516c\u6d77\u72b6\u6001\u548cAI\u753b\u50cf\u3002\n");
            return;
        }
        builder.append("\u6570\u636e\u8d28\u91cf\u63d0\u793a\uff1a")
                .append(String.join("\uff1b", issues))
                .append("\u3002\u8fd9\u4e0d\u4ee3\u8868Agent\u56de\u7b54\u8d28\u91cf\u4f4e\uff0c\u800c\u662f\u8868\u793a\u5f53\u524d\u5224\u65ad\u4f9d\u636e\u6709\u7f3a\u53e3\uff0c\u5efa\u8bae\u540c\u6b65\u8865\u9f50CRM\u5b57\u6bb5\u6216\u4eba\u5de5\u590d\u6838\u3002\n");
    }

    private void appendPriorityDataQualitySummary(StringBuilder builder, List<?> rows)
    {
        if (rows == null || rows.isEmpty())
        {
            return;
        }
        int missingAiCount = 0;
        int lowConfidenceCount = 0;
        List<String> missingInfo = new ArrayList<>();
        for (Object row : rows)
        {
            if (!(row instanceof SalesPriorityRecommendation))
            {
                continue;
            }
            SalesPriorityRecommendation item = (SalesPriorityRecommendation) row;
            if (item.getAiScore() == null && isBlank(item.getAiLevel()))
            {
                missingAiCount++;
            }
            if ("low".equalsIgnoreCase(item.getConfidenceLevel()))
            {
                lowConfidenceCount++;
            }
            addAllUnique(missingInfo, item.getMissingInfo(), 4);
        }
        List<String> issues = new ArrayList<>();
        addCountIssue(issues, missingAiCount, "\u7f3a\u5c11AI\u753b\u50cf");
        addCountIssue(issues, lowConfidenceCount, "\u4f9d\u636e\u4e0d\u8db3\u9700\u590d\u6838");
        addAllUnique(issues, missingInfo, 5);
        if (!issues.isEmpty())
        {
            builder.append("\u6570\u636e\u8d28\u91cf\u63d0\u793a\uff1a")
                    .append(String.join("\uff1b", issues))
                    .append("\u3002\u8bf7\u5148\u8865\u5145\u5173\u952e\u5ba2\u6237\u8d44\u6599\u6216\u6700\u8fd1\u8ddf\u8fdb\u8bb0\u5f55\uff0c\u518d\u7528\u8fd9\u4e9b\u5efa\u8bae\u505a\u5f3a\u6267\u884c\u5224\u65ad\u3002\n");
        }
    }

    private void addCountIssue(List<String> issues, int count, String label)
    {
        if (count > 0)
        {
            addIfPresentUnique(issues, count + "\u4e2a" + label);
        }
    }

    private boolean isWeakCustomerName(String customerName)
    {
        String text = customerName == null ? "" : customerName.trim();
        return text.length() <= 1 || text.matches("\\d+");
    }

    private void appendCustomerOverviewRow(StringBuilder builder, Map<String, Object> row, int index)
    {
        JSONObject customer = toJSONObject(row);
        List<String> parts = new ArrayList<>();
        addIfPresentUnique(parts, customerStatusLabel(intValue(customer, "customerStatus")));
        addIfPresentUnique(parts, textValue(customer, "intention", null));
        addIfPresentUnique(parts, Integer.valueOf(1).equals(intValue(customer, "isInPool")) ? "\u516c\u6d77\u6c60" : null);
        addIfPresentUnique(parts, textValue(customer, "lastFollowTime", null) == null ? null : "\u6700\u8fd1\u8ddf\u8fdb" + shortDateText(textValue(customer, "lastFollowTime", "")));
        addIfPresentUnique(parts, textValue(customer, "nextFollowTime", null) == null ? null : "\u4e0b\u6b21" + shortDateText(textValue(customer, "nextFollowTime", "")));
        builder.append(index).append(". ")
                .append(textValue(customer, "customerName", "\u672a\u547d\u540d\u5ba2\u6237"))
                .append(parts.isEmpty() ? "" : "\uff5c" + String.join("\uff5c", parts))
                .append("\n");
    }

    private void appendLowIntentCustomerSummary(StringBuilder builder, List<?> priorityRows, List<Map<String, Object>> customers)
    {
        List<String> lines = new ArrayList<>();
        if (priorityRows != null)
        {
            for (Object row : priorityRows)
            {
                if (row instanceof SalesPriorityRecommendation)
                {
                    SalesPriorityRecommendation item = (SalesPriorityRecommendation) row;
                    if (isLowIntentRecommendation(item))
                    {
                        lines.add(buildLowIntentRecommendationLine(item, lines.size() + 1));
                    }
                }
            }
        }
        if (lines.isEmpty() && customers != null)
        {
            for (Map<String, Object> row : customers)
            {
                JSONObject customer = toJSONObject(row);
                if (isLowIntentCustomer(customer))
                {
                    lines.add(buildLowIntentCustomerLine(customer, lines.size() + 1));
                }
            }
        }
        if (lines.isEmpty())
        {
            builder.append("看起来还不算有意向的客户：当前可见客户里暂未发现明显低意向信号，仍建议结合最近跟进记录人工复核。\n\n");
            return;
        }
        builder.append("看起来还不算有意向/需要先谨慎复核的客户：\n");
        for (String line : lines)
        {
            builder.append(line).append("\n");
        }
        builder.append("\n判断依据主要来自客户状态、意向字段、AI评分/风险、沉默天数和是否在公海池；没有把系统里不存在的信息当事实。\n\n");
    }

    private boolean isLowIntentRecommendation(SalesPriorityRecommendation item)
    {
        if (item == null)
        {
            return false;
        }
        if (Integer.valueOf(0).equals(item.getCustomerStatus()))
        {
            return true;
        }
        if (item.getAiScore() != null && item.getAiScore() <= 60)
        {
            return true;
        }
        if ("C".equalsIgnoreCase(item.getAiLevel()) || "D".equalsIgnoreCase(item.getAiLevel()))
        {
            return true;
        }
        if ("high".equalsIgnoreCase(item.getRiskLevel()))
        {
            return true;
        }
        Long silentDays = item.getSilentDays() != null ? item.getSilentDays() : item.getDaysSinceLastFollow();
        return silentDays != null && silentDays >= 30;
    }

    private String buildLowIntentRecommendationLine(SalesPriorityRecommendation item, int index)
    {
        List<String> parts = new ArrayList<>();
        addIfPresentUnique(parts, "状态" + customerStatusLabel(item.getCustomerStatus()));
        addIfPresentUnique(parts, item.getAiScore() == null ? null : "AI评分" + item.getAiScore() + "分");
        addIfPresentUnique(parts, isBlank(item.getAiLevel()) ? null : "AI等级" + item.getAiLevel());
        addIfPresentUnique(parts, isBlank(item.getRiskLevel()) ? null : "风险" + riskLevelLabel(item.getRiskLevel()));
        Long silentDays = item.getSilentDays() != null ? item.getSilentDays() : item.getDaysSinceLastFollow();
        addIfPresentUnique(parts, silentDays == null ? null : "沉默" + silentDays + "天");
        addIfPresentUnique(parts, Integer.valueOf(1).equals(item.getIsInPool()) ? "公海池" : null);
        return index + ". " + displayCustomerName(item) + "\uff5c" + String.join("\uff5c", parts);
    }

    private boolean isLowIntentCustomer(JSONObject customer)
    {
        if (customer == null)
        {
            return false;
        }
        Integer status = intValue(customer, "customerStatus");
        String intention = textValue(customer, "intention", "");
        return Integer.valueOf(0).equals(status)
                || containsAny(intention, "C类", "D类", "低意向", "无意向", "没意向", "不感兴趣");
    }

    private String buildLowIntentCustomerLine(JSONObject customer, int index)
    {
        List<String> parts = new ArrayList<>();
        addIfPresentUnique(parts, "状态" + customerStatusLabel(intValue(customer, "customerStatus")));
        addIfPresentUnique(parts, textValue(customer, "intention", null));
        addIfPresentUnique(parts, Integer.valueOf(1).equals(intValue(customer, "isInPool")) ? "公海池" : null);
        addIfPresentUnique(parts, textValue(customer, "lastFollowTime", null) == null ? null : "最近跟进" + shortDateText(textValue(customer, "lastFollowTime", "")));
        return index + ". " + textValue(customer, "customerName", "未命名客户") + "\uff5c" + String.join("\uff5c", parts);
    }

    private String createPriorityTodosFromRecommendations(AgentConversation conversation, List<?> rows, int limit)
    {
        if (rows == null || rows.isEmpty())
        {
            return "\u6211\u5df2\u5c1d\u8bd5\u8bfb\u53d6\u4eca\u65e5\u4f18\u5148\u5ba2\u6237\uff0c\u4f46\u5f53\u524d\u6ca1\u6709\u53ef\u521b\u5efa\u5f85\u529e\u7684\u91cd\u70b9\u5ba2\u6237\u3002";
        }
        List<String> successLines = new ArrayList<>();
        List<String> failedLines = new ArrayList<>();
        int handled = 0;
        for (Object row : rows)
        {
            if (!(row instanceof SalesPriorityRecommendation))
            {
                continue;
            }
            SalesPriorityRecommendation item = (SalesPriorityRecommendation) row;
            if (item.getCustomerId() == null)
            {
                continue;
            }
            handled++;
            if (handled > Math.max(1, limit))
            {
                break;
            }
            SalesAgentAdoptRequest adoptRequest = buildPriorityTodoAdoptRequest(conversation, item);
            SalesAgentAdoptResponse response = salesAgentAdoptionService.adopt(adoptRequest);
            if (response != null && response.isSuccess())
            {
                successLines.add(displayCustomerName(item) + "\uff1a" + (response.isTodoUpdated() ? "\u5df2\u66f4\u65b0\u5f85\u529e" : "\u5df2\u521b\u5efa\u5f85\u529e")
                        + (response.getTodoId() == null ? "" : "\uff08ID " + response.getTodoId() + "\uff09"));
            }
            else
            {
                failedLines.add(displayCustomerName(item) + "\uff1a" + (response == null || isBlank(response.getErrorMessage()) ? "\u521b\u5efa\u5931\u8d25" : response.getErrorMessage()));
            }
        }
        if (successLines.isEmpty() && failedLines.isEmpty())
        {
            return "\u6211\u8bfb\u5230\u4e86\u4eca\u65e5\u4f18\u5148\u5ba2\u6237\uff0c\u4f46\u5176\u4e2d\u7f3a\u5c11\u53ef\u7528\u7684\u5ba2\u6237ID\uff0c\u6682\u65f6\u6ca1\u6709\u521b\u5efa\u5f85\u529e\u3002";
        }
        StringBuilder builder = new StringBuilder();
        builder.append("\u5df2\u6309\u4eca\u65e5\u91cd\u70b9\u5ba2\u6237\u6e05\u5355\u6267\u884c\u5f85\u529e\u521b\u5efa/\u66f4\u65b0\u3002\n\n");
        if (!successLines.isEmpty())
        {
            builder.append("\u5b8c\u6210\uff1a\n");
            for (String line : successLines)
            {
                builder.append("- ").append(line).append("\n");
            }
        }
        if (!failedLines.isEmpty())
        {
            builder.append("\n\u9700\u4eba\u5de5\u5904\u7406\uff1a\n");
            for (String line : failedLines)
            {
                builder.append("- ").append(line).append("\n");
            }
        }
        builder.append("\n\u5efa\u8bae\u4e0b\u4e00\u6b65\uff1a\u5458\u5de5\u5b8c\u6210\u8ddf\u8fdb\u540e\uff0c\u5230\u5ba2\u6237\u8ddf\u8fdb\u9875\u8865\u5145\u6b63\u5f0f\u8ddf\u8fdb\u8bb0\u5f55\uff0c\u8fd9\u6837Agent\u624d\u80fd\u7ee7\u7eed\u5b66\u4e60\u54ea\u4e9b\u5efa\u8bae\u771f\u6b63\u6709\u7528\u3002");
        return builder.toString().trim();
    }

    private SalesAgentAdoptRequest buildPriorityTodoAdoptRequest(AgentConversation conversation, SalesPriorityRecommendation item)
    {
        SalesAgentAdoptRequest request = new SalesAgentAdoptRequest();
        request.setConversationId(conversation == null ? null : conversation.getId());
        request.setCustomerId(item.getCustomerId());
        request.setActionType("today_priority_todo_created");
        request.setTitle("\u8ddf\u8fdb\u5ba2\u6237\uff1a" + displayCustomerName(item));
        request.setContent(buildPriorityTodoContent(item));
        request.setCreateTodo(true);
        request.setSourceType("today_priority");
        request.setSourcePayload(buildPrioritySourcePayload(item).toJSONString());
        return request;
    }

    private String buildPriorityTodoContent(SalesPriorityRecommendation item)
    {
        List<String> lines = new ArrayList<>();
        lines.add("\u5ba2\u6237\uff1a" + displayCustomerName(item));
        lines.add("\u4f18\u5148\u7ea7\uff1a" + priorityLevelLabel(item.getPriorityLevel()));
        addIfPresent(lines, "\u7ed3\u8bba\uff1a" + firstNotBlank(item.getConclusion(), item.getLlmReason()));
        addIfPresent(lines, "\u5efa\u8bae\u52a8\u4f5c\uff1a" + buildActionSummary(item));
        addIfPresent(lines, "\u98ce\u9669\u63d0\u793a\uff1a" + buildRiskSummary(item));
        addIfPresent(lines, "\u9700\u4eba\u5de5\u786e\u8ba4\uff1a" + buildManualCheckSummary(item));
        addIfPresent(lines, "\u5efa\u8bae\u8bdd\u672f\uff1a" + firstNotBlank(item.getSuggestedScript(), buildDefaultPriorityScript(item)));
        return String.join("\n", lines);
    }

    private JSONObject buildPrioritySourcePayload(SalesPriorityRecommendation item)
    {
        JSONObject payload = new JSONObject();
        payload.put("customerId", item.getCustomerId());
        payload.put("customerName", displayCustomerName(item));
        payload.put("priorityLevel", item.getPriorityLevel());
        payload.put("priorityScore", item.getPriorityScore());
        payload.put("aiScore", item.getAiScore());
        payload.put("ruleScore", item.getRuleScore());
        payload.put("silentDays", item.getSilentDays() == null ? item.getDaysSinceLastFollow() : item.getSilentDays());
        payload.put("customerStatus", item.getCustomerStatus());
        payload.put("recommendationSource", item.getRecommendationSource());
        payload.put("risks", item.getRisks());
        payload.put("evidenceFields", item.getEvidenceFields());
        payload.put("manualCheckItems", item.getManualCheckItems());
        payload.put("conclusion", item.getConclusion());
        payload.put("actionType", item.getActionType());
        payload.put("actionDeadlineText", item.getActionDeadlineText());
        payload.put("nextAction", item.getNextAction());
        payload.put("reason", firstNotBlank(joinFirst(item.getReasons(), 2), item.getLlmReason()));
        return payload;
    }

    private String buildPriorityToolAnswer(List<?> rows, int limit)
    {
        int count = rows == null ? 0 : rows.size();
        if (count <= 0)
        {
            return "\u5df2\u5c1d\u8bd5\u8bfb\u53d6\u5ba2\u6237\u4f18\u5148\u7ea7\u6570\u636e\uff0c\u4f46\u5f53\u524d\u6743\u9650\u8303\u56f4\u5185\u672a\u67e5\u5230\u53ef\u63a8\u8350\u7684\u5ba2\u6237\u3002\u8bf7\u68c0\u67e5\u5ba2\u6237\u5f52\u5c5e\u3001\u6570\u636e\u6743\u9650\u6216\u5ba2\u6237\u662f\u5426\u5df2\u6210\u4ea4\u7ed3\u675f\u3002";
        }
        StringBuilder builder = new StringBuilder();
        SalesPriorityRecommendation firstItem = firstPriorityRecommendation(rows);
        builder.append("\u7ed3\u8bba\uff1a\u5df2\u751f\u6210\u4eca\u65e5\u4f18\u5148\u8ddf\u8fdb\u6e05\u5355\uff0c\u672c\u6b21\u8fd4\u56de").append(count)
                .append("\u4e2a\u5019\u9009\u5ba2\u6237")
                .append(limit > count ? "" : "\uff08\u6700\u591a" + limit + "\u4e2a\uff09")
                .append("\u3002");
        if (firstItem != null)
        {
            builder.append("\u5148\u5904\u7406\u201c").append(displayCustomerName(firstItem)).append("\u201d\uff0c\u4eca\u5929\u7684\u7b2c\u4e00\u52a8\u4f5c\u662f")
                    .append(firstNotBlank(firstItem.getActionType(), "\u786e\u8ba4\u8ddf\u8fdb\u65b9\u5f0f"))
                    .append(firstItem.getActionDeadlineText() == null ? "" : "\uff08" + firstItem.getActionDeadlineText() + "\uff09")
                    .append("\u3002\n\n");
        }
        else
        {
            builder.append("\u5efa\u8bae\u5148\u5904\u7406\u524d").append(Math.min(3, count))
                    .append("\u4e2a\uff0c\u5148\u5b9a\u4e0b\u4eca\u5929\u7684\u8054\u7cfb\u65b9\u5f0f\u548c\u622a\u6b62\u65f6\u95f4\u3002\n\n");
        }

        int summaryCount = Math.min(3, count);
        for (int i = 0; i < summaryCount; i++)
        {
            Object row = rows.get(i);
            if (row instanceof SalesPriorityRecommendation)
            {
                appendPriorityRecommendationSummary(builder, (SalesPriorityRecommendation) row, i + 1);
            }
        }
        appendPriorityDataQualitySummary(builder, rows);
        builder.append("\u4e0b\u65b9\u63a8\u8350\u5361\u7247\u5df2\u540c\u6b65\u5c55\u793a\u66f4\u5b8c\u6574\u7684\u8bc4\u5206\u3001\u8bc1\u636e\u548c\u98ce\u9669\u5b57\u6bb5\uff1b\u9009\u4e2d\u5ba2\u6237\u540e\uff0c\u6211\u53ef\u4ee5\u7ee7\u7eed\u751f\u6210\u8ddf\u8fdb\u8349\u7a3f\u6216\u7535\u8bdd\u5f00\u573a\u767d\u3002");
        return builder.toString().trim();
    }

    private void appendPriorityRecommendationSummary(StringBuilder builder, SalesPriorityRecommendation item, int index)
    {
        builder.append(index).append(". ").append(displayCustomerName(item))
                .append("\uff5c").append(priorityLevelLabel(item.getPriorityLevel()))
                .append(buildPriorityScoreSummary(item))
                .append("\n");
        appendSummaryLine(builder, "\u7ed3\u8bba", firstNotBlank(item.getConclusion(), item.getLlmReason()));
        appendSummaryLine(builder, "\u4f9d\u636e", buildEvidenceSummary(item));
        appendSummaryLine(builder, "\u98ce\u9669", buildRiskSummary(item));
        appendSummaryLine(builder, "\u52a8\u4f5c", buildActionSummary(item));
        appendSummaryLine(builder, "\u8bdd\u672f", firstNotBlank(item.getSuggestedScript(), buildDefaultPriorityScript(item)));
        appendSummaryLine(builder, "\u9700\u786e\u8ba4", buildManualCheckSummary(item));
        builder.append("\n");
    }

    private SalesPriorityRecommendation firstPriorityRecommendation(List<?> rows)
    {
        if (rows == null)
        {
            return null;
        }
        for (Object row : rows)
        {
            if (row instanceof SalesPriorityRecommendation)
            {
                return (SalesPriorityRecommendation) row;
            }
        }
        return null;
    }

    private String displayCustomerName(SalesPriorityRecommendation item)
    {
        return item == null || isBlank(item.getCustomerName()) ? "\u672a\u547d\u540d\u5ba2\u6237" : sanitizeAnswerText(item.getCustomerName());
    }

    private String buildPriorityScoreSummary(SalesPriorityRecommendation item)
    {
        List<String> parts = new ArrayList<>();
        if (item.getPriorityScore() != null)
        {
            parts.add("\u63a8\u8350" + item.getPriorityScore() + "\u5206");
        }
        if (item.getAiScore() != null)
        {
            parts.add("AI" + item.getAiScore() + "\u5206" + (isBlank(item.getAiLevel()) ? "" : "/" + item.getAiLevel()));
        }
        Long silentDays = item.getSilentDays() != null ? item.getSilentDays() : item.getDaysSinceLastFollow();
        if (silentDays != null)
        {
            parts.add("\u6c89\u9ed8" + silentDays + "\u5929");
        }
        return parts.isEmpty() ? "" : "\uff5c" + String.join("\uff5c", parts);
    }

    private String buildEvidenceSummary(SalesPriorityRecommendation item)
    {
        List<String> parts = new ArrayList<>();
        if (item.getAiScore() != null)
        {
            addIfPresentUnique(parts, "AI\u8bc4\u5206" + item.getAiScore() + "\u5206" + (isBlank(item.getAiLevel()) ? "" : "\uff08" + item.getAiLevel() + "\u7ea7\uff09"));
        }
        if (item.getRuleScore() != null)
        {
            addIfPresentUnique(parts, "\u89c4\u5219\u5206" + item.getRuleScore() + "\u5206");
        }
        Long silentDays = item.getSilentDays() != null ? item.getSilentDays() : item.getDaysSinceLastFollow();
        if (silentDays != null)
        {
            addIfPresentUnique(parts, "\u6c89\u9ed8" + silentDays + "\u5929");
        }
        addIfPresentUnique(parts, "\u5ba2\u6237\u72b6\u6001" + customerStatusLabel(item.getCustomerStatus()));
        if (Integer.valueOf(1).equals(item.getIsInPool()))
        {
            addIfPresentUnique(parts, "\u5f53\u524d\u5728\u516c\u6d77\u6c60");
        }
        addIfPresentUnique(parts, "\u98ce\u9669\u7b49\u7ea7" + riskLevelLabel(item.getRiskLevel()));
        if (item.getLastFollowTime() != null)
        {
            addIfPresentUnique(parts, "\u6700\u8fd1\u8ddf\u8fdb" + formatDate(item.getLastFollowTime()));
        }
        if (parts.isEmpty())
        {
            addAllUnique(parts, item.getReasons(), 2);
        }
        return String.join("\uff1b", parts);
    }

    private String buildRiskSummary(SalesPriorityRecommendation item)
    {
        List<String> parts = new ArrayList<>();
        addAllUnique(parts, item.getRisks(), 3);
        if (parts.isEmpty() && !isBlank(item.getRiskLevel()))
        {
            addIfPresentUnique(parts, "\u7cfb\u7edf\u6807\u8bb0\u98ce\u9669\u7b49\u7ea7\u4e3a" + riskLevelLabel(item.getRiskLevel()));
        }
        if (parts.isEmpty())
        {
            addIfPresentUnique(parts, "\u7cfb\u7edf\u6682\u672a\u63d0\u4f9b\u660e\u786e\u98ce\u9669");
        }
        return String.join("\uff1b", parts);
    }

    private String buildActionSummary(SalesPriorityRecommendation item)
    {
        List<String> parts = new ArrayList<>();
        addIfPresentUnique(parts, item.getActionType());
        addIfPresentUnique(parts, item.getActionDeadlineText());
        addIfPresentUnique(parts, item.getNextAction());
        if (parts.isEmpty())
        {
            addIfPresentUnique(parts, "\u5148\u786e\u8ba4\u5ba2\u6237\u5f52\u5c5e\u548c\u8054\u7cfb\u4fe1\u606f\uff0c\u518d\u5b89\u6392\u5f53\u65e5\u89e6\u8fbe");
        }
        return String.join("\uff1b", parts);
    }

    private String buildManualCheckSummary(SalesPriorityRecommendation item)
    {
        List<String> parts = new ArrayList<>();
        addAllUnique(parts, item.getManualCheckItems(), 3);
        if (Integer.valueOf(1).equals(item.getIsInPool()))
        {
            addIfPresentUnique(parts, "\u5148\u786e\u8ba4\u516c\u6d77\u8ba4\u9886\u6216\u5206\u914d\u6743\u9650");
        }
        addIfPresentUnique(parts, "\u6838\u5bf9\u8054\u7cfb\u65b9\u5f0f\u548c\u6700\u8fd1\u8ddf\u8fdb\u8bb0\u5f55");
        return String.join("\uff1b", parts);
    }

    private String buildDefaultPriorityScript(SalesPriorityRecommendation item)
    {
        return "\u60a8\u597d\uff0c\u6211\u662fXX\u516c\u53f8\u7684\u9500\u552e\u3002\u770b\u5230\u7cfb\u7edf\u91cc\u6709\u60a8\u4e4b\u524d\u7684\u54a8\u8be2\u8bb0\u5f55\uff0c\u6211\u60f3\u548c\u60a8\u786e\u8ba4\u4e00\u4e0b\u73b0\u5728\u662f\u5426\u8fd8\u6709\u8fd9\u65b9\u9762\u9700\u6c42\uff1f";
    }

    private void appendSummaryLine(StringBuilder builder, String title, String content)
    {
        String value = sanitizeAnswerText(content);
        if (isBlank(value))
        {
            return;
        }
        builder.append("   ").append(title).append("\uff1a").append(value).append("\n");
    }

    private String joinFirst(List<String> values, int max)
    {
        if (values == null || values.isEmpty())
        {
            return "";
        }
        List<String> parts = new ArrayList<>();
        for (String value : values)
        {
            addIfPresent(parts, value);
            if (parts.size() >= max)
            {
                break;
            }
        }
        return String.join("\uff1b", parts);
    }

    private void addIfPresent(List<String> values, String value)
    {
        String safeValue = sanitizeAnswerText(value);
        if (!isBlank(safeValue))
        {
            values.add(safeValue);
        }
    }

    private void addAllUnique(List<String> values, List<String> candidates, int max)
    {
        if (candidates == null || candidates.isEmpty())
        {
            return;
        }
        for (String candidate : candidates)
        {
            addIfPresentUnique(values, candidate);
            if (values.size() >= max)
            {
                break;
            }
        }
    }

    private void addIfPresentUnique(List<String> values, String value)
    {
        String safeValue = sanitizeAnswerText(value);
        if (isBlank(safeValue))
        {
            return;
        }
        String normalized = safeValue.replaceAll("\\s+", "");
        for (String existing : values)
        {
            if (existing.replaceAll("\\s+", "").equals(normalized))
            {
                return;
            }
        }
        values.add(safeValue);
    }

    private List<String> toStringList(JSONArray array)
    {
        List<String> values = new ArrayList<>();
        if (array == null)
        {
            return values;
        }
        for (int i = 0; i < array.size(); i++)
        {
            addIfPresentUnique(values, array.getString(i));
        }
        return values;
    }

    private void applyChatTrustMetadata(SalesAgentChatResponse response, JSONObject businessContext)
    {
        if (response == null || businessContext == null || businessContext.isEmpty())
        {
            clearTrustMetadataForGeneralAdvice(response);
            return;
        }
        JSONObject customer = toJSONObject(businessContext.get("customer"));
        JSONObject customerAi = toJSONObject(businessContext.get("customerAi"));
        JSONArray recentFollows = toJSONArray(businessContext.get("recentFollows"));
        JSONArray recentAudioSummaries = toJSONArray(businessContext.get("recentAudioSummaries"));

        if (!customer.isEmpty())
        {
            addIfPresentUnique(response.getEvidenceFields(), "customer");
        }
        if (Boolean.TRUE.equals(customerAi.getBoolean("exists")))
        {
            addIfPresentUnique(response.getEvidenceFields(), "customerAi");
        }
        else
        {
            addIfPresentUnique(response.getMissingInfo(), "缺少客户AI画像");
        }
        if (recentFollows != null && !recentFollows.isEmpty())
        {
            addIfPresentUnique(response.getEvidenceFields(), "recentFollows");
        }
        else
        {
            addIfPresentUnique(response.getMissingInfo(), "缺少最近跟进记录");
        }
        if (recentAudioSummaries != null && !recentAudioSummaries.isEmpty())
        {
            addIfPresentUnique(response.getEvidenceFields(), "recentAudioSummaries");
        }
        if (Integer.valueOf(1).equals(intValue(customer, "isInPool")))
        {
            addIfPresentUnique(response.getRiskWarnings(), "客户当前在公海池，触达前需确认认领或分配权限");
            addIfPresentUnique(response.getManualCheckItems(), "确认客户是否可认领或已分配给当前销售");
        }
        if (Integer.valueOf(2).equals(intValue(customer, "customerStatus")))
        {
            addIfPresentUnique(response.getRiskWarnings(), "客户已成交，不建议使用拓展型逼单话术");
            addIfPresentUnique(response.getManualCheckItems(), "确认本次跟进应转为维护、交付、复购或转介绍");
        }
        if (isHighRisk(customerAi))
        {
            addIfPresentUnique(response.getRiskWarnings(), "客户AI风险较高，需先核对风险原因和最近一次沟通");
            addIfPresentUnique(response.getManualCheckItems(), "触达前核对AI风险原因和客户最新反馈");
        }
        if (isBlank(customer.getString("intention")))
        {
            addIfPresentUnique(response.getMissingInfo(), "缺少客户意向字段");
        }
        response.setConfidenceLevel(resolveChatConfidenceLevel(response, customerAi, recentFollows));
    }

    private void clearTrustMetadataForGeneralAdvice(SalesAgentChatResponse response)
    {
        if (response == null)
        {
            return;
        }
        response.setConfidenceLevel(null);
        response.setEvidenceFields(Collections.emptyList());
        response.setMissingInfo(Collections.emptyList());
        response.setManualCheckItems(Collections.emptyList());
        response.setRiskWarnings(Collections.emptyList());
    }

    private void applyToolTrustMetadata(SalesAgentChatResponse response)
    {
        if (response == null)
        {
            return;
        }
        addIfPresentUnique(response.getEvidenceFields(), "customerStatus");
        addIfPresentUnique(response.getEvidenceFields(), "daysSinceLastFollow");
        addIfPresentUnique(response.getEvidenceFields(), "isInPool");
        Object toolResult = response.getToolResult();
        if (toolResult instanceof List)
        {
            List<?> rows = (List<?>) toolResult;
            for (Object row : rows)
            {
                if (!(row instanceof SalesPriorityRecommendation))
                {
                    continue;
                }
                SalesPriorityRecommendation item = (SalesPriorityRecommendation) row;
                addAllUnique(response.getEvidenceFields(), item.getEvidenceFields(), 8);
                addAllUnique(response.getMissingInfo(), item.getMissingInfo(), 5);
                addAllUnique(response.getManualCheckItems(), item.getManualCheckItems(), 5);
                addAllUnique(response.getRiskWarnings(), item.getRisks(), 5);
            }
        }
        if (isBlank(response.getConfidenceLevel()))
        {
            response.setConfidenceLevel(response.getMissingInfo().isEmpty() ? "medium" : "low");
        }
    }

    private void applyDraftTrustMetadata(SalesAgentChatResponse response, SalesFollowDraftResponse draft)
    {
        if (response == null || draft == null)
        {
            return;
        }
        addAllUnique(response.getEvidenceFields(), draft.getEvidenceFields(), 8);
        addAllUnique(response.getMissingInfo(), draft.getMissingInfo(), 5);
        addAllUnique(response.getManualCheckItems(), draft.getManualCheckItems(), 5);
        addAllUnique(response.getRiskWarnings(), draft.getRisks(), 5);
        response.setConfidenceLevel(isBlank(draft.getConfidenceLevel()) ? "medium" : draft.getConfidenceLevel());
    }

    private void validateBusinessAnswer(SalesAgentChatResponse response, JSONObject businessContext)
    {
        if (response == null || !response.isSuccess())
        {
            return;
        }
        boolean hasTool = !isBlank(response.getToolName());
        boolean hasBusinessContext = businessContext != null && !businessContext.isEmpty();
        if (!hasTool && !hasBusinessContext)
        {
            return;
        }
        if (response.getEvidenceFields() == null)
        {
            response.setEvidenceFields(new ArrayList<>());
        }
        if (response.getMissingInfo() == null)
        {
            response.setMissingInfo(new ArrayList<>());
        }
        if (response.getManualCheckItems() == null)
        {
            response.setManualCheckItems(new ArrayList<>());
        }
        if (response.getRiskWarnings() == null)
        {
            response.setRiskWarnings(new ArrayList<>());
        }
        if (hasTool && response.getEvidenceFields().isEmpty())
        {
            addIfPresentUnique(response.getEvidenceFields(), "systemTool");
        }
        if (hasBusinessContext)
        {
            JSONObject customer = toJSONObject(businessContext.get("customer"));
            if (customer.isEmpty())
            {
                addIfPresentUnique(response.getMissingInfo(), "\u672a\u8bfb\u5230\u5ba2\u6237\u57fa\u7840\u8d44\u6599");
            }
            else
            {
                addIfPresentUnique(response.getEvidenceFields(), "customer");
            }
        }
        if (!response.getMissingInfo().isEmpty() && response.getManualCheckItems().isEmpty())
        {
            addIfPresentUnique(response.getManualCheckItems(), "\u5148\u8865\u9f50\u7f3a\u5931\u5b57\u6bb5\u6216\u6838\u5bf9\u6700\u8fd1\u8ddf\u8fdb\u8bb0\u5f55\u540e\u518d\u505a\u5f3a\u6267\u884c\u5224\u65ad");
        }
        if (isBlank(response.getConfidenceLevel()))
        {
            response.setConfidenceLevel(response.getMissingInfo().isEmpty() ? "medium" : "low");
        }
        if (!response.getMissingInfo().isEmpty() || !response.getManualCheckItems().isEmpty() || !response.getRiskWarnings().isEmpty())
        {
            appendEvidenceGuardrailNote(response);
        }
    }

    private void appendEvidenceGuardrailNote(SalesAgentChatResponse response)
    {
        String answer = response.getAnswer();
        if (isBlank(answer) || answer.contains("\u4f9d\u636e\u63d0\u793a") || answer.contains("\u6570\u636e\u8d28\u91cf\u63d0\u793a"))
        {
            return;
        }
        String notice = buildEvidenceGuardrailNotice(response);
        if (!isBlank(notice))
        {
            response.setAnswer(answer.trim() + "\n\n" + notice);
        }
    }

    private String buildEvidenceGuardrailNotice(SalesAgentChatResponse response)
    {
        List<String> parts = new ArrayList<>();
        String evidence = buildEvidenceFieldDisplayText(response.getEvidenceFields(), 4);
        if (!isBlank(evidence))
        {
            addIfPresentUnique(parts, "\u672c\u6b21\u4f9d\u636e\uff1a" + evidence);
        }
        String missing = joinFirst(response.getMissingInfo(), 3);
        if (!isBlank(missing))
        {
            addIfPresentUnique(parts, "\u9700\u8865\u5145\uff1a" + missing);
        }
        String manualCheck = joinFirst(response.getManualCheckItems(), 2);
        if (!isBlank(manualCheck))
        {
            addIfPresentUnique(parts, "\u5efa\u8bae\u590d\u6838\uff1a" + manualCheck);
        }
        String risks = joinFirst(response.getRiskWarnings(), 2);
        if (!isBlank(risks))
        {
            addIfPresentUnique(parts, "\u98ce\u9669\u63d0\u793a\uff1a" + risks);
        }
        if (parts.isEmpty())
        {
            return "";
        }
        return "\u4f9d\u636e\u63d0\u793a\uff1a" + String.join("\uff1b", parts) + "\u3002";
    }

    private String buildEvidenceFieldDisplayText(List<String> fields, int max)
    {
        if (fields == null || fields.isEmpty())
        {
            return "";
        }
        List<String> values = new ArrayList<>();
        for (String field : fields)
        {
            addIfPresentUnique(values, evidenceFieldLabel(field));
            if (values.size() >= max)
            {
                break;
            }
        }
        return String.join("\u3001", values);
    }

    private String evidenceFieldLabel(String field)
    {
        if ("customer".equals(field))
        {
            return "\u5ba2\u6237\u8d44\u6599";
        }
        if ("customerAi".equals(field) || "customerAi.aiScore".equals(field))
        {
            return "AI\u753b\u50cf/\u8bc4\u5206";
        }
        if ("recentFollows".equals(field) || "customer.lastFollowTime".equals(field) || "daysSinceLastFollow".equals(field) || "silentDays".equals(field))
        {
            return "\u8ddf\u8fdb\u8bb0\u5f55/\u6c89\u9ed8\u5929\u6570";
        }
        if ("customerStatus".equals(field))
        {
            return "\u5ba2\u6237\u72b6\u6001";
        }
        if ("isInPool".equals(field))
        {
            return "\u516c\u6d77\u72b6\u6001";
        }
        if ("recentAudioSummaries".equals(field) || "targetAudio".equals(field))
        {
            return "\u901a\u8bdd\u6458\u8981";
        }
        if ("systemTool".equals(field))
        {
            return "\u7cfb\u7edf\u4e1a\u52a1\u5de5\u5177";
        }
        return field;
    }

    private void appendTrustMetadata(JSONObject contentJson, SalesAgentChatResponse response)
    {
        if (contentJson == null || response == null)
        {
            return;
        }
        contentJson.put("evidenceFields", response.getEvidenceFields());
        contentJson.put("missingInfo", response.getMissingInfo());
        contentJson.put("manualCheckItems", response.getManualCheckItems());
        contentJson.put("riskWarnings", response.getRiskWarnings());
        contentJson.put("confidenceLevel", response.getConfidenceLevel());
    }

    private String resolveChatConfidenceLevel(SalesAgentChatResponse response, JSONObject customerAi, JSONArray recentFollows)
    {
        boolean hasAi = customerAi != null && Boolean.TRUE.equals(customerAi.getBoolean("exists"));
        boolean hasFollow = recentFollows != null && !recentFollows.isEmpty();
        boolean hasMissing = response != null && response.getMissingInfo() != null && !response.getMissingInfo().isEmpty();
        boolean hasManualCheck = response != null && response.getManualCheckItems() != null && !response.getManualCheckItems().isEmpty();
        if (hasAi && hasFollow && !hasMissing && !hasManualCheck)
        {
            return "high";
        }
        if (hasAi || hasFollow)
        {
            return "medium";
        }
        return "low";
    }

    private String normalizeConfidenceLevel(String value)
    {
        if ("high".equals(value) || "medium".equals(value) || "low".equals(value))
        {
            return value;
        }
        return null;
    }

    private String firstNotBlank(String first, String second)
    {
        return isBlank(first) ? second : first;
    }

    private String priorityLevelLabel(String level)
    {
        if ("high".equals(level))
        {
            return "\u9ad8\u4f18\u5148\u7ea7";
        }
        if ("medium".equals(level))
        {
            return "\u4e2d\u4f18\u5148\u7ea7";
        }
        if ("low".equals(level))
        {
            return "\u4f4e\u4f18\u5148\u7ea7";
        }
        return "\u5f85\u5224\u65ad\u4f18\u5148\u7ea7";
    }

    private String customerStatusLabel(Integer status)
    {
        if (status == null)
        {
            return "\u5f85\u786e\u8ba4";
        }
        if (status == 0)
        {
            return "\u672a\u6210\u4ea4";
        }
        if (status == 1)
        {
            return "\u8ddf\u8fdb\u4e2d";
        }
        if (status == 2)
        {
            return "\u5df2\u6210\u4ea4";
        }
        return "\u5f85\u786e\u8ba4";
    }

    private String riskLevelLabel(String level)
    {
        if ("high".equals(level))
        {
            return "\u9ad8";
        }
        if ("medium".equals(level))
        {
            return "\u4e2d";
        }
        if ("low".equals(level))
        {
            return "\u4f4e";
        }
        return "\u5f85\u786e\u8ba4";
    }

    private boolean isHighRisk(JSONObject customerAi)
    {
        return "high".equalsIgnoreCase(textValue(customerAi, "riskLevel", null));
    }

    private String formatDate(Date date)
    {
        if (date == null)
        {
            return "";
        }
        return new java.text.SimpleDateFormat("yyyy-MM-dd").format(date);
    }

    private JSONObject toJSONObject(Object value)
    {
        if (value == null)
        {
            return new JSONObject();
        }
        if (value instanceof JSONObject)
        {
            return (JSONObject) value;
        }
        if (value instanceof Map)
        {
            JSONObject json = new JSONObject();
            ((Map<?, ?>) value).forEach((key, item) -> {
                if (key != null)
                {
                    json.put(String.valueOf(key), item);
                }
            });
            return json;
        }
        return JSON.parseObject(JSON.toJSONString(value));
    }

    private JSONArray toJSONArray(Object value)
    {
        if (value == null)
        {
            return new JSONArray();
        }
        if (value instanceof JSONArray)
        {
            return (JSONArray) value;
        }
        if (value instanceof List)
        {
            JSONArray array = new JSONArray();
            array.addAll((List<?>) value);
            return array;
        }
        return JSON.parseArray(JSON.toJSONString(value));
    }

    private String textValue(JSONObject json, String key, String defaultValue)
    {
        if (json == null || key == null)
        {
            return defaultValue;
        }
        Object value = json.get(key);
        if (value == null)
        {
            return defaultValue;
        }
        String text = sanitizeAnswerText(String.valueOf(value)).trim();
        return isBlank(text) ? defaultValue : text;
    }

    private Integer intValue(JSONObject json, String key)
    {
        if (json == null || key == null)
        {
            return null;
        }
        Object value = json.get(key);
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
            return Integer.parseInt(String.valueOf(value).trim());
        }
        catch (Exception ignored)
        {
            return null;
        }
    }

    private Long longValue(JSONObject json, String key)
    {
        if (json == null || key == null)
        {
            return null;
        }
        Object value = json.get(key);
        if (value instanceof Number)
        {
            return ((Number) value).longValue();
        }
        if (value == null)
        {
            return null;
        }
        try
        {
            return Long.parseLong(String.valueOf(value).trim());
        }
        catch (Exception ignored)
        {
            return null;
        }
    }

    private double doubleValue(JSONObject json, String key, double defaultValue)
    {
        if (json == null || key == null)
        {
            return defaultValue;
        }
        Object value = json.get(key);
        if (value instanceof Number)
        {
            return ((Number) value).doubleValue();
        }
        if (value == null)
        {
            return defaultValue;
        }
        try
        {
            return Double.parseDouble(String.valueOf(value).trim());
        }
        catch (Exception ignored)
        {
            return defaultValue;
        }
    }

    private String shortDateText(String value)
    {
        String text = sanitizeAnswerText(value).trim();
        if (isBlank(text))
        {
            return "";
        }
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("(\\d{4})[-/](\\d{1,2})[-/](\\d{1,2})").matcher(text);
        if (matcher.find())
        {
            return matcher.group(1) + "-" + pad2(matcher.group(2)) + "-" + pad2(matcher.group(3));
        }
        try
        {
            Date date = new java.text.SimpleDateFormat("EEE MMM dd HH:mm:ss zzz yyyy", java.util.Locale.ENGLISH).parse(text);
            return formatDate(date);
        }
        catch (Exception ignored)
        {
        }
        if (text.length() >= 10)
        {
            return text.substring(0, 10);
        }
        return text;
    }

    private String pad2(String value)
    {
        if (value == null || value.length() >= 2)
        {
            return value;
        }
        return "0" + value;
    }

    private String followTypeLabel(String value)
    {
        String text = sanitizeAnswerText(value).trim();
        if ("0".equals(text))
        {
            return "\u7535\u8bdd";
        }
        if ("1".equals(text))
        {
            return "\u62dc\u8bbf";
        }
        if ("2".equals(text))
        {
            return "\u5176\u4ed6";
        }
        return isBlank(text) ? "\u5f85\u786e\u8ba4" : text;
    }

    private SalesAgentChatResponse missingCustomerResponse(AgentConversation conversation, SalesAgentChatResponse result, String intent,
            boolean saveImmediately)
    {
        result.setSuccess(false);
        result.setIntent(intent);
        result.setErrorCode("CUSTOMER_REQUIRED");
        result.setErrorMessage("\u8bf7\u5148\u4ece\u5de6\u4fa7\u4eca\u65e5\u4f18\u5148\u5ba2\u6237\u4e2d\u9009\u62e9\u4e00\u4e2a\u5ba2\u6237\uff0c\u6216\u5148\u8bf4\u201c\u4eca\u5929\u8be5\u8ddf\u8fdb\u8c01\u201d\u8ba9Agent\u5e2e\u4f60\u627e\u5ba2\u6237\u3002");
        result.setAnswer(result.getErrorMessage());
        if (saveImmediately)
        {
            saveAssistantToolMessage(conversation, result, null);
        }
        return result;
    }

    private void applyLocalChatFallback(SalesAgentChatResponse result, SalesAgentChatRequest request, AgentLlmResponse llmResponse)
    {
        result.setSuccess(true);
        result.setIntent("chat");
        result.setAnswer(buildLocalChatFallbackAnswer(request, llmResponse));
        result.setSuggestions(localFallbackSuggestions(request));
        result.setModelName(llmResponse != null && !isBlank(llmResponse.getModelName()) ? llmResponse.getModelName() : LOCAL_FALLBACK_MODEL);
        result.setLatencyMs(llmResponse == null ? 0L : llmResponse.getLatencyMs());
        result.setErrorCode(null);
        result.setErrorMessage(null);
    }

    private String buildLocalChatFallbackAnswer(SalesAgentChatRequest request, AgentLlmResponse llmResponse)
    {
        String message = request == null || request.getMessage() == null ? "" : request.getMessage().trim();
        if (isIdentityQuestion(message))
        {
            return "我是起初小云，会用亲切温和但专业的方式帮你做客户优先级判断、跟进策略、电话开场白、异议处理、跟进草稿和CRM待办闭环。"
                    + "你也可以把我当成日常办公助手，问行业知识、写文案、整理思路、生成计划都可以。\n\n"
                    + "刚才外部大模型服务暂时繁忙，所以我先用本地兜底回答保证对话不中断。你可以继续问，我会优先尝试调用大模型给出更完整的回答。";
        }
        if (isGreeting(message))
        {
            return "你好，我在。你可以直接让我分析今天该跟进谁、为某个客户写电话开场白，也可以问通用办公、行业知识或方案整理类问题。"
                    + "如果外部大模型短暂繁忙，我会先给可执行的兜底建议，不会让对话中断。";
        }
        return "我可以继续协助你。当前外部大模型服务暂时繁忙，本轮先给你一个兜底方向："
                + "如果是销售跟进问题，我可以帮你拆成客户现状、意向风险、下一步动作和可直接使用的话术；"
                + "如果是日常办公或行业问题，我也可以帮你做解释、总结、撰写和计划。请把具体问题再发我，我会继续优先调用大模型处理。";
    }

    private List<String> localFallbackSuggestions(SalesAgentChatRequest request)
    {
        if (request != null && request.getCustomerId() != null)
        {
            return java.util.Arrays.asList("基于这个客户生成跟进草稿", "帮我生成电话开场白");
        }
        return java.util.Arrays.asList("你能帮我做哪些销售跟进工作？", "帮我写一段电话开场白");
    }

    private boolean isIdentityQuestion(String message)
    {
        if (isBlank(message))
        {
            return false;
        }
        String text = message.trim().toLowerCase();
        return containsAny(text, "你是谁", "你是什么", "介绍一下你", "你能做什么", "你的能力", "who are you", "what are you");
    }

    private boolean isGreeting(String message)
    {
        if (isBlank(message))
        {
            return false;
        }
        String text = message.trim().toLowerCase();
        return containsAny(text, "你好", "您好", "hello", "hi", "在吗", "在不在");
    }

    private void saveAssistantToolMessage(AgentConversation conversation, SalesAgentChatResponse response, SalesAgentChatRequest request)
    {
        JSONObject content = new JSONObject();
        content.put("intent", response.getIntent());
        content.put("toolName", response.getToolName());
        content.put("toolResult", response.getToolResult());
        content.put("customerRefs", buildCustomerReferenceJson(response, request));
        content.put("suggestions", response.getSuggestions());
        content.put("draft", response.getDraft());
        content.put("evidenceFields", response.getEvidenceFields());
        content.put("missingInfo", response.getMissingInfo());
        content.put("manualCheckItems", response.getManualCheckItems());
        content.put("riskWarnings", response.getRiskWarnings());
        content.put("confidenceLevel", response.getConfidenceLevel());
        content.put("reasoningSteps", buildReasoningStepsJson(response.getIntent(), response, request));
        saveMessage(conversation.getId(), "assistant", response.getAnswer(), content.toJSONString(), response.getModelName(), response.getLatencyMs(), response.isSuccess() ? 1 : 0, response.getErrorCode());
        agentConversationMapper.touchConversation(conversation.getId(), 2);
    }

    private boolean shouldStreamToolNarrative(SalesAgentChatResponse response)
    {
        if (response == null || !response.isSuccess())
        {
            return false;
        }
        return false;
    }

    private SalesAgentChatResponse streamToolNarrative(SalesAgentChatRequest request, AgentConversation conversation,
            SalesAgentChatResponse response, AtomicInteger sequence, AgentStreamCallback callback)
    {
        String generationStepId = "step-" + sequence.incrementAndGet();
        emitAnalysisStepStart(callback, sequence, generationStepId, "\u751f\u6210\u5206\u6790\u7ed3\u8bba");
        emitAnalysisStepDelta(callback, sequence, generationStepId, "\u751f\u6210\u5206\u6790\u7ed3\u8bba",
                "\u5df2\u83b7\u53d6\u4e1a\u52a1\u6570\u636e\uff0c\u6b63\u5728\u8bf7\u5927\u6a21\u578b\u6309\u9500\u552e\u53ef\u6267\u884c\u7684\u65b9\u5f0f\u89e3\u8bfb\u7ed3\u679c\u3002");

        AgentLlmRequest llmRequest = new AgentLlmRequest();
        llmRequest.setScenario(resolveScenario(request));
        llmRequest.setSystemPrompt(buildStreamingSystemPrompt());
        llmRequest.setUserPrompt(buildToolNarrativePrompt(request, response));
        llmRequest.setJsonMode(false);
        llmRequest.setTemperature(0.2D);
        llmRequest.setMaxTokens(1600);
        llmRequest.setThinkingMode("auto");

        StringBuilder answer = new StringBuilder();
        boolean[] firstAnswerDelta = new boolean[] { true };
        String modelReasoningStepId = "model-reasoning-" + sequence.incrementAndGet();
        boolean[] publicModelProgressSent = new boolean[] { false };
        emitAnalysisStepStart(callback, sequence, modelReasoningStepId, "\u6a21\u578b\u5b9e\u65f6\u5206\u6790");
        emitAnalysisStepDelta(callback, sequence, modelReasoningStepId, "\u6a21\u578b\u5b9e\u65f6\u5206\u6790",
                "\u6b63\u5728\u5c06\u63a8\u8350\u7ed3\u679c\u6574\u7406\u4e3a\u5ba2\u6237\u73b0\u72b6\u3001\u4f18\u5148\u4f9d\u636e\u3001\u4e0b\u4e00\u6b65\u52a8\u4f5c\u548c\u5efa\u8bae\u8bdd\u672f\u3002");
        AgentLlmResponse llmResponse = agentLlmGateway.chatStream(llmRequest, (eventName, data) -> {
            if ("model_reasoning_delta".equals(eventName))
            {
                if (!publicModelProgressSent[0])
                {
                    publicModelProgressSent[0] = true;
                    emitAnalysisStepDelta(callback, sequence, modelReasoningStepId, "\u6a21\u578b\u5b9e\u65f6\u5206\u6790",
                            "\u5df2\u8fdb\u5165\u6a21\u578b\u63a8\u7406\u9636\u6bb5\uff0c\u6b63\u5728\u68b3\u7406\u4f18\u5148\u7ea7\u4f9d\u636e\u3001\u98ce\u9669\u70b9\u548c\u53ef\u6267\u884c\u8ddf\u8fdb\u8def\u5f84\u3002");
                }
                return;
            }
            if (!"answer_delta".equals(eventName))
            {
                return;
            }
            String delta = sanitizeAnswerText(data == null ? "" : String.valueOf(data));
            if (isBlank(delta))
            {
                return;
            }
            if (firstAnswerDelta[0])
            {
                firstAnswerDelta[0] = false;
                emitAnalysisStepDelta(callback, sequence, generationStepId, "\u751f\u6210\u5206\u6790\u7ed3\u8bba",
                        "\u5df2\u6536\u5230\u6a21\u578b\u9996\u4e2a\u5206\u6790\u7247\u6bb5\uff0c\u6b63\u5728\u6301\u7eed\u8f93\u51fa\u3002");
            }
            answer.append(delta);
        });
        emitAnalysisStepDone(callback, sequence, generationStepId, "\u751f\u6210\u5206\u6790\u7ed3\u8bba");
        emitAnalysisStepDone(callback, sequence, modelReasoningStepId, "\u6a21\u578b\u5b9e\u65f6\u5206\u6790");

        if (llmResponse == null || !llmResponse.isSuccess() || isBlank(answer.toString()))
        {
            emitStreamFallback(callback, sequence, llmResponse);
            answer.setLength(0);
            answer.append(sanitizeAnswerText(response.getAnswer()));
        }

        response.setAnswer(sanitizeAnswerText(answer.toString()));
        response.setModelName(llmResponse == null ? response.getModelName() : llmResponse.getModelName());
        response.setLatencyMs(llmResponse == null ? response.getLatencyMs() : llmResponse.getLatencyMs());
        emitAnswerStart(callback, sequence);
        emitAnswerByChunks(callback, sequence, response.getAnswer());
        saveMessage(conversation.getId(), "assistant", response.getAnswer(), buildToolStreamContentJson(response, request),
                response.getModelName(), response.getLatencyMs(), response.isSuccess() ? 1 : 0, response.getErrorCode());
        agentConversationMapper.touchConversation(conversation.getId(), 2);
        return response;
    }

    private String buildToolNarrativePrompt(SalesAgentChatRequest request, SalesAgentChatResponse response)
    {
        JSONObject payload = new JSONObject();
        payload.put("message", request == null ? "" : request.getMessage());
        payload.put("customerId", request == null ? null : request.getCustomerId());
        payload.put("intent", response.getIntent());
        payload.put("toolName", response.getToolName());
        payload.put("toolResult", response.getToolResult());
        payload.put("draft", response.getDraft());
        return "用户刚刚问了销售跟进问题，Agent已经查到业务数据。请把数据整理成销售今天能直接执行的回答。"
                + "第一句必须给明确结论，不要用“我建议你看一下”这类空话开头。"
                + "请严格使用可读的中文文本格式，不要输出JSON，不要使用Markdown星号，不要暴露隐藏思维链。"
                + "如果是今日优先客户列表，只详说前3个客户，并按下面固定格式输出："
                + "\n结论：一句话说明今天优先跟进几位客户，以及第一优先动作。"
                + "\n\n1. 客户名｜优先级｜分数/沉默天数"
                + "\n   关键证据：只写系统提供的评分、沉默天数、状态、归属、公海、AI风险等事实。"
                + "\n   今天动作：写清动作类型、截止时间和下一步，不要只写原则。"
                + "\n   可用话术：给一段销售可以直接复制照读的话术。"
                + "\n   风险/需确认：列出必须人工确认的事项，尤其是归属、公海、联系方式、最近跟进记录。"
                + "\n\n每个客户控制在5行以内，客户之间留空行；字段没有数据就写“系统暂未提供”，不要猜测或编造。"
                + "如果用户要电话开场白、话术或外呼话术，直接输出一段完整话术，并补充1-2个备用变体。"
                + "上下文：" + payload.toJSONString();
    }

    private String buildToolStreamContentJson(SalesAgentChatResponse response, SalesAgentChatRequest request)
    {
        JSONObject content = new JSONObject();
        content.put("intent", response.getIntent());
        content.put("answer", response.getAnswer());
        content.put("toolName", response.getToolName());
        content.put("toolResult", response.getToolResult());
        content.put("customerRefs", buildCustomerReferenceJson(response, request));
        content.put("suggestions", response.getSuggestions());
        content.put("draft", response.getDraft());
        content.put("evidenceFields", response.getEvidenceFields());
        content.put("missingInfo", response.getMissingInfo());
        content.put("manualCheckItems", response.getManualCheckItems());
        content.put("riskWarnings", response.getRiskWarnings());
        content.put("confidenceLevel", response.getConfidenceLevel());
        content.put("reasoningSteps", buildReasoningStepsJson(response.getIntent(), response, request));
        return content.toJSONString();
    }

    private void emitToolResult(AgentStreamCallback callback, AtomicInteger sequence, SalesAgentChatResponse response)
    {
        Map<String, Object> data = streamPayload(sequence, "tool_result", "业务数据已读取", describeToolResult(response));
        data.put("toolName", response.getToolName());
        data.put("toolResult", response.getToolResult());
        data.put("draft", response.getDraft());
        data.put("evidenceFields", response.getEvidenceFields());
        data.put("missingInfo", response.getMissingInfo());
        data.put("manualCheckItems", response.getManualCheckItems());
        data.put("riskWarnings", response.getRiskWarnings());
        data.put("confidenceLevel", response.getConfidenceLevel());
        emit(callback, "tool_done", data);
        emit(callback, "tool_result", data);
        emit(callback, "card_ready", data);
    }

    private void emitAnswerByChunks(AgentStreamCallback callback, AtomicInteger sequence, String answer)
    {
        emitAnswerDeltas(callback, sequence, answer);
    }

    private void emitAnswerDeltas(AgentStreamCallback callback, AtomicInteger sequence, String text)
    {
        String safeText = sanitizeAnswerText(text);
        for (String delta : splitDisplayText(safeText, ANSWER_STREAM_CHUNK_SIZE))
        {
            emitAnswerDelta(callback, sequence, delta);
        }
    }

    private void emitAnalysisStep(AgentStreamCallback callback, AtomicInteger sequence, String title, String content)
    {
        String stepId = "step-" + sequence.incrementAndGet();
        emitAnalysisStepStart(callback, sequence, stepId, title);
        emitAnalysisStepDeltas(callback, sequence, stepId, title, content);
        emitAnalysisStepDone(callback, sequence, stepId, title);
    }

    private void emitAnalysisStepDeltas(AgentStreamCallback callback, AtomicInteger sequence, String stepId, String title, String content)
    {
        for (String delta : splitDisplayText(content, 8))
        {
            emitAnalysisStepDelta(callback, sequence, stepId, title, delta);
        }
    }

    private void emitAnalysisStepStart(AgentStreamCallback callback, AtomicInteger sequence, String stepId, String title)
    {
        Map<String, Object> start = streamPayload(sequence, "analysis_step_start", title, "");
        start.put("stepId", stepId);
        emit(callback, "analysis_step_start", start);
    }

    private void emitAnalysisStepDelta(AgentStreamCallback callback, AtomicInteger sequence, String stepId, String title, String content)
    {
        Map<String, Object> delta = streamPayload(sequence, "analysis_step_delta", title, content);
        delta.put("stepId", stepId);
        delta.put("delta", content);
        emit(callback, "analysis_step_delta", delta);
    }

    private void emitAnalysisStepDone(AgentStreamCallback callback, AtomicInteger sequence, String stepId, String title)
    {
        Map<String, Object> done = streamPayload(sequence, "analysis_step_done", title, "");
        done.put("stepId", stepId);
        emit(callback, "analysis_step_done", done);
    }

    private List<String> splitDisplayText(String text, int chunkSize)
    {
        if (text == null || text.isEmpty())
        {
            return Collections.emptyList();
        }
        List<String> chunks = new ArrayList<>();
        StringBuilder chunk = new StringBuilder();
        int max = Math.max(1, chunkSize);
        text.codePoints().forEach(codePoint -> {
            chunk.appendCodePoint(codePoint);
            if (chunk.codePointCount(0, chunk.length()) >= max || isDisplayPauseCodePoint(codePoint))
            {
                chunks.add(chunk.toString());
                chunk.setLength(0);
            }
        });
        if (chunk.length() > 0)
        {
            chunks.add(chunk.toString());
        }
        return chunks;
    }

    private boolean isDisplayPauseCodePoint(int codePoint)
    {
        return codePoint == '\n'
                || codePoint == '\u3002'
                || codePoint == '\uff01'
                || codePoint == '\uff1f'
                || codePoint == '\uff1b'
                || codePoint == '\uff1a'
                || codePoint == '\uff0c'
                || codePoint == '\u3001'
                || codePoint == '.'
                || codePoint == '!'
                || codePoint == '?'
                || codePoint == ';'
                || codePoint == ':'
                || codePoint == ',';
    }

    private void emitAnswerStart(AgentStreamCallback callback, AtomicInteger sequence)
    {
        emit(callback, "answer_start", streamPayload(sequence, "answer_start", "回答", ""));
    }

    private void emitAnswerDelta(AgentStreamCallback callback, AtomicInteger sequence, String delta)
    {
        String text = sanitizeAnswerText(delta);
        if (text.isEmpty())
        {
            return;
        }
        emit(callback, "answer_delta", streamPayload(sequence, "answer_delta", "回答", text, "delta", text));
    }

    private void emitStreamFallback(AgentStreamCallback callback, AtomicInteger sequence, AgentLlmResponse response)
    {
        Map<String, Object> data = streamPayload(sequence, "stream_fallback", "模型连接降级",
                response == null ? "流式模型暂时没有返回内容，正在切换为普通模型回答。"
                        : "流式模型暂时不可用，正在切换为普通模型回答。");
        data.put("errorCode", response == null ? "LLM_STREAM_EMPTY" : response.getErrorCode());
        data.put("errorMessage", response == null ? null : response.getErrorMessage());
        emit(callback, "stream_fallback", data);
    }

    private void emit(AgentStreamCallback callback, String eventName, Object data)
    {
        if (callback != null)
        {
            callback.onEvent(eventName, data);
            pauseForStreamPaint(eventName);
        }
    }

    private void pauseForStreamPaint(String eventName)
    {
        if (isBlank(eventName) || "answer_delta".equals(eventName))
        {
            return;
        }
        if (!eventName.startsWith("analysis_step") && !eventName.startsWith("tool_")
                && !"card_ready".equals(eventName) && !"stream_fallback".equals(eventName))
        {
            return;
        }
        try
        {
            Thread.sleep(ANALYSIS_STREAM_EVENT_PAUSE_MS);
        }
        catch (InterruptedException e)
        {
            Thread.currentThread().interrupt();
        }
    }

    private Map<String, Object> streamPayload(String type, String title, String content)
    {
        return streamPayload(null, type, title, content, null, null);
    }

    private Map<String, Object> streamPayload(AtomicInteger sequence, String type, String title, String content)
    {
        return streamPayload(sequence, type, title, content, null, null);
    }

    private Map<String, Object> streamPayload(AtomicInteger sequence, String type, String title, String content, String extraKey, Object extraValue)
    {
        Map<String, Object> data = new HashMap<>();
        data.put("type", type);
        data.put("title", title);
        data.put("content", content);
        data.put("timestamp", System.currentTimeMillis());
        if (sequence != null)
        {
            data.put("seq", sequence.incrementAndGet());
        }
        if (!isBlank(extraKey))
        {
            data.put(extraKey, extraValue);
        }
        return data;
    }

    private String describeIntent(String intent, SalesAgentChatRequest request)
    {
        if ("today_priority".equals(intent))
        {
            return "判断为“今日优先跟进推荐”，会优先读取客户评分、沉默时间、成交状态和公海状态。";
        }
        if ("customer_overview".equals(intent))
        {
            return "判断为“客户盘点和重点关注”，会读取当前权限范围内客户，并结合优先级模型给出重点客户。";
        }
        if ("batch_priority_todo".equals(intent))
        {
            return "判断为“批量创建重点客户待办”，会先读取今日优先客户，再为可执行客户创建或更新跟进待办。";
        }
        if ("follow_draft".equals(intent))
        {
            return "判断为“跟进内容生成”，会结合当前客户上下文生成可人工确认的草稿或话术。";
        }
        if ("customer_context".equals(intent) || (request != null && request.getCustomerId() != null))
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
        return "当前未指定客户，将根据问题类型决定是否查询业务数据；普通问答会直接调用模型回答。";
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
        if ("createPriorityTodos".equals(response.getToolName()))
        {
            return "已按今日重点客户推荐执行待办创建或更新。";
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
        if (response != null && "createPriorityTodos".equals(response.getToolName()))
        {
            return "先读取重点客户，再把可执行的下一步动作落成待办，便于员工后续补正式跟进记录。";
        }
        if (request != null && request.getCustomerId() != null)
        {
            return "基于当前客户上下文进行判断，优先使用系统已有事实，避免编造客户信息。";
        }
        return "基于问题意图决定回答方式：普通问题直接回答，销售跟进问题输出可执行建议。";
    }

    private boolean containsAny(String text, String... keywords)
    {
        if (text == null)
        {
            return false;
        }
        for (String keyword : keywords)
        {
            if (!isBlank(keyword) && text.contains(keyword.toLowerCase()))
            {
                return true;
            }
        }
        return false;
    }

    private String sanitizeAnswerText(String text)
    {
        return text == null ? "" : text.replace("*", "");
    }

    private JSONObject buildBusinessContext(SalesAgentChatRequest request)
    {
        JSONObject context = new JSONObject();
        if (request == null || request.getCustomerId() == null)
        {
            return context;
        }
        Long customerId = request.getCustomerId();
        tryPut(context, "customer", () -> salesAgentToolService.queryCustomer(customerId));
        tryPut(context, "customerAi", () -> salesAgentToolService.queryCustomerAi(customerId));
        tryPut(context, "recentFollows", () -> salesAgentToolService.queryRecentFollows(customerId, 5));
        tryPut(context, "recentAudioSummaries", () -> salesAgentToolService.queryRecentAudioSummaries(customerId, 3));
        return context;
    }

    private List<AgentMessage> loadRecentHistory(Long conversationId)
    {
        List<AgentMessage> messages = agentMessageMapper.selectByConversationId(conversationId, 8);
        if (messages == null || messages.isEmpty())
        {
            return Collections.emptyList();
        }
        Collections.reverse(messages);
        return messages;
    }

    private SalesAgentChatResponse applyJsonResponse(SalesAgentChatResponse result, JSONObject json)
    {
        String answer = json.getString("answer");
        if (isBlank(answer))
        {
            result.setSuccess(false);
            result.setErrorCode("EMPTY_ANSWER");
            result.setErrorMessage("模型返回内容为空");
            return result;
        }
        result.setSuccess(true);
        result.setAnswer(answer);
        JSONArray suggestions = json.getJSONArray("suggestions");
        if (suggestions != null)
        {
            List<String> items = new ArrayList<>();
            for (int i = 0; i < suggestions.size(); i++)
            {
                String value = suggestions.getString(i);
                if (!isBlank(value))
                {
                    items.add(value);
                }
            }
            result.setSuggestions(items);
        }
        result.setEvidenceFields(toStringList(json.getJSONArray("evidenceFields")));
        result.setMissingInfo(toStringList(json.getJSONArray("missingInfo")));
        result.setManualCheckItems(toStringList(json.getJSONArray("manualCheckItems")));
        result.setRiskWarnings(toStringList(json.getJSONArray("riskWarnings")));
        result.setConfidenceLevel(normalizeConfidenceLevel(json.getString("confidenceLevel")));
        return result;
    }

    private String buildSystemPrompt()
    {
        return "你叫起初小云，是销售跟进Agent，服务于招商/CRM销售人员，同时也是企业员工可日常使用的AI助手。"
                + "你的语气要亲切、温和、有耐心，但始终保持专业、清晰、可靠；称呼用户时自然即可，不要过度热情。"
                + "用户问身份、寒暄、通用办公、行业知识、文案撰写、计划整理等非业务问题时，要自然直接回答，不要强行套客户分析框架。"
                + "用户问销售跟进、客户推进、CRM数据、电话开场白、异议处理时，要保持销售专业性，给出可执行建议。"
                + "如果提供了businessContext，你只能基于这些字段做客户事实判断；如果没有客户上下文，也可以给通用销售方法、话术框架或请用户补充信息。"
                + "请使用简洁中文，严格输出JSON：{\"answer\":\"回答内容\",\"suggestions\":[\"可点击的追问建议\"],\"evidenceFields\":[\"依据字段\"],\"missingInfo\":[\"缺失信息\"],\"manualCheckItems\":[\"人工确认项\"],\"riskWarnings\":[\"风险提示\"],\"confidenceLevel\":\"high/medium/low\"}";
    }

    private String buildStreamingSystemPrompt()
    {
        return "你叫起初小云，是销售跟进助手，服务于招商/CRM销售人员，同时也是企业员工可日常使用的AI助手。"
                + "你的语气要亲切、温和、有耐心，但始终保持专业、清晰、可靠；回答要像靠谱同事在认真协助。"
                + "如果用户问身份、寒暄、通用办公、行业知识、文案撰写或计划整理，请自然直接回答，不要强行输出客户现状、风险点等销售结构。"
                + "如果用户问销售跟进或客户推进，请像真实销售主管一样分析客户和跟进动作，先给一句明确结论，再按业务需要分段说明。"
                + "如果用户要求电话开场白、沟通话术或外呼话术，必须结合客户上下文直接输出可复制使用的完整话术，并包含开场、关联客户情况、推进问题、异议缓冲和收口动作。"
                + "如果上下文缺少某一类信息，要直接说明“系统暂未提供”，不能编造客户事实。"
                + "不要输出JSON，不要使用Markdown星号，不要暴露隐藏思维链；只输出用户可理解、可执行的回答。";
    }

    private String buildUserPrompt(SalesAgentChatRequest request, JSONObject businessContext, List<AgentMessage> history)
    {
        JSONObject payload = new JSONObject();
        payload.put("message", request.getMessage());
        payload.put("customerId", request.getCustomerId());
        payload.put("scenario", request.getScenario());
        payload.put("businessContext", businessContext);
        payload.put("recentConversation", toHistoryJson(history));
        return "用户问题和上下文如下，请以起初小云的身份直接回答，语气亲切温和，但保持销售跟进专业性：" + payload.toJSONString();
    }

    private String buildStreamingUserPrompt(SalesAgentChatRequest request, JSONObject businessContext, List<AgentMessage> history)
    {
        JSONObject payload = new JSONObject();
        payload.put("message", request.getMessage());
        payload.put("customerId", request.getCustomerId());
        payload.put("scenario", request.getScenario());
        payload.put("businessContext", businessContext);
        payload.put("recentConversation", toHistoryJson(history));
        return "请以起初小云的身份，基于以下用户问题和业务上下文回答。"
                + "语气亲切温和，但保持专业、清晰、可执行。"
                + "如果是身份、寒暄、通用办公或行业知识问题，请直接自然回答；如果是销售跟进问题，再输出分析型回答。"
                + "如果带有customerId，必须结合businessContext里的customer、customerAi、recentFollows、recentAudioSummaries逐项分析。"
                + "如果用户在message里要求电话开场白或话术，请优先输出可直接照读的完整话术，而不是只给原则。"
                + "不要输出JSON。上下文：" + payload.toJSONString();
    }

    private String buildStreamContentJson(SalesAgentChatResponse response, String intent, SalesAgentChatRequest request)
    {
        JSONObject content = new JSONObject();
        content.put("intent", intent);
        content.put("answer", response.getAnswer());
        content.put("customerRefs", buildCustomerReferenceJson(response, request));
        content.put("suggestions", response.getSuggestions());
        content.put("evidenceFields", response.getEvidenceFields());
        content.put("missingInfo", response.getMissingInfo());
        content.put("manualCheckItems", response.getManualCheckItems());
        content.put("riskWarnings", response.getRiskWarnings());
        content.put("confidenceLevel", response.getConfidenceLevel());
        content.put("reasoningSteps", buildReasoningStepsJson(intent, response, request));
        return content.toJSONString();
    }

    private JSONArray buildReasoningStepsJson(String intent, SalesAgentChatResponse response, SalesAgentChatRequest request)
    {
        JSONArray steps = new JSONArray();
        addReasoningStep(steps, "开始分析", "正在理解你的跟进问题，并准备读取相关业务上下文。");
        addReasoningStep(steps, "识别问题意图", describeIntent(intent, request));
        addReasoningStep(steps, "准备业务上下文", describeContextScope(request));
        if (response != null && !isBlank(response.getToolName()))
        {
            addReasoningStep(steps, "业务数据已读取", describeToolResult(response));
        }
        else
        {
            addReasoningStep(steps, "整理回答思路", "正在结合当前会话和客户上下文形成销售建议。");
        }
        addReasoningStep(steps, "推导摘要", buildReasoningSummary(response, request));
        return steps;
    }

    private void addReasoningStep(JSONArray steps, String title, String content)
    {
        JSONObject step = new JSONObject();
        step.put("title", title);
        step.put("content", content);
        steps.add(step);
    }

    private List<String> defaultStreamSuggestions(SalesAgentChatRequest request)
    {
        if (request != null && request.getCustomerId() != null)
        {
            return java.util.Arrays.asList("基于这个客户生成跟进草稿", "帮我生成电话开场白");
        }
        return java.util.Arrays.asList("今天我应该优先跟进哪些客户？", "如何唤醒一个超过30天未跟进的客户？");
    }

    private JSONArray toHistoryJson(List<AgentMessage> history)
    {
        JSONArray array = new JSONArray();
        for (AgentMessage message : history)
        {
            JSONObject item = new JSONObject();
            item.put("role", message.getRole());
            item.put("content", message.getContent());
            array.add(item);
        }
        return array;
    }

    private void saveMessage(Long conversationId, String role, String content, String contentJson, String modelName, Long latencyMs, Integer success, String errorCode)
    {
        AgentMessage message = new AgentMessage();
        message.setConversationId(conversationId);
        message.setRole(role);
        message.setContent(content == null ? "" : content);
        message.setContentJson(contentJson);
        message.setModelName(modelName);
        message.setLatencyMs(latencyMs);
        message.setSuccess(success);
        message.setErrorCode(errorCode);
        message.setCreateBy(getCurrentUsername());
        agentMessageMapper.insertAgentMessage(message);
    }

    private void tryPut(JSONObject context, String key, ContextSupplier supplier)
    {
        try
        {
            Object value = supplier.get();
            if (value instanceof Map)
            {
                context.put(key, value);
            }
            else if (value instanceof List)
            {
                context.put(key, value);
            }
        }
        catch (Exception e)
        {
            context.put(key + "Error", e.getMessage());
        }
    }

    private String buildTitle(String message)
    {
        String text = message == null ? "\u65b0\u4f1a\u8bdd" : message.trim();
        if (text.length() > 30)
        {
            return text.substring(0, 30);
        }
        return text;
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

    private interface ContextSupplier
    {
        Object get();
    }

    private String resolveScenario(SalesAgentChatRequest request)
    {
        if (request != null && !isBlank(request.getScenario()))
        {
            return request.getScenario();
        }
        return "sales_agent_chat";
    }

    private boolean isBlank(String value)
    {
        return value == null || value.trim().isEmpty();
    }
}
