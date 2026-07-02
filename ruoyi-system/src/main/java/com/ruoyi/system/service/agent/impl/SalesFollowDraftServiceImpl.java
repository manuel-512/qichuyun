package com.ruoyi.system.service.agent.impl;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.system.domain.AudioAnalysisRecord;
import com.ruoyi.system.domain.agent.AgentConversation;
import com.ruoyi.system.domain.agent.AgentLlmRequest;
import com.ruoyi.system.domain.agent.AgentLlmResponse;
import com.ruoyi.system.domain.agent.AgentMessage;
import com.ruoyi.system.domain.agent.AgentResolvedPrompt;
import com.ruoyi.system.domain.agent.SalesFollowDraftRequest;
import com.ruoyi.system.domain.agent.SalesFollowDraftResponse;
import com.ruoyi.system.mapper.AgentConversationMapper;
import com.ruoyi.system.mapper.AgentMessageMapper;
import com.ruoyi.system.mapper.AudioAnalysisMapper;
import com.ruoyi.system.service.agent.IAgentLlmGateway;
import com.ruoyi.system.service.agent.IAgentPromptTemplateService;
import com.ruoyi.system.service.agent.ISalesAgentToolService;
import com.ruoyi.system.service.agent.ISalesFollowDraftService;

/**
 * Sales follow draft service.
 */
@Service
public class SalesFollowDraftServiceImpl implements ISalesFollowDraftService
{
    private static final int MAX_REQUIREMENT_LENGTH = 1000;

    @Autowired
    private IAgentLlmGateway agentLlmGateway;

    @Autowired
    private AgentConversationMapper agentConversationMapper;

    @Autowired
    private AgentMessageMapper agentMessageMapper;

    @Autowired
    private ISalesAgentToolService salesAgentToolService;

    @Autowired
    private AudioAnalysisMapper audioAnalysisMapper;

    @Autowired(required = false)
    private IAgentPromptTemplateService agentPromptTemplateService;

    @Override
    public SalesFollowDraftResponse generateDraft(SalesFollowDraftRequest request)
    {
        SalesFollowDraftResponse result = new SalesFollowDraftResponse();
        if (request == null || request.getCustomerId() == null)
        {
            result.setSuccess(false);
            result.setErrorCode("CUSTOMER_REQUIRED");
            result.setErrorMessage("\u8bf7\u5148\u9009\u62e9\u8981\u751f\u6210\u8ddf\u8fdb\u8349\u7a3f\u7684\u5ba2\u6237");
            return result;
        }
        if (request.getUserRequirement() != null && request.getUserRequirement().length() > MAX_REQUIREMENT_LENGTH)
        {
            result.setSuccess(false);
            result.setErrorCode("REQUIREMENT_TOO_LONG");
            result.setErrorMessage("\u8865\u5145\u8981\u6c42\u8fc7\u957f\uff0c\u8bf7\u63a7\u5236\u57281000\u5b57\u4ee5\u5185");
            return result;
        }

        AgentConversation conversation = resolveConversation(request);
        if (conversation == null)
        {
            result.setSuccess(false);
            result.setErrorCode("CONVERSATION_FORBIDDEN");
            result.setErrorMessage("\u4f1a\u8bdd\u4e0d\u5b58\u5728\u6216\u65e0\u6743\u8bbf\u95ee");
            return result;
        }
        result.setConversationId(conversation.getId());
        result.setConversationNo(conversation.getConversationNo());
        saveMessage(conversation.getId(), "user", buildUserVisibleRequirement(request), null, null, null, null, null);

        JSONObject businessContext = buildBusinessContext(request);
        if (Boolean.TRUE.equals(businessContext.getBoolean("contextError")))
        {
            result.setSuccess(false);
            result.setErrorCode("CONTEXT_ERROR");
            result.setErrorMessage(businessContext.getString("errorMessage"));
            saveMessage(conversation.getId(), "assistant", result.getErrorMessage(), null, null, null, 0, result.getErrorCode());
            agentConversationMapper.touchConversation(conversation.getId(), 2);
            return result;
        }

        String scenario = resolveScenario(request);
        List<AgentMessage> history = loadRecentHistory(conversation.getId());
        JSONObject promptPayload = buildUserPromptPayload(request, businessContext, history);
        AgentResolvedPrompt systemPrompt = resolvePrompt("sales_follow_draft.system", scenario,
                null, buildSystemPrompt());
        AgentResolvedPrompt userPrompt = resolvePrompt("sales_follow_draft.user", scenario,
                promptVariables(promptPayload), buildUserPrompt(promptPayload));

        AgentLlmRequest llmRequest = new AgentLlmRequest();
        llmRequest.setScenario(scenario);
        llmRequest.setSystemPrompt(systemPrompt.getContent());
        llmRequest.setUserPrompt(userPrompt.getContent());
        llmRequest.setPromptTemplateKey(joinPromptMeta(systemPrompt.getTemplateKey(), userPrompt.getTemplateKey()));
        llmRequest.setPromptTemplateVersion(joinPromptMeta(systemPrompt.getVersionNo(), userPrompt.getVersionNo()));
        llmRequest.setPromptTemplateFallback(systemPrompt.isFallback() || userPrompt.isFallback());
        llmRequest.setJsonMode(true);
        llmRequest.setTemperature(0.15D);
        llmRequest.setMaxTokens(1800);
        llmRequest.setThinkingMode("auto");

        AgentLlmResponse llmResponse = agentLlmGateway.chat(llmRequest);
        result.setModelName(llmResponse == null ? null : llmResponse.getModelName());
        result.setLatencyMs(llmResponse == null ? 0L : llmResponse.getLatencyMs());
        if (llmResponse == null || !llmResponse.isSuccess() || llmResponse.getJsonContent() == null)
        {
            result.setSuccess(false);
            result.setErrorCode(llmResponse == null ? "LLM_EMPTY" : llmResponse.getErrorCode());
            result.setErrorMessage(llmResponse == null ? "\u6a21\u578b\u6682\u65e0\u54cd\u5e94" : llmResponse.getErrorMessage());
            saveMessage(conversation.getId(), "assistant", result.getErrorMessage(), null, result.getModelName(), result.getLatencyMs(), 0, result.getErrorCode());
            agentConversationMapper.touchConversation(conversation.getId(), 2);
            return result;
        }

        SalesFollowDraftResponse response = applyJsonResponse(result, llmResponse.getJsonContent());
        if (response.isSuccess())
        {
            enforceDraftBusinessGuards(response, businessContext);
            applyDraftTrustMetadata(response, businessContext);
        }
        JSONObject contentJson = llmResponse.getJsonContent();
        contentJson.put("missingInfo", response.getMissingInfo());
        contentJson.put("manualCheckItems", response.getManualCheckItems());
        contentJson.put("confidenceLevel", response.getConfidenceLevel());
        contentJson.put("evidenceFields", response.getEvidenceFields());
        contentJson.put("risks", response.getRisks());
        contentJson.put("reasoningSteps", buildReasoningStepsJson(request));
        appendPromptMetadata(contentJson, llmResponse);
        saveMessage(conversation.getId(), "assistant", buildAssistantVisibleDraft(response), contentJson.toJSONString(), response.getModelName(), response.getLatencyMs(), response.isSuccess() ? 1 : 0, response.getErrorCode());
        agentConversationMapper.touchConversation(conversation.getId(), 2);
        return response;
    }

    private AgentConversation resolveConversation(SalesFollowDraftRequest request)
    {
        Long userId = getCurrentUserId();
        if (request.getConversationId() != null)
        {
            AgentConversation existing = agentConversationMapper.selectById(request.getConversationId());
            if (existing == null || !"active".equals(existing.getStatus()) || (existing.getUserId() != null && !existing.getUserId().equals(userId)))
            {
                return null;
            }
            if (request.getCustomerId() != null && existing.getCustomerId() == null)
            {
                existing.setCustomerId(request.getCustomerId());
                existing.setUpdateBy(getCurrentUsername());
                agentConversationMapper.updateAgentConversation(existing);
            }
            return existing;
        }

        AgentConversation conversation = new AgentConversation();
        conversation.setConversationNo("AGT-" + UUID.randomUUID().toString().replace("-", ""));
        conversation.setAgentType("sales_follow");
        conversation.setScenario(resolveScenario(request));
        conversation.setTitle("\u8ddf\u8fdb\u8349\u7a3f\u751f\u6210");
        conversation.setUserId(userId);
        conversation.setUserName(getCurrentUsername());
        conversation.setCustomerId(request.getCustomerId());
        conversation.setStatus("active");
        conversation.setMessageCount(0);
        conversation.setLastMessageTime(new Date());
        conversation.setCreateBy(getCurrentUsername());
        agentConversationMapper.insertAgentConversation(conversation);
        return conversation;
    }

    private JSONObject buildBusinessContext(SalesFollowDraftRequest request)
    {
        JSONObject context = new JSONObject();
        try
        {
            Long customerId = request.getCustomerId();
            context.put("customer", salesAgentToolService.queryCustomer(customerId));
            context.put("customerAi", salesAgentToolService.queryCustomerAi(customerId));
            context.put("recentFollows", salesAgentToolService.queryRecentFollows(customerId, 5));
            context.put("recentAudioSummaries", salesAgentToolService.queryRecentAudioSummaries(customerId, 3));
            if (request.getAudioRecordId() != null)
            {
                context.put("targetAudio", buildTargetAudioContext(request.getAudioRecordId(), customerId));
            }
            context.put("contextError", false);
        }
        catch (Exception e)
        {
            context.put("contextError", true);
            context.put("errorMessage", e.getMessage());
        }
        return context;
    }

    private JSONObject buildTargetAudioContext(Long audioRecordId, Long customerId)
    {
        JSONObject targetAudio = new JSONObject();
        AudioAnalysisRecord record = audioAnalysisMapper.selectAudioAnalysisRecordById(audioRecordId);
        if (record == null)
        {
            targetAudio.put("exists", false);
            return targetAudio;
        }
        if (record.getCustomerId() != null && customerId != null && !customerId.equals(record.getCustomerId()))
        {
            throw new IllegalArgumentException("通话记录不属于当前客户");
        }
        targetAudio.put("exists", true);
        targetAudio.put("id", record.getId());
        targetAudio.put("customerId", record.getCustomerId());
        targetAudio.put("userId", record.getUserId());
        targetAudio.put("userName", record.getUserName());
        targetAudio.put("summary", record.getSummary());
        targetAudio.put("transcriptText", truncate(record.getTranscriptText(), 4000));
        targetAudio.put("aiAnalysis", record.getAiAnalysis());
        targetAudio.put("duration", record.getDuration());
        targetAudio.put("status", record.getStatus());
        targetAudio.put("progress", record.getProgress());
        targetAudio.put("syncedToFollow", record.getSyncedToFollow());
        targetAudio.put("syncedFollowId", record.getSyncedFollowId());
        targetAudio.put("createTime", record.getCreateTime());
        return targetAudio;
    }

    private List<AgentMessage> loadRecentHistory(Long conversationId)
    {
        List<AgentMessage> messages = agentMessageMapper.selectByConversationId(conversationId, 8);
        if (messages == null)
        {
            return new ArrayList<>();
        }
        java.util.Collections.reverse(messages);
        return messages;
    }

    private SalesFollowDraftResponse applyJsonResponse(SalesFollowDraftResponse result, JSONObject json)
    {
        String draftContent = sanitizeAnswerText(json.getString("draftContent"));
        if (isBlank(draftContent))
        {
            result.setSuccess(false);
            result.setErrorCode("EMPTY_DRAFT");
            result.setErrorMessage("\u6a21\u578b\u672a\u8fd4\u56de\u6709\u6548\u8ddf\u8fdb\u8349\u7a3f");
            return result;
        }
        result.setSuccess(true);
        result.setDraftContent(draftContent);
        result.setCustomerSituation(sanitizeAnswerText(json.getString("customerSituation")));
        result.setFollowType(sanitizeAnswerText(json.getString("followType")));
        result.setNextPlan(sanitizeAnswerText(json.getString("nextPlan")));
        result.setNextFollowTimeText(sanitizeAnswerText(json.getString("nextFollowTimeText")));
        result.setSuggestedScript(sanitizeAnswerText(json.getString("suggestedScript")));
        result.setRisks(toStringList(json.getJSONArray("risks")));
        result.setEvidenceFields(toStringList(json.getJSONArray("evidenceFields")));
        result.setMissingInfo(toStringList(json.getJSONArray("missingInfo")));
        result.setManualCheckItems(toStringList(json.getJSONArray("manualCheckItems")));
        result.setConfidenceLevel(normalizeConfidenceLevel(json.getString("confidenceLevel")));
        return result;
    }

    private void enforceDraftBusinessGuards(SalesFollowDraftResponse response, JSONObject businessContext)
    {
        JSONObject customer = toJSONObject(businessContext == null ? null : businessContext.get("customer"));
        JSONObject customerAi = toJSONObject(businessContext == null ? null : businessContext.get("customerAi"));
        JSONArray recentFollows = toJSONArray(businessContext == null ? null : businessContext.get("recentFollows"));
        Integer customerStatus = intValue(customer, "customerStatus");
        Integer isInPool = intValue(customer, "isInPool");
        if (Integer.valueOf(1).equals(isInPool))
        {
            response.setDraftContent("\u5ba2\u6237\u5f53\u524d\u5728\u516c\u6d77\u6c60\uff0c\u672c\u6b21\u4e0d\u5efa\u8bae\u76f4\u63a5\u5199\u5165\u5bf9\u5ba2\u89e6\u8fbe\u7ed3\u8bba\u3002\u5148\u5728CRM\u786e\u8ba4\u662f\u5426\u53ef\u8ba4\u9886\u6216\u5df2\u5206\u914d\u7ed9\u5f53\u524d\u9500\u552e\uff0c\u6743\u9650\u786e\u8ba4\u540e\u518d\u5b89\u6392\u5f53\u65e5\u590d\u8054\u3002");
            response.setFollowType("\u5176\u4ed6");
            response.setNextPlan("\u5148\u5b8c\u6210\u516c\u6d77\u8ba4\u9886\u6216\u786e\u8ba4\u5206\u914d\u6743\u9650\uff1b\u786e\u8ba4\u540e\u518d\u6839\u636e\u6700\u8fd1\u8ddf\u8fdb\u8bb0\u5f55\u5b89\u6392\u7535\u8bdd\u6216\u5fae\u4fe1\u590d\u8054\u3002");
            response.setNextFollowTimeText("\u6743\u9650\u786e\u8ba4\u540e\u5f53\u5929");
            response.setSuggestedScript("\u5185\u90e8\u5904\u7406\uff1a\u8bf7\u5148\u786e\u8ba4\u8be5\u5ba2\u6237\u662f\u5426\u53ef\u8ba4\u9886\u6216\u5df2\u5206\u914d\uff1b\u5bf9\u5ba2\u8054\u7cfb\u8bdd\u672f\u9700\u5728\u6743\u9650\u786e\u8ba4\u540e\u518d\u4f7f\u7528\u3002");
            addUnique(response.getRisks(), "\u516c\u6d77\u5ba2\u6237\u89e6\u8fbe\u524d\u9700\u786e\u8ba4\u8ba4\u9886\u6216\u5206\u914d\u6743\u9650");
            addUnique(response.getEvidenceFields(), "customer.isInPool");
            addUnique(response.getManualCheckItems(), "先确认客户是否可认领或已分配给当前销售");
            return;
        }
        if (Integer.valueOf(2).equals(customerStatus))
        {
            response.setDraftContent("\u5ba2\u6237\u5df2\u6210\u4ea4\uff0c\u672c\u6b21\u5efa\u8bae\u8bb0\u5f55\u4e3a\u4ea4\u4ed8/\u7ef4\u62a4\u578b\u56de\u8bbf\uff0c\u786e\u8ba4\u5ba2\u6237\u5f53\u524d\u4f7f\u7528\u60c5\u51b5\u3001\u6ee1\u610f\u5ea6\u548c\u662f\u5426\u5b58\u5728\u590d\u8d2d\u6216\u8f6c\u4ecb\u673a\u4f1a\u3002");
            response.setFollowType(isBlank(response.getFollowType()) ? "\u7535\u8bdd" : response.getFollowType());
            response.setNextPlan("\u5b8c\u6210\u6210\u4ea4\u540e\u56de\u8bbf\uff0c\u8bb0\u5f55\u6ee1\u610f\u5ea6\u3001\u4ea4\u4ed8\u95ee\u9898\u548c\u6f5c\u5728\u590d\u8d2d/\u8f6c\u4ecb\u7ebf\u7d22\u3002");
            response.setSuggestedScript("\u60a8\u597d\uff0c\u6211\u60f3\u56de\u8bbf\u4e00\u4e0b\u76ee\u524d\u4f7f\u7528/\u4ea4\u4ed8\u60c5\u51b5\uff0c\u770b\u770b\u8fd8\u6709\u6ca1\u6709\u9700\u8981\u6211\u4eec\u914d\u5408\u4f18\u5316\u7684\u5730\u65b9\uff0c\u4e5f\u987a\u4fbf\u786e\u8ba4\u540e\u7eed\u662f\u5426\u6709\u65b0\u9700\u6c42\u3002");
            addUnique(response.getRisks(), "\u5df2\u6210\u4ea4\u5ba2\u6237\u4e0d\u5efa\u8bae\u4f7f\u7528\u62d3\u5c55\u578b\u903c\u5355\u8bdd\u672f");
            addUnique(response.getEvidenceFields(), "customer.customerStatus");
            addUnique(response.getManualCheckItems(), "确认本次跟进应归类为回访、维护、复购或转介绍");
            return;
        }
        if (isHighRisk(customerAi))
        {
            addUnique(response.getRisks(), "\u5ba2\u6237AI\u98ce\u9669\u8f83\u9ad8\uff0c\u9700\u5148\u6838\u5bf9\u98ce\u9669\u539f\u56e0\u548c\u6700\u8fd1\u4e00\u6b21\u6c9f\u901a");
            addUnique(response.getManualCheckItems(), "触达前核对AI风险原因和最近一次客户反馈");
            if (isBlank(response.getSuggestedScript()) || containsAny(response.getSuggestedScript(), "\u903c\u5355", "\u7acb\u5373\u6210\u4ea4", "\u4eca\u5929\u6210\u4ea4"))
            {
                response.setSuggestedScript("\u60a8\u597d\uff0c\u6211\u8fd9\u8fb9\u770b\u5230\u4e4b\u524d\u6709\u8fc7\u6c9f\u901a\u8bb0\u5f55\uff0c\u4eca\u5929\u5148\u4e0d\u6253\u6270\u60a8\u505a\u51b3\u5b9a\uff0c\u4e3b\u8981\u662f\u60f3\u786e\u8ba4\u4e00\u4e0b\u76ee\u524d\u9700\u6c42\u662f\u5426\u8fd8\u5728\uff0c\u54ea\u4e9b\u70b9\u9700\u8981\u6211\u8fd9\u8fb9\u91cd\u65b0\u68b3\u7406\u3002");
            }
            addUnique(response.getEvidenceFields(), "customerAi.riskLevel");
        }
        if (recentFollows == null || recentFollows.isEmpty())
        {
            addUnique(response.getRisks(), "\u7cfb\u7edf\u6682\u672a\u67e5\u5230\u6700\u8fd1\u8ddf\u8fdb\u8bb0\u5f55\uff0c\u9700\u5148\u5efa\u7acb\u9996\u6b21\u6709\u6548\u6c9f\u901a");
            addUnique(response.getMissingInfo(), "缺少最近跟进记录");
            if (isBlank(response.getNextPlan()))
            {
                response.setNextPlan("\u5148\u8865\u5168\u5ba2\u6237\u80cc\u666f\u548c\u8054\u7cfb\u4fe1\u606f\uff0c\u5b8c\u6210\u9996\u6b21\u6709\u6548\u89e6\u8fbe\u540e\u518d\u5224\u65ad\u5ba2\u6237\u9636\u6bb5\u3002");
            }
        }
    }

    private void applyDraftTrustMetadata(SalesFollowDraftResponse response, JSONObject businessContext)
    {
        JSONObject customer = toJSONObject(businessContext == null ? null : businessContext.get("customer"));
        JSONObject customerAi = toJSONObject(businessContext == null ? null : businessContext.get("customerAi"));
        JSONArray recentFollows = toJSONArray(businessContext == null ? null : businessContext.get("recentFollows"));
        JSONArray recentAudioSummaries = toJSONArray(businessContext == null ? null : businessContext.get("recentAudioSummaries"));
        JSONObject targetAudio = toJSONObject(businessContext == null ? null : businessContext.get("targetAudio"));

        if (!customer.isEmpty())
        {
            addUnique(response.getEvidenceFields(), "customer");
        }
        if (Boolean.TRUE.equals(customerAi.getBoolean("exists")))
        {
            addUnique(response.getEvidenceFields(), "customerAi");
        }
        else
        {
            addUnique(response.getMissingInfo(), "缺少客户AI画像");
        }
        if (recentFollows != null && !recentFollows.isEmpty())
        {
            addUnique(response.getEvidenceFields(), "recentFollows");
        }
        if (recentAudioSummaries != null && !recentAudioSummaries.isEmpty())
        {
            addUnique(response.getEvidenceFields(), "recentAudioSummaries");
        }
        if (Boolean.TRUE.equals(targetAudio.getBoolean("exists")))
        {
            addUnique(response.getEvidenceFields(), "targetAudio");
        }
        if (isBlank(customer.getString("intention")))
        {
            addUnique(response.getMissingInfo(), "缺少客户意向字段");
        }
        if (isBlank(customer.getString("requiredArea")) && isBlank(customer.getString("area")))
        {
            addUnique(response.getMissingInfo(), "缺少面积或空间需求");
        }
        if (response.getManualCheckItems().isEmpty() && !response.getRisks().isEmpty())
        {
            addUnique(response.getManualCheckItems(), "正式写入前核对风险提示和客户最新反馈");
        }
        response.setConfidenceLevel(resolveDraftConfidenceLevel(response, customerAi, recentFollows));
    }

    private String resolveDraftConfidenceLevel(SalesFollowDraftResponse response, JSONObject customerAi, JSONArray recentFollows)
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

    private List<String> toStringList(JSONArray array)
    {
        List<String> list = new ArrayList<>();
        if (array == null)
        {
            return list;
        }
        for (int i = 0; i < array.size(); i++)
        {
            String value = sanitizeAnswerText(array.getString(i));
            if (!isBlank(value))
            {
                list.add(value);
            }
        }
        return list;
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

    private boolean isHighRisk(JSONObject customerAi)
    {
        String riskLevel = customerAi == null ? null : customerAi.getString("riskLevel");
        return "high".equalsIgnoreCase(riskLevel);
    }

    private void addUnique(List<String> values, String value)
    {
        String text = sanitizeAnswerText(value);
        if (values == null || isBlank(text))
        {
            return;
        }
        String normalized = text.replaceAll("\\s+", "");
        for (String existing : values)
        {
            if (existing != null && existing.replaceAll("\\s+", "").equals(normalized))
            {
                return;
            }
        }
        values.add(text);
    }

    private boolean containsAny(String text, String... keywords)
    {
        if (text == null || keywords == null)
        {
            return false;
        }
        for (String keyword : keywords)
        {
            if (!isBlank(keyword) && text.contains(keyword))
            {
                return true;
            }
        }
        return false;
    }

    private String buildSystemPrompt()
    {
        return "你叫起初小云，是销售跟进Agent，现在只能生成待人工确认的跟进草稿，绝不能表示已经写入正式跟进记录。你的语气要亲切温和，但草稿内容必须保持专业、清晰、可执行。你必须只根据businessContext中的客户、AI画像、历史跟进、录音摘要和targetAudio目标通话生成内容，不要编造未提供的事实，不要使用Markdown星号。如果存在targetAudio，必须优先使用该次通话的summary、aiAnalysis和transcriptText推导下一步跟进。请严格输出JSON：{\"draftContent\":\"跟进内容草稿\",\"customerSituation\":\"客户情况摘要\",\"followType\":\"电话/微信/上门/其他\",\"nextPlan\":\"下一步跟进计划\",\"nextFollowTimeText\":\"建议下次跟进时间\",\"suggestedScript\":\"建议话术\",\"risks\":[\"需人工核对的风险\"],\"evidenceFields\":[\"依据字段\"]}";
    }

    private String normalizeConfidenceLevel(String value)
    {
        if ("high".equals(value) || "medium".equals(value) || "low".equals(value))
        {
            return value;
        }
        return null;
    }

    private JSONObject buildUserPromptPayload(SalesFollowDraftRequest request, JSONObject businessContext, List<AgentMessage> history)
    {
        JSONObject payload = new JSONObject();
        payload.put("customerId", request.getCustomerId());
        payload.put("scenario", request.getScenario());
        payload.put("audioRecordId", request.getAudioRecordId());
        payload.put("userRequirement", request.getUserRequirement());
        payload.put("businessContext", businessContext);
        payload.put("recentConversation", toHistoryJson(history));
        return payload;
    }

    private String buildUserPrompt(JSONObject payload)
    {
        return "\u8bf7\u57fa\u4e8e\u4ee5\u4e0b\u7ed3\u6784\u5316\u4e0a\u4e0b\u6587\u751f\u6210\u4e00\u4efd\u53ef\u590d\u5236\u3001\u53ef\u4eba\u5de5\u4fee\u6539\u7684\u9500\u552e\u8ddf\u8fdb\u8349\u7a3f\uff1a" + payload.toJSONString();
    }

    private AgentResolvedPrompt resolvePrompt(String templateKey, String scenario, Map<String, Object> variables, String fallback)
    {
        if (agentPromptTemplateService == null)
        {
            return AgentResolvedPrompt.fallback(templateKey, scenario, fallback);
        }
        return agentPromptTemplateService.resolve(templateKey, scenario, variables, fallback);
    }

    private Map<String, Object> promptVariables(JSONObject payload)
    {
        Map<String, Object> variables = new HashMap<>();
        variables.put("payload", payload == null ? "" : payload.toJSONString());
        return variables;
    }

    private String joinPromptMeta(String left, String right)
    {
        if (isBlank(left))
        {
            return right;
        }
        if (isBlank(right))
        {
            return left;
        }
        return left + "," + right;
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

    private JSONArray buildReasoningStepsJson(SalesFollowDraftRequest request)
    {
        JSONArray steps = new JSONArray();
        addReasoningStep(steps, "开始分析", "正在理解草稿生成要求，并准备读取客户业务上下文。");
        addReasoningStep(steps, "识别问题意图", request != null && request.getAudioRecordId() != null
                ? "判断为“基于通话生成跟进草稿”，会优先使用目标通话内容。"
                : "判断为“生成跟进草稿”，会结合客户画像和最近互动生成可人工确认的内容。");
        addReasoningStep(steps, "准备业务上下文", "已读取客户资料、AI画像、最近跟进和通话摘要作为草稿依据。");
        addReasoningStep(steps, "推导摘要", "先确认客户当前阶段和最近互动，再组织跟进内容、下一步计划和建议话术。");
        return steps;
    }

    private void addReasoningStep(JSONArray steps, String title, String content)
    {
        JSONObject step = new JSONObject();
        step.put("title", title);
        step.put("content", content);
        steps.add(step);
    }

    private void appendPromptMetadata(JSONObject contentJson, AgentLlmResponse llmResponse)
    {
        if (contentJson == null || llmResponse == null)
        {
            return;
        }
        if (!isBlank(llmResponse.getPromptTemplateKey()))
        {
            contentJson.put("promptTemplateKey", llmResponse.getPromptTemplateKey());
        }
        if (!isBlank(llmResponse.getPromptTemplateVersion()))
        {
            contentJson.put("promptTemplateVersion", llmResponse.getPromptTemplateVersion());
        }
        contentJson.put("promptTemplateFallback", llmResponse.isPromptTemplateFallback());
    }

    private String buildUserVisibleRequirement(SalesFollowDraftRequest request)
    {
        String requirement = request.getUserRequirement();
        if (isBlank(requirement))
        {
            requirement = "\u8bf7\u57fa\u4e8e\u5f53\u524d\u5ba2\u6237\u4e0a\u4e0b\u6587\u751f\u6210\u8ddf\u8fdb\u8349\u7a3f";
        }
        return "\u751f\u6210\u8ddf\u8fdb\u8349\u7a3f\uff1a" + requirement;
    }

    private String buildAssistantVisibleDraft(SalesFollowDraftResponse response)
    {
        if (!response.isSuccess())
        {
            return response.getErrorMessage();
        }
        StringBuilder builder = new StringBuilder();
        builder.append("\u5df2\u751f\u6210\u8ddf\u8fdb\u8349\u7a3f\uff08\u672a\u5199\u5165\u6b63\u5f0f\u8ddf\u8fdb\u8bb0\u5f55\uff09\n\n");
        builder.append(response.getDraftContent());
        if (!isBlank(response.getNextPlan()))
        {
            builder.append("\n\n\u4e0b\u4e00\u6b65\uff1a").append(response.getNextPlan());
        }
        if (!isBlank(response.getSuggestedScript()))
        {
            builder.append("\n\n\u5efa\u8bae\u8bdd\u672f\uff1a").append(response.getSuggestedScript());
        }
        return builder.toString();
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

    private String resolveScenario(SalesFollowDraftRequest request)
    {
        if (request != null && !isBlank(request.getScenario()))
        {
            return request.getScenario();
        }
        return "sales_follow_draft";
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

    private String sanitizeAnswerText(String value)
    {
        return value == null ? null : value.replace("*", "");
    }

    private String truncate(String value, int maxLength)
    {
        if (value == null || value.length() <= maxLength)
        {
            return value;
        }
        return value.substring(0, maxLength) + "...";
    }
}
