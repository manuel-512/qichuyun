package com.ruoyi.system.service.agent.impl;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.common.core.redis.RedisCache;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.system.domain.CustomerAiAnalysis;
import com.ruoyi.system.domain.CustomerInfo;
import com.ruoyi.system.domain.agent.AgentActionLog;
import com.ruoyi.system.domain.agent.AgentLlmRequest;
import com.ruoyi.system.domain.agent.AgentLlmResponse;
import com.ruoyi.system.domain.agent.AgentResolvedPrompt;
import com.ruoyi.system.domain.agent.SalesPriorityRecommendation;
import com.ruoyi.system.mapper.AgentActionLogMapper;
import com.ruoyi.system.mapper.CustomerAiAnalysisMapper;
import com.ruoyi.system.mapper.CustomerInfoMapper;
import com.ruoyi.system.service.agent.IAgentLlmGateway;
import com.ruoyi.system.service.agent.IAgentPromptTemplateService;
import com.ruoyi.system.service.agent.ISalesAgentRecommendationService;
import com.ruoyi.system.service.helper.CustomerVisibilityHelper;

/**
 * Rule recall + optional LLM rerank recommendation service.
 */
@Service
public class SalesAgentRecommendationServiceImpl implements ISalesAgentRecommendationService
{
    private static final int DEFAULT_LIMIT = 10;
    private static final int MAX_LIMIT = 50;
    private static final int LLM_CANDIDATE_LIMIT = 50;
    private static final int POOL_PRIORITY_SCORE_CAP = 49;
    private static final int TODAY_PRIORITY_LLM_TIMEOUT_SECONDS = 12;
    private static final long RECENT_ADOPTION_DEDUP_HOURS = 24L;
    private static final long RECENT_ADOPTION_PENDING_HOURS = 72L;
    private static final long STALE_ADOPTION_PENDING_HOURS = 14L * 24L;
    private static final long IGNORE_SUPPRESS_HOURS = 24L;
    private static final long IGNORE_DOWNRANK_HOURS = 7L * 24L;
    private static final String CACHE_KEY_PREFIX = "sales_agent:today_priority:v4:";

    @Autowired
    private CustomerInfoMapper customerInfoMapper;

    @Autowired
    private CustomerAiAnalysisMapper customerAiAnalysisMapper;

    @Autowired(required = false)
    private AgentActionLogMapper agentActionLogMapper;

    @Autowired
    private CustomerVisibilityHelper customerVisibilityHelper;

    @Autowired
    private IAgentLlmGateway agentLlmGateway;

    @Autowired(required = false)
    private RedisCache redisCache;

    @Autowired(required = false)
    private IAgentPromptTemplateService agentPromptTemplateService;

    @Override
    public List<SalesPriorityRecommendation> recommendTodayPriority(int limit)
    {
        return recommendTodayPriority(limit, false);
    }

    @Override
    public List<SalesPriorityRecommendation> recommendTodayPriority(int limit, boolean refresh)
    {
        int normalizedLimit = normalizeLimit(limit);
        String cacheKey = buildTodayCacheKey(normalizedLimit);
        if (!refresh)
        {
            List<SalesPriorityRecommendation> cached = getCachedRecommendations(cacheKey);
            if (cached != null)
            {
                polishRecommendationDisplayText(cached);
                return cached;
            }
        }

        List<SalesPriorityRecommendation> ruleSorted = buildRuleSortedRecommendations();
        if (ruleSorted.isEmpty())
        {
            return Collections.emptyList();
        }

        List<SalesPriorityRecommendation> result;
        List<SalesPriorityRecommendation> candidates = new ArrayList<>(ruleSorted.subList(0, Math.min(LLM_CANDIDATE_LIMIT, ruleSorted.size())));
        if (isLlmAvailable())
        {
            List<SalesPriorityRecommendation> llmResult = tryLlmRerank(candidates, normalizedLimit);
            if (!llmResult.isEmpty())
            {
                result = llmResult;
            }
            else
            {
                result = topNWithSource(ruleSorted, normalizedLimit, "fallback_rule");
            }
        }
        else
        {
            result = topNWithSource(ruleSorted, normalizedLimit, "rule_only");
        }
        polishRecommendationDisplayText(result);
        cacheRecommendations(cacheKey, result);
        return result;
    }

    @SuppressWarnings("unchecked")
    private List<SalesPriorityRecommendation> getCachedRecommendations(String cacheKey)
    {
        if (redisCache == null)
        {
            return null;
        }
        try
        {
            Object value = redisCache.getCacheObject(cacheKey);
            if (value instanceof List)
            {
                return (List<SalesPriorityRecommendation>) value;
            }
        }
        catch (Exception e)
        {
            return null;
        }
        return null;
    }

    private void cacheRecommendations(String cacheKey, List<SalesPriorityRecommendation> result)
    {
        if (redisCache == null || result == null || result.isEmpty())
        {
            return;
        }
        try
        {
            redisCache.setCacheObject(cacheKey, result, secondsUntilTomorrow(), TimeUnit.SECONDS);
        }
        catch (Exception e)
        {
            // Redis cache is an acceleration layer only; recommendation generation should not fail because of cache errors.
        }
    }

    private List<SalesPriorityRecommendation> buildRuleSortedRecommendations()
    {
        CustomerInfo query = new CustomerInfo();
        customerVisibilityHelper.applyScopedCustomerFilter(query);
        List<CustomerInfo> customers = customerInfoMapper.selectCustomerInfoList(query);
        if (customers == null || customers.isEmpty())
        {
            return Collections.emptyList();
        }

        Long currentUserId = getCurrentUserId();
        List<SalesPriorityRecommendation> recommendations = new ArrayList<>();
        for (CustomerInfo customer : customers)
        {
            if (customer == null || customer.getId() == null || isClosedCustomer(customer))
            {
                continue;
            }
            AgentActionLog latestAdopted = findLatestAdoptedAction(currentUserId, customer.getId());
            AgentActionLog latestIgnored = findLatestIgnoredAction(currentUserId, customer.getId());
            if (shouldSuppressByIgnore(latestIgnored, latestAdopted))
            {
                continue;
            }
            CustomerAiAnalysis analysis = customerAiAnalysisMapper.selectByCustomerId(customer.getId());
            recommendations.add(buildRecommendation(customer, analysis, latestAdopted, latestIgnored));
        }
        recommendations.sort(Comparator
                .comparing(SalesPriorityRecommendation::getPriorityScore, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(SalesPriorityRecommendation::getDaysSinceLastFollow, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(SalesPriorityRecommendation::getCustomerId, Comparator.nullsLast(Comparator.naturalOrder())));
        return recommendations;
    }

    private List<SalesPriorityRecommendation> tryLlmRerank(List<SalesPriorityRecommendation> candidates, int limit)
    {
        JSONObject promptPayload = buildRerankUserPayload(candidates, limit);
        AgentResolvedPrompt systemPrompt = resolvePrompt("sales_agent_today_priority_rerank.system", "today_priority",
                null, buildRerankSystemPrompt());
        AgentResolvedPrompt userPrompt = resolvePrompt("sales_agent_today_priority_rerank.user", "today_priority",
                promptVariables(promptPayload), buildRerankUserPrompt(promptPayload));

        AgentLlmRequest request = new AgentLlmRequest();
        request.setScenario("today_priority_rerank");
        request.setSystemPrompt(systemPrompt.getContent());
        request.setUserPrompt(userPrompt.getContent());
        request.setPromptTemplateKey(joinPromptMeta(systemPrompt.getTemplateKey(), userPrompt.getTemplateKey()));
        request.setPromptTemplateVersion(joinPromptMeta(systemPrompt.getVersionNo(), userPrompt.getVersionNo()));
        request.setPromptTemplateFallback(systemPrompt.isFallback() || userPrompt.isFallback());
        request.setJsonMode(true);
        request.setMaxTokens(1800);
        request.setTemperature(0.1D);
        request.setThinkingMode("disabled");
        request.setReasoningEffort("low");
        request.setTimeoutSeconds(TODAY_PRIORITY_LLM_TIMEOUT_SECONDS);
        request.setMaxRetries(0);

        AgentLlmResponse response = agentLlmGateway.chat(request);
        if (response == null || !response.isSuccess() || response.getJsonContent() == null)
        {
            return Collections.emptyList();
        }
        return validateAndApplyLlmResult(candidates, response.getJsonContent(), limit);
    }

    private List<SalesPriorityRecommendation> validateAndApplyLlmResult(List<SalesPriorityRecommendation> candidates, JSONObject json, int limit)
    {
        JSONArray items = json.getJSONArray("items");
        if (items == null || items.isEmpty())
        {
            return Collections.emptyList();
        }
        Map<Long, SalesPriorityRecommendation> candidateMap = new LinkedHashMap<>();
        for (SalesPriorityRecommendation candidate : candidates)
        {
            candidateMap.put(candidate.getCustomerId(), candidate);
        }

        List<SalesPriorityRecommendation> result = new ArrayList<>();
        Set<Long> usedIds = new HashSet<>();
        for (int i = 0; i < items.size() && result.size() < candidates.size(); i++)
        {
            JSONObject item = items.getJSONObject(i);
            Long customerId = item.getLong("customerId");
            if (customerId == null || usedIds.contains(customerId) || !candidateMap.containsKey(customerId))
            {
                continue;
            }
            SalesPriorityRecommendation recommendation = candidateMap.get(customerId);
            applyLlmItem(recommendation, item);
            recommendation.setRecommendationSource("llm_rerank");
            enforceBusinessGuards(recommendation);
            result.add(recommendation);
            usedIds.add(customerId);
        }
        if (result.isEmpty())
        {
            return Collections.emptyList();
        }
        for (SalesPriorityRecommendation candidate : candidates)
        {
            if (result.size() >= candidates.size()) break;
            if (!usedIds.contains(candidate.getCustomerId()))
            {
                candidate.setRecommendationSource("fallback_rule");
                enforceBusinessGuards(candidate);
                result.add(candidate);
            }
        }
        result.sort(Comparator.comparing(this::isPoolRecommendation));
        return result.subList(0, Math.min(limit, result.size()));
    }

    private void applyLlmItem(SalesPriorityRecommendation recommendation, JSONObject item)
    {
        String reason = item.getString("reason");
        if (!isBlank(reason))
        {
            String displayReason = cleanRecommendationDisplayText(reason);
            if (isBlank(displayReason))
            {
                displayReason = buildReadableReason(recommendation);
            }
            recommendation.setLlmReason(displayReason);
            recommendation.getReasons().add(0, displayReason);
        }
        String risk = item.getString("risk");
        if (!isBlank(risk))
        {
            addDisplayText(recommendation.getRisks(), risk);
        }
        String nextAction = item.getString("nextAction");
        if (!isBlank(nextAction))
        {
            recommendation.setNextAction(nextAction);
        }
        String conclusion = item.getString("conclusion");
        if (!isBlank(conclusion))
        {
            recommendation.setConclusion(conclusion);
        }
        String actionType = item.getString("actionType");
        if (!isBlank(actionType))
        {
            recommendation.setActionType(actionType);
        }
        String actionDeadlineText = item.getString("actionDeadlineText");
        if (!isBlank(actionDeadlineText))
        {
            recommendation.setActionDeadlineText(actionDeadlineText);
        }
        String suggestedScript = item.getString("suggestedScript");
        if (!isBlank(suggestedScript))
        {
            recommendation.setSuggestedScript(suggestedScript);
        }
        String priorityLevel = item.getString("priorityLevel");
        if ("high".equals(priorityLevel) || "medium".equals(priorityLevel) || "low".equals(priorityLevel))
        {
            recommendation.setPriorityLevel(priorityLevel);
        }
        JSONArray evidence = item.getJSONArray("evidence");
        if (evidence != null)
        {
            List<String> evidenceFields = new ArrayList<>();
            for (int i = 0; i < evidence.size(); i++)
            {
                String value = evidence.getString(i);
                if (isAllowedLlmEvidenceField(value))
                {
                    evidenceFields.add(value);
                }
            }
            for (String evidenceField : evidenceFields)
            {
                addEvidence(recommendation, evidenceField);
            }
        }
        JSONArray manualCheckItems = item.getJSONArray("manualCheckItems");
        if (manualCheckItems != null)
        {
            for (int i = 0; i < manualCheckItems.size(); i++)
            {
                addManualCheckItem(recommendation, cleanRecommendationDisplayText(manualCheckItems.getString(i)));
            }
        }
    }

    private void polishRecommendationDisplayText(List<SalesPriorityRecommendation> recommendations)
    {
        if (recommendations == null || recommendations.isEmpty())
        {
            return;
        }
        for (SalesPriorityRecommendation recommendation : recommendations)
        {
            if (recommendation == null)
            {
                continue;
            }
            String readableReason = buildReadableReason(recommendation);
            recommendation.setReasons(cleanDisplayList(recommendation.getReasons(), readableReason));
            recommendation.setRisks(cleanDisplayList(recommendation.getRisks(), null));
            recommendation.setManualCheckItems(cleanDisplayList(recommendation.getManualCheckItems(), null));
            recommendation.setMissingInfo(cleanDisplayList(recommendation.getMissingInfo(), null));
            String llmReason = cleanRecommendationDisplayText(recommendation.getLlmReason());
            if (isBlank(llmReason) && recommendation.getReasons() != null && !recommendation.getReasons().isEmpty())
            {
                llmReason = recommendation.getReasons().get(0);
            }
            recommendation.setLlmReason(llmReason);
            if (isBlank(recommendation.getConclusion()))
            {
                recommendation.setConclusion(resolveConclusion(recommendation));
            }
            if (isBlank(recommendation.getNextAction()))
            {
                recommendation.setNextAction(resolveNextAction(recommendation));
            }
            if (isBlank(recommendation.getConfidenceLevel()))
            {
                recommendation.setConfidenceLevel(resolveConfidenceLevel(recommendation));
            }
        }
    }

    private List<String> cleanDisplayList(List<String> values, String fallback)
    {
        List<String> result = new ArrayList<>();
        if (values != null)
        {
            for (String value : values)
            {
                addDisplayText(result, value);
            }
        }
        addDisplayText(result, fallback);
        return result;
    }

    private void addDisplayText(List<String> values, String value)
    {
        if (values == null)
        {
            return;
        }
        String cleaned = cleanRecommendationDisplayText(value);
        if (isBlank(cleaned))
        {
            return;
        }
        String normalized = cleaned.replaceAll("\\s+", "");
        for (String existing : values)
        {
            if (existing != null && existing.replaceAll("\\s+", "").equals(normalized))
            {
                return;
            }
        }
        values.add(cleaned);
    }

    private String cleanRecommendationDisplayText(String value)
    {
        if (isBlank(value))
        {
            return null;
        }
        String text = value.trim().replaceAll("\\s+", " ");
        text = text.replaceAll("(?i)输入显示[:：][^。；;]*[。；;]\\s*", "");
        text = text.replaceAll("(?i)(ruleScore|ruleLevel|aiScore|aiLevel|riskLevel|daysSinceLastFollow|isInPool|customerStatus)\\s*=\\s*[^,，。；;]+[,，；;]?\\s*", "");
        text = text.replaceAll("(?i)规则风险[:：]\\s*", "");
        text = text.replaceAll("^[,，。；;\\s]+|[,，。；;\\s]+$", "");
        if (text.matches("(?i).*(ruleScore|ruleLevel|daysSinceLastFollow|isInPool|customerStatus)\\s*=.*"))
        {
            return null;
        }
        return text.length() > 160 ? text.substring(0, 160) + "..." : text;
    }

    private String buildReadableReason(SalesPriorityRecommendation recommendation)
    {
        if (recommendation == null)
        {
            return null;
        }
        List<String> parts = new ArrayList<>();
        if (recommendation.getAiScore() != null)
        {
            parts.add("AI评分" + recommendation.getAiScore() + "分" + (isBlank(recommendation.getAiLevel()) ? "" : "（" + recommendation.getAiLevel() + "级）"));
        }
        Long silentDays = recommendation.getSilentDays() != null ? recommendation.getSilentDays() : recommendation.getDaysSinceLastFollow();
        if (silentDays != null)
        {
            if (silentDays >= 30)
            {
                parts.add("已沉默" + silentDays + "天，需要优先复联");
            }
            else if (silentDays >= 7)
            {
                parts.add("已" + silentDays + "天未跟进，需要安排触达");
            }
            else
            {
                parts.add("最近" + silentDays + "天内有跟进记录，可延续上次沟通推进");
            }
        }
        if (Integer.valueOf(1).equals(recommendation.getCustomerStatus()))
        {
            parts.add("客户处于跟进阶段");
        }
        else if (Integer.valueOf(0).equals(recommendation.getCustomerStatus()))
        {
            parts.add("客户未成交，仍可继续判断需求");
        }
        if (Integer.valueOf(1).equals(recommendation.getIsInPool()))
        {
            parts.add("当前在公海池，触达前需先确认认领或分配");
        }
        if ("high".equalsIgnoreCase(recommendation.getRiskLevel()))
        {
            parts.add("AI风险较高，触达前先核对风险原因");
        }
        if (parts.isEmpty())
        {
            parts.add("系统已根据客户状态、跟进间隔和AI画像生成今日跟进建议");
        }
        return String.join("；", parts);
    }

    private void addEvidence(SalesPriorityRecommendation recommendation, String evidence)
    {
        if (recommendation == null || isBlank(evidence) || recommendation.getEvidenceFields().contains(evidence))
        {
            return;
        }
        recommendation.getEvidenceFields().add(evidence);
    }

    private void addManualCheckItem(SalesPriorityRecommendation recommendation, String item)
    {
        if (recommendation == null || isBlank(item) || recommendation.getManualCheckItems().contains(item))
        {
            return;
        }
        recommendation.getManualCheckItems().add(item);
    }

    private SalesPriorityRecommendation buildRecommendation(CustomerInfo customer, CustomerAiAnalysis analysis,
            AgentActionLog latestAdopted, AgentActionLog latestIgnored)
    {
        SalesPriorityRecommendation recommendation = new SalesPriorityRecommendation();
        recommendation.setRecommendationSource("rule_only");
        recommendation.setCustomerId(customer.getId());
        recommendation.setCustomerName(customer.getCustomerName());
        recommendation.setOwnerId(customer.getOwnerId());
        recommendation.setOwnerName(customer.getOwnerName());
        recommendation.setCustomerStatus(customer.getCustomerStatus());
        recommendation.setIsInPool(customer.getIsInPool());
        recommendation.setLastFollowTime(customer.getLastFollowTime());
        Long silentDays = resolveSilentDays(customer);
        recommendation.setDaysSinceLastFollow(silentDays);
        recommendation.setSilentDays(silentDays);
        addEvidence(recommendation, "daysSinceLastFollow");
        addEvidence(recommendation, "customerStatus");
        addEvidence(recommendation, "isInPool");
        if (analysis != null)
        {
            addEvidence(recommendation, "customerAi.aiScore");
            addEvidence(recommendation, "customerAi.riskLevel");
        }

        int score = 0;
        score += applyAiScore(recommendation, analysis);
        score += applyFollowRecencyScore(recommendation, customer);
        score += applyCustomerStatusScore(recommendation, customer);
        score += applyValueScore(recommendation, customer);
        score += applyPoolScore(recommendation, customer);

        int ruleScore = applyBusinessScoreCaps(recommendation, customer, clamp(score, 0, 100));
        recommendation.setRuleScore(ruleScore);
        recommendation.setPriorityScore(ruleScore);
        applyAdoptionFeedback(recommendation, customer, latestAdopted);
        applyIgnoredFeedback(recommendation, latestIgnored, latestAdopted);
        int finalScore = applyBusinessScoreCaps(recommendation, customer, clamp(nullToZero(recommendation.getPriorityScore()), 0, 100));
        recommendation.setPriorityScore(finalScore);
        recommendation.setPriorityLevel(resolvePriorityLevel(finalScore));
        recommendation.setConclusion(resolveConclusion(recommendation));
        recommendation.setActionType(resolveActionType(recommendation));
        recommendation.setActionDeadlineText(resolveActionDeadlineText(recommendation));
        recommendation.setNextAction(resolveNextAction(recommendation));
        recommendation.setSuggestedScript(resolveSuggestedScript(customer, recommendation));
        applyManualCheckItems(recommendation, analysis);
        applyRecommendationTrustMetadata(recommendation, customer, analysis);
        return recommendation;
    }

    private AgentActionLog findLatestAdoptedAction(Long currentUserId, Long customerId)
    {
        if (agentActionLogMapper == null || currentUserId == null || customerId == null)
        {
            return null;
        }
        try
        {
            return agentActionLogMapper.selectLatestAdoptedActionByUserAndCustomer(currentUserId, customerId);
        }
        catch (Exception e)
        {
            return null;
        }
    }

    private AgentActionLog findLatestIgnoredAction(Long currentUserId, Long customerId)
    {
        if (agentActionLogMapper == null || currentUserId == null || customerId == null)
        {
            return null;
        }
        try
        {
            return agentActionLogMapper.selectLatestIgnoredActionByUserAndCustomer(currentUserId, customerId);
        }
        catch (Exception e)
        {
            return null;
        }
    }

    private boolean shouldSuppressByIgnore(AgentActionLog latestIgnored, AgentActionLog latestAdopted)
    {
        Date ignoredTime = resolveActionTime(latestIgnored);
        if (ignoredTime == null || hoursSince(ignoredTime) > IGNORE_SUPPRESS_HOURS)
        {
            return false;
        }
        Date adoptedTime = resolveAdoptedTime(latestAdopted);
        return adoptedTime == null || !ignoredTime.before(adoptedTime);
    }

    private void applyAdoptionFeedback(SalesPriorityRecommendation recommendation, CustomerInfo customer, AgentActionLog latestAction)
    {
        Date adoptedTime = resolveAdoptedTime(latestAction);
        if (recommendation == null || latestAction == null || adoptedTime == null)
        {
            return;
        }
        recommendation.setLatestAdoptedTime(adoptedTime);
        addEvidence(recommendation, "agentAction.adoptedTime");

        if (isFollowClosedAfterAdoption(customer, adoptedTime))
        {
            recommendation.setAdoptionFeedbackStatus("closed_after_adoption");
            addDisplayText(recommendation.getReasons(), "\u5df2\u91c7\u7eb3\u8fc7Agent\u5efa\u8bae\uff0c\u4e14\u4e4b\u540e\u5df2\u6709\u6b63\u5f0f\u8ddf\u8fdb\u8bb0\u5f55");
            addEvidence(recommendation, "customer.lastFollowTime");
            return;
        }

        long hours = hoursSince(adoptedTime);
        if (hours <= RECENT_ADOPTION_DEDUP_HOURS)
        {
            recommendation.setAdoptionFeedbackStatus("adopted_today_pending");
            recommendation.setPriorityScore(Math.min(nullToZero(recommendation.getPriorityScore()), 59));
            addDisplayText(recommendation.getReasons(), "\u4eca\u5929\u5df2\u91c7\u7eb3\u8fc7Agent\u5efa\u8bae\uff0c\u5148\u786e\u8ba4\u5f85\u529e\u6216\u6267\u884c\u72b6\u6001");
            addManualCheckItem(recommendation, "\u4eca\u5929\u5df2\u91c7\u7eb3\u8fc7Agent\u5efa\u8bae\uff0c\u5148\u786e\u8ba4\u662f\u5426\u5df2\u6267\u884c\uff0c\u907f\u514d\u91cd\u590d\u89e6\u8fbe");
            return;
        }
        if (hours <= RECENT_ADOPTION_PENDING_HOURS)
        {
            recommendation.setAdoptionFeedbackStatus("adopted_recent_pending");
            recommendation.setPriorityScore(clamp(nullToZero(recommendation.getPriorityScore()) + 6, 0, 100));
            addDisplayText(recommendation.getReasons(), "\u8fd13\u5929\u5df2\u91c7\u7eb3\u5efa\u8bae\uff0c\u4f46\u6682\u672a\u770b\u5230\u540e\u7eed\u8ddf\u8fdb\u8bb0\u5f55");
            addManualCheckItem(recommendation, "\u786e\u8ba4\u5df2\u91c7\u7eb3\u7684Agent\u5efa\u8bae\u662f\u5426\u5df2\u6267\u884c\uff0c\u82e5\u5df2\u6267\u884c\u8bf7\u8865\u5f55\u8ddf\u8fdb");
            return;
        }
        if (hours <= STALE_ADOPTION_PENDING_HOURS)
        {
            recommendation.setAdoptionFeedbackStatus("adopted_stale_pending");
            recommendation.setPriorityScore(clamp(nullToZero(recommendation.getPriorityScore()) + 10, 0, 100));
            addDisplayText(recommendation.getReasons(), "\u5df2\u91c7\u7eb3\u5efa\u8bae\u4f46\u8ddf\u8fdb\u95ed\u73af\u672a\u5b8c\u6210\uff0c\u9700\u8981\u590d\u6838\u5ba2\u6237\u5f53\u524d\u8fdb\u5ea6");
            addManualCheckItem(recommendation, "\u6838\u5bf9\u8fd1\u671fAgent\u91c7\u7eb3\u5185\u5bb9\u548c\u5ba2\u6237\u6700\u65b0\u8ddf\u8fdb\u72b6\u6001");
        }
    }

    private void applyIgnoredFeedback(SalesPriorityRecommendation recommendation, AgentActionLog latestIgnored, AgentActionLog latestAdopted)
    {
        Date ignoredTime = resolveActionTime(latestIgnored);
        if (recommendation == null || ignoredTime == null)
        {
            return;
        }
        Date adoptedTime = resolveAdoptedTime(latestAdopted);
        if (adoptedTime != null && ignoredTime.before(adoptedTime))
        {
            return;
        }
        long hours = hoursSince(ignoredTime);
        if (hours > IGNORE_DOWNRANK_HOURS)
        {
            return;
        }
        recommendation.setLatestIgnoredTime(ignoredTime);
        addEvidence(recommendation, "agentAction.ignoredTime");
        recommendation.setPriorityScore(Math.min(nullToZero(recommendation.getPriorityScore()), 39));
        recommendation.setPriorityLevel("low");
        recommendation.setAdoptionFeedbackStatus("ignored_recent");
        String reasonText = extractFeedbackReasonText(latestIgnored);
        String reasonSuffix = isBlank(reasonText) ? "" : "\uff0c\u539f\u56e0\uff1a" + reasonText;
        addDisplayText(recommendation.getReasons(), "\u8fd17\u5929\u5df2\u6807\u8bb0\u6682\u4e0d\u8ddf\u8fdb" + reasonSuffix + "\uff0c\u4ec5\u5728\u6709\u65b0\u7ebf\u7d22\u65f6\u518d\u590d\u6838");
        addManualCheckItem(recommendation, "\u7528\u6237\u8fd1\u671f\u5df2\u6807\u8bb0\u6682\u4e0d\u8ddf\u8fdb" + reasonSuffix + "\uff0c\u5982\u5ba2\u6237\u6709\u65b0\u53cd\u9988\u518d\u6062\u590d\u63a8\u8350");
    }

    private String extractFeedbackReasonText(AgentActionLog latestIgnored)
    {
        if (latestIgnored == null || isBlank(latestIgnored.getActionContent()))
        {
            return null;
        }
        try
        {
            JSONObject json = JSONObject.parseObject(latestIgnored.getActionContent());
            String text = json.getString("feedbackReasonText");
            if (!isBlank(text))
            {
                return text.trim();
            }
            return feedbackReasonLabel(json.getString("feedbackReason"));
        }
        catch (Exception e)
        {
            return null;
        }
    }

    private String feedbackReasonLabel(String reason)
    {
        if ("already_contacted".equals(reason)) return "\u5df2\u8054\u7cfb\u8fc7";
        if ("customer_paused".equals(reason)) return "\u5ba2\u6237\u6682\u7f13";
        if ("data_inaccurate".equals(reason)) return "\u8d44\u6599\u4e0d\u51c6";
        if ("duplicate_recommendation".equals(reason)) return "\u91cd\u590d\u63a8\u8350";
        if ("ownership_unclear".equals(reason)) return "\u5f52\u5c5e\u4e0d\u6e05";
        if ("low_value".equals(reason)) return "\u6682\u65e0\u4ef7\u503c";
        return null;
    }

    private void applyRecommendationTrustMetadata(SalesPriorityRecommendation recommendation, CustomerInfo customer, CustomerAiAnalysis analysis)
    {
        if (recommendation == null || customer == null)
        {
            return;
        }
        if (analysis == null)
        {
            addDisplayText(recommendation.getMissingInfo(), "缺少客户AI画像，优先级主要来自规则评分");
        }
        if (customer.getLastFollowTime() == null)
        {
            addDisplayText(recommendation.getMissingInfo(), "缺少最近有效跟进时间");
        }
        if (isBlank(customer.getIntention()))
        {
            addDisplayText(recommendation.getMissingInfo(), "缺少客户意向字段");
        }
        if (customer.getRequiredArea() == null && customer.getArea() == null)
        {
            addDisplayText(recommendation.getMissingInfo(), "缺少面积或空间需求");
        }
        recommendation.setConfidenceLevel(resolveConfidenceLevel(recommendation));
    }

    private String resolveConfidenceLevel(SalesPriorityRecommendation recommendation)
    {
        if (recommendation == null)
        {
            return "low";
        }
        boolean hasAi = recommendation.getAiScore() != null || !isBlank(recommendation.getAiLevel());
        boolean hasFollow = recommendation.getLastFollowTime() != null || recommendation.getDaysSinceLastFollow() != null;
        boolean needsManualCheck = recommendation.getManualCheckItems() != null && !recommendation.getManualCheckItems().isEmpty();
        boolean hasMissingInfo = recommendation.getMissingInfo() != null && !recommendation.getMissingInfo().isEmpty();
        if (hasAi && hasFollow && !needsManualCheck && !hasMissingInfo)
        {
            return "high";
        }
        if (hasAi || hasFollow)
        {
            return "medium";
        }
        return "low";
    }

    private int applyAiScore(SalesPriorityRecommendation recommendation, CustomerAiAnalysis analysis)
    {
        if (analysis == null)
        {
            recommendation.getReasons().add("\u6682\u65e0AI\u8bc4\u5206\uff0c\u5efa\u8bae\u5148\u8865\u5145\u8ddf\u8fdb\u4fe1\u606f");
            return 8;
        }
        recommendation.setAiScore(analysis.getAiScore());
        recommendation.setAiLevel(analysis.getAiLevel());
        recommendation.setRiskLevel(analysis.getRiskLevel());
        if (analysis.getAiScore() != null)
        {
            int score = Math.min(40, Math.max(0, Math.round(analysis.getAiScore() * 0.4f)));
            recommendation.getReasons().add("AI\u8bc4\u5206" + analysis.getAiScore() + "\u5206");
            return score;
        }
        String level = analysis.getAiLevel();
        if ("A".equalsIgnoreCase(level))
        {
            recommendation.getReasons().add("AI\u7b49\u7ea7A\uff0c\u4f18\u5148\u63a8\u8fdb");
            return 40;
        }
        if ("B".equalsIgnoreCase(level))
        {
            recommendation.getReasons().add("AI\u7b49\u7ea7B\uff0c\u5efa\u8bae\u6301\u7eed\u63a8\u8fdb");
            return 30;
        }
        if ("C".equalsIgnoreCase(level))
        {
            return 18;
        }
        return 8;
    }

    private int applyFollowRecencyScore(SalesPriorityRecommendation recommendation, CustomerInfo customer)
    {
        Long days = recommendation.getDaysSinceLastFollow();
        if (days == null && customer.getLastFollowTime() == null)
        {
            recommendation.getRisks().add("\u6682\u65e0\u8ddf\u8fdb\u8bb0\u5f55");
            recommendation.getReasons().add("\u5ba2\u6237\u5c1a\u672a\u5f62\u6210\u6709\u6548\u8ddf\u8fdb\u8bb0\u5f55");
            return 35;
        }
        if (days == null)
        {
            return 10;
        }
        if (days >= 30)
        {
            recommendation.getRisks().add("\u8d85\u8fc730\u5929\u672a\u8ddf\u8fdb");
            recommendation.getReasons().add("\u5ba2\u6237\u6c89\u9ed8\u65f6\u95f4\u8f83\u957f\uff0c\u9700\u8981\u590d\u8054");
            return 30;
        }
        if (days >= 14)
        {
            recommendation.getRisks().add("\u8d85\u8fc714\u5929\u672a\u8ddf\u8fdb");
            return 24;
        }
        if (days >= 7)
        {
            recommendation.getReasons().add("\u8d85\u8fc77\u5929\u672a\u8ddf\u8fdb");
            return 16;
        }
        if (days >= 3)
        {
            return 8;
        }
        return 3;
    }

    private int applyCustomerStatusScore(SalesPriorityRecommendation recommendation, CustomerInfo customer)
    {
        Integer status = customer.getCustomerStatus();
        if (status == null)
        {
            return 5;
        }
        if (status == 1)
        {
            recommendation.getReasons().add("\u5ba2\u6237\u5904\u4e8e\u610f\u5411\u9636\u6bb5");
            return 15;
        }
        if (status == 2)
        {
            recommendation.getRisks().add("\u5ba2\u6237\u5df2\u6210\u4ea4\uff0c\u901a\u5e38\u4e0d\u4f5c\u4e3a\u4eca\u65e5\u62d3\u5c55\u4f18\u5148\u9879");
            return -60;
        }
        return 6;
    }

    private int applyValueScore(SalesPriorityRecommendation recommendation, CustomerInfo customer)
    {
        BigDecimal outputValue = customer.getOutputValue();
        if (outputValue != null)
        {
            if (outputValue.compareTo(new BigDecimal("5000")) >= 0)
            {
                recommendation.getReasons().add("\u5ba2\u6237\u4ea7\u503c\u89c4\u6a21\u8f83\u9ad8");
                return 15;
            }
            if (outputValue.compareTo(new BigDecimal("1000")) >= 0)
            {
                return 10;
            }
        }
        BigDecimal area = customer.getRequiredArea() != null ? customer.getRequiredArea() : customer.getArea();
        if (area != null && area.compareTo(new BigDecimal("5000")) >= 0)
        {
            recommendation.getReasons().add("\u5ba2\u6237\u9762\u79ef\u9700\u6c42\u8f83\u5927");
            return 8;
        }
        return 0;
    }

    private int applyPoolScore(SalesPriorityRecommendation recommendation, CustomerInfo customer)
    {
        if (customer.getIsInPool() != null && customer.getIsInPool() == 1)
        {
            recommendation.getRisks().add("\u5ba2\u6237\u5f53\u524d\u5728\u516c\u6d77\u6c60\uff0c\u9700\u5148\u8ba4\u9886\u6216\u786e\u8ba4\u5206\u914d\u540e\u518d\u590d\u8054");
            return -20;
        }
        return 0;
    }

    private int applyBusinessScoreCaps(SalesPriorityRecommendation recommendation, CustomerInfo customer, int score)
    {
        if (isPoolCustomer(customer) && score > POOL_PRIORITY_SCORE_CAP)
        {
            addDisplayText(recommendation.getReasons(), "\u516c\u6d77\u5ba2\u6237\u53ef\u4f5c\u4e3a\u590d\u8054\u7ebf\u7d22\uff0c\u4f46\u9700\u5148\u5b8c\u6210\u8ba4\u9886");
            return POOL_PRIORITY_SCORE_CAP;
        }
        return score;
    }

    private String buildRerankSystemPrompt()
    {
        return "你叫起初小云，是销售跟进优先级分析助手。你只能基于输入候选客户字段判断，不允许编造事实。你的表达要亲切温和，但判断必须专业、清晰、可靠。你的任务是在候选客户内重排今日优先跟进Top N，并输出严格JSON。硬性规则：已成交客户不属于今日拓展优先项，公海池客户必须先认领或确认分配后才能复联，不能仅因AI评分高或沉默时间长就提升为高优先级。排序可以综合客户意向、沉默天数、客户价值、风险、已有AI评分和规则分，但不能返回候选集以外的客户ID。";
    }

    private JSONObject buildRerankUserPayload(List<SalesPriorityRecommendation> candidates, int limit)
    {
        JSONObject payload = new JSONObject();
        payload.put("topN", limit);
        JSONArray array = new JSONArray();
        for (SalesPriorityRecommendation candidate : candidates)
        {
            JSONObject item = new JSONObject();
            item.put("customerId", candidate.getCustomerId());
            item.put("customerName", candidate.getCustomerName());
            item.put("ruleScore", candidate.getPriorityScore());
            item.put("ruleLevel", candidate.getPriorityLevel());
            item.put("ruleReasons", candidate.getReasons());
            item.put("ruleRisks", candidate.getRisks());
            item.put("aiScore", candidate.getAiScore());
            item.put("aiLevel", candidate.getAiLevel());
            item.put("riskLevel", candidate.getRiskLevel());
            item.put("daysSinceLastFollow", candidate.getDaysSinceLastFollow());
            item.put("customerStatus", candidate.getCustomerStatus());
            item.put("isInPool", candidate.getIsInPool());
            item.put("latestAdoptedTime", candidate.getLatestAdoptedTime());
            item.put("latestIgnoredTime", candidate.getLatestIgnoredTime());
            item.put("adoptionFeedbackStatus", candidate.getAdoptionFeedbackStatus());
            array.add(item);
        }
        payload.put("candidates", array);
        return payload;
    }

    private String buildRerankUserPrompt(JSONObject payload)
    {
        return "\u8bf7\u4ece candidates \u5185\u9009\u62e9\u5e76\u91cd\u6392\u4eca\u65e5\u4f18\u5148\u8ddf\u8fdb\u5ba2\u6237\uff0c\u8f93\u51fa\u683c\u5f0f\u5fc5\u987b\u4e3a\uff1a{\"items\":[{\"customerId\":\u5ba2\u6237ID,\"priorityLevel\":\"high|medium|low\",\"conclusion\":\"\u4e00\u53e5\u8bdd\u7ed3\u8bba\uff0c\u76f4\u63a5\u8bf4\u4eca\u5929\u600e\u4e48\u5904\u7406\",\"reason\":\"\u5fc5\u987b\u5f15\u7528\u8f93\u5165\u8bc1\u636e\uff0c\u4f46\u8981\u5199\u6210\u9500\u552e\u770b\u5f97\u61c2\u7684\u4e2d\u6587\u4e1a\u52a1\u8868\u8fbe\",\"evidence\":[\"\u8bc1\u636e\u5b57\u6bb5\"],\"risk\":\"\u98ce\u9669\uff0c\u6ca1\u6709\u5219\u4e3a\u7a7a\",\"actionType\":\"\u7535\u8bdd\u63a8\u8fdb/\u5fae\u4fe1\u89e6\u8fbe/\u786e\u8ba4\u5f52\u5c5e/\u9996\u6b21\u6709\u6548\u6c9f\u901a\",\"actionDeadlineText\":\"\u4eca\u5929\u4e0b\u73ed\u524d/\u672c\u5468\u5185/\u89e6\u8fbe\u524d\",\"nextAction\":\"\u4e0b\u4e00\u6b65\u52a8\u4f5c\",\"suggestedScript\":\"\u9500\u552e\u53ef\u76f4\u63a5\u7167\u8bfb\u7684\u8bdd\u672f\",\"manualCheckItems\":[\"\u9700\u8981\u4eba\u5de5\u786e\u8ba4\u7684\u9879\"]}]}\u3002reason、risk、conclusion \u4e0d\u8981\u8f93\u51fa ruleScore=、daysSinceLastFollow=、isInPool= \u8fd9\u7c7b\u82f1\u6587\u5b57\u6bb5\u6216\u8c03\u8bd5\u4e32\uff0c\u8981\u8f6c\u6210\u201cAI\u8bc4\u5206X\u5206\u201d\u3001\u201c\u5df2\u6c89\u9ed8X\u5929\u201d\u3001\u201c\u5728\u516c\u6d77\u6c60\u9700\u5148\u8ba4\u9886\u201d\u8fd9\u7c7b\u53ef\u76f4\u63a5\u5c55\u793a\u7684\u8868\u8fbe\u3002\u8f93\u5165\u6570\u636e\uff1a" + payload.toJSONString();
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

    private boolean isLlmAvailable()
    {
        try
        {
            Map<String, Object> status = agentLlmGateway.getStatus();
            return status != null && Boolean.TRUE.equals(status.get("available"));
        }
        catch (Exception e)
        {
            return false;
        }
    }

    private List<SalesPriorityRecommendation> topNWithSource(List<SalesPriorityRecommendation> recommendations, int limit, String source)
    {
        int size = Math.min(limit, recommendations.size());
        List<SalesPriorityRecommendation> result = new ArrayList<>();
        for (int i = 0; i < size; i++)
        {
            SalesPriorityRecommendation item = recommendations.get(i);
            item.setRecommendationSource(source);
            result.add(item);
        }
        return result;
    }

    private Long resolveSilentDays(CustomerInfo customer)
    {
        if (customer.getDaysSinceLastFollow() != null)
        {
            return customer.getDaysSinceLastFollow();
        }
        Date lastFollowTime = customer.getLastFollowTime();
        if (lastFollowTime == null)
        {
            return null;
        }
        long diff = System.currentTimeMillis() - lastFollowTime.getTime();
        return Math.max(0L, diff / (24L * 60L * 60L * 1000L));
    }

    private Date resolveAdoptedTime(AgentActionLog actionLog)
    {
        if (actionLog == null)
        {
            return null;
        }
        return actionLog.getAdoptedTime() != null ? actionLog.getAdoptedTime() : actionLog.getCreateTime();
    }

    private Date resolveActionTime(AgentActionLog actionLog)
    {
        if (actionLog == null)
        {
            return null;
        }
        return actionLog.getCreateTime() != null ? actionLog.getCreateTime() : actionLog.getAdoptedTime();
    }

    private boolean isFollowClosedAfterAdoption(CustomerInfo customer, Date adoptedTime)
    {
        return customer != null
            && customer.getLastFollowTime() != null
            && adoptedTime != null
            && !customer.getLastFollowTime().before(adoptedTime);
    }

    private long hoursSince(Date time)
    {
        if (time == null)
        {
            return Long.MAX_VALUE;
        }
        long diff = Math.max(0L, System.currentTimeMillis() - time.getTime());
        return diff / (60L * 60L * 1000L);
    }

    private String resolvePriorityLevel(Integer score)
    {
        if (score == null || score < 40) return "low";
        if (score < 70) return "medium";
        return "high";
    }

    private String resolveConclusion(SalesPriorityRecommendation recommendation)
    {
        if (Integer.valueOf(1).equals(recommendation.getIsInPool()))
        {
            return "先确认归属或完成认领，再安排复联。";
        }
        if ("high".equalsIgnoreCase(recommendation.getPriorityLevel()))
        {
            return "今天优先推进，建议电话触达并明确下一步。";
        }
        if ("medium".equalsIgnoreCase(recommendation.getPriorityLevel()))
        {
            return "本周内完成一次有效触达，更新客户当前进度。";
        }
        return "保持轻量触达，先补齐客户状态和跟进信息。";
    }

    private String resolveActionType(SalesPriorityRecommendation recommendation)
    {
        if (Integer.valueOf(1).equals(recommendation.getIsInPool()))
        {
            return "确认归属";
        }
        if (recommendation.getRisks().contains("\u6682\u65e0\u8ddf\u8fdb\u8bb0\u5f55"))
        {
            return "首次有效沟通";
        }
        if ("high".equalsIgnoreCase(recommendation.getPriorityLevel()))
        {
            return "电话推进";
        }
        if ("medium".equalsIgnoreCase(recommendation.getPriorityLevel()))
        {
            return "电话/微信触达";
        }
        return "轻量触达";
    }

    private String resolveActionDeadlineText(SalesPriorityRecommendation recommendation)
    {
        if (Integer.valueOf(1).equals(recommendation.getIsInPool()))
        {
            return "触达前";
        }
        if ("high".equalsIgnoreCase(recommendation.getPriorityLevel()))
        {
            return "今天下班前";
        }
        if ("medium".equalsIgnoreCase(recommendation.getPriorityLevel()))
        {
            return "本周内";
        }
        return "下次日程空档";
    }

    private void applyManualCheckItems(SalesPriorityRecommendation recommendation, CustomerAiAnalysis analysis)
    {
        if (Integer.valueOf(1).equals(recommendation.getIsInPool()))
        {
            addManualCheckItem(recommendation, "确认客户是否已认领或已分配给当前销售");
        }
        if (recommendation.getDaysSinceLastFollow() == null)
        {
            addManualCheckItem(recommendation, "补齐首次有效跟进记录后再判断客户阶段");
        }
        if (analysis == null)
        {
            addManualCheckItem(recommendation, "当前客户暂无AI画像，建议先补充关键需求信息");
        }
        if (analysis != null && "high".equalsIgnoreCase(analysis.getRiskLevel()))
        {
            addManualCheckItem(recommendation, "触达前先查看AI风险原因，避免使用不匹配话术");
        }
    }

    private String resolveNextAction(SalesPriorityRecommendation recommendation)
    {
        if (Integer.valueOf(1).equals(recommendation.getIsInPool()))
        {
            return "\u5148\u5b8c\u6210\u516c\u6d77\u8ba4\u9886\u6216\u786e\u8ba4\u5206\u914d\u6743\u9650\uff0c\u518d\u5b89\u6392\u5f53\u65e5\u7535\u8bdd\u590d\u8054";
        }
        if (recommendation.getRisks().contains("\u6682\u65e0\u8ddf\u8fdb\u8bb0\u5f55"))
        {
            return "\u5148\u7535\u8bdd\u5efa\u7acb\u9996\u6b21\u6709\u6548\u6c9f\u901a\uff0c\u5e76\u8865\u5145\u5ba2\u6237\u9700\u6c42\u753b\u50cf";
        }
        Long days = recommendation.getDaysSinceLastFollow();
        if (days != null && days >= 14)
        {
            return "\u4eca\u5929\u4f18\u5148\u7535\u8bdd\u590d\u8054\uff0c\u786e\u8ba4\u5ba2\u6237\u5f53\u524d\u9009\u5740/\u5165\u56ed\u8fdb\u5ea6";
        }
        if ("A".equalsIgnoreCase(recommendation.getAiLevel()) || (recommendation.getPriorityScore() != null && recommendation.getPriorityScore() >= 70))
        {
            return "\u4eca\u5929\u5b89\u6392\u91cd\u70b9\u8ddf\u8fdb\uff0c\u63a8\u8fdb\u5230\u4e0b\u4e00\u6b65\u9762\u8c08\u6216\u65b9\u6848\u786e\u8ba4";
        }
        return "\u4fdd\u6301\u8f7b\u91cf\u89e6\u8fbe\uff0c\u66f4\u65b0\u5ba2\u6237\u610f\u5411\u548c\u4e0b\u4e00\u6b21\u8ddf\u8fdb\u65f6\u95f4";
    }

    private String resolveSuggestedScript(CustomerInfo customer, SalesPriorityRecommendation recommendation)
    {
        String name = customer.getCustomerName() == null ? "\u60a8" : customer.getCustomerName();
        if (recommendation.getDaysSinceLastFollow() == null || recommendation.getDaysSinceLastFollow() >= 14)
        {
            return "\u60a8\u597d\uff0c" + name + "\uff0c\u4e4b\u524d\u6c9f\u901a\u8fc7\u7684\u9009\u5740/\u5165\u56ed\u9700\u6c42\u6211\u8fd9\u8fb9\u60f3\u548c\u60a8\u540c\u6b65\u4e00\u4e0b\u6700\u65b0\u53ef\u5339\u914d\u8d44\u6e90\uff0c\u65b9\u4fbf\u4eca\u5929\u7b80\u5355\u786e\u8ba4\u4e0b\u76ee\u524d\u8fdb\u5c55\u5417\uff1f";
        }
        return "\u60a8\u597d\uff0c" + name + "\uff0c\u6211\u6839\u636e\u60a8\u4e4b\u524d\u53cd\u9988\u7684\u9700\u6c42\u6574\u7406\u4e86\u4e0b\u4e00\u6b65\u5efa\u8bae\uff0c\u60f3\u548c\u60a8\u786e\u8ba4\u51e0\u4e2a\u5173\u952e\u70b9\uff0c\u65b9\u4fbf\u7ee7\u7eed\u63a8\u8fdb\u5339\u914d\u3002";
    }

    private String buildTodayCacheKey(int limit)
    {
        return CACHE_KEY_PREFIX + getCurrentUserId() + ":" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + ":" + limit;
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

    private void enforceBusinessGuards(SalesPriorityRecommendation recommendation)
    {
        if (recommendation == null)
        {
            return;
        }
        enforceAdoptionFeedbackGuards(recommendation);
        if (isPoolRecommendation(recommendation))
        {
            if (recommendation.getPriorityScore() != null && recommendation.getPriorityScore() > POOL_PRIORITY_SCORE_CAP)
            {
                recommendation.setPriorityScore(POOL_PRIORITY_SCORE_CAP);
            }
            if ("high".equalsIgnoreCase(recommendation.getPriorityLevel()))
            {
                recommendation.setPriorityLevel("medium");
            }
            if (!recommendation.getRisks().contains("\u5ba2\u6237\u5f53\u524d\u5728\u516c\u6d77\u6c60\uff0c\u9700\u5148\u8ba4\u9886\u6216\u786e\u8ba4\u5206\u914d\u540e\u518d\u590d\u8054"))
            {
                recommendation.getRisks().add("\u5ba2\u6237\u5f53\u524d\u5728\u516c\u6d77\u6c60\uff0c\u9700\u5148\u8ba4\u9886\u6216\u786e\u8ba4\u5206\u914d\u540e\u518d\u590d\u8054");
            }
            recommendation.setNextAction("\u5148\u5b8c\u6210\u516c\u6d77\u8ba4\u9886\u6216\u786e\u8ba4\u5206\u914d\u6743\u9650\uff0c\u518d\u5b89\u6392\u5f53\u65e5\u7535\u8bdd\u590d\u8054");
        }
    }

    private void enforceAdoptionFeedbackGuards(SalesPriorityRecommendation recommendation)
    {
        if (!"adopted_today_pending".equals(recommendation.getAdoptionFeedbackStatus()))
        {
            return;
        }
        if (recommendation.getPriorityScore() != null && recommendation.getPriorityScore() > 59)
        {
            recommendation.setPriorityScore(59);
        }
        if ("high".equalsIgnoreCase(recommendation.getPriorityLevel()))
        {
            recommendation.setPriorityLevel("medium");
        }
        addManualCheckItem(recommendation, "\u4eca\u5929\u5df2\u91c7\u7eb3\u8fc7Agent\u5efa\u8bae\uff0c\u5148\u786e\u8ba4\u662f\u5426\u5df2\u6267\u884c\uff0c\u907f\u514d\u91cd\u590d\u89e6\u8fbe");
    }

    private int secondsUntilTomorrow()
    {
        long seconds = Duration.between(java.time.LocalDateTime.now(), LocalDate.now().plusDays(1).atStartOfDay(ZoneId.systemDefault()).toLocalDateTime()).getSeconds();
        return (int) Math.max(60L, Math.min(seconds, 24L * 60L * 60L));
    }

    private int normalizeLimit(int limit)
    {
        if (limit <= 0) return DEFAULT_LIMIT;
        return Math.min(limit, MAX_LIMIT);
    }

    private int clamp(int value, int min, int max)
    {
        return Math.max(min, Math.min(max, value));
    }

    private int nullToZero(Integer value)
    {
        return value == null ? 0 : value;
    }

    private boolean isClosedCustomer(CustomerInfo customer)
    {
        return Integer.valueOf(2).equals(customer.getCustomerStatus());
    }

    private boolean isPoolCustomer(CustomerInfo customer)
    {
        return Integer.valueOf(1).equals(customer.getIsInPool());
    }

    private boolean isPoolRecommendation(SalesPriorityRecommendation recommendation)
    {
        return Integer.valueOf(1).equals(recommendation.getIsInPool());
    }

    private boolean isAllowedLlmEvidenceField(String evidence)
    {
        if (isBlank(evidence))
        {
            return false;
        }
        String field = evidence.trim();
        return "daysSinceLastFollow".equals(field)
            || "silentDays".equals(field)
            || "customerStatus".equals(field)
            || "isInPool".equals(field)
            || "outputValue".equals(field)
            || "requiredArea".equals(field)
            || "area".equals(field)
            || "customer.lastFollowTime".equals(field)
            || "customerAi.aiScore".equals(field)
            || "customerAi.aiLevel".equals(field)
            || "customerAi.riskLevel".equals(field)
            || "aiScore".equals(field)
            || "aiLevel".equals(field)
            || "riskLevel".equals(field)
            || "agentAction.adoptedTime".equals(field)
            || "agentAction.ignoredTime".equals(field);
    }

    private boolean isBlank(String value)
    {
        return value == null || value.trim().isEmpty();
    }
}
