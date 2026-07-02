package com.ruoyi.system.service.agent.impl;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.system.domain.CustomerAiAnalysis;
import com.ruoyi.system.domain.CustomerInfo;
import com.ruoyi.system.domain.agent.AgentLlmRequest;
import com.ruoyi.system.domain.agent.AgentLlmResponse;
import com.ruoyi.system.domain.agent.SalesSilentCustomerRecommendation;
import com.ruoyi.system.mapper.CustomerAiAnalysisMapper;
import com.ruoyi.system.mapper.CustomerInfoMapper;
import com.ruoyi.system.service.agent.IAgentLlmGateway;
import com.ruoyi.system.service.agent.ISalesAgentSilentCustomerService;
import com.ruoyi.system.service.helper.CustomerVisibilityHelper;

/**
 * 沉默客户唤醒服务实现。
 */
@Service
public class SalesAgentSilentCustomerServiceImpl implements ISalesAgentSilentCustomerService
{
    @Autowired
    private CustomerInfoMapper customerInfoMapper;

    @Autowired
    private CustomerAiAnalysisMapper customerAiAnalysisMapper;

    @Autowired
    private CustomerVisibilityHelper customerVisibilityHelper;

    @Autowired
    private IAgentLlmGateway agentLlmGateway;

    @Override
    public List<SalesSilentCustomerRecommendation> recommendSilentCustomers(Integer days, Integer limit, Boolean refresh)
    {
        int silentDaysThreshold = normalizeDays(days);
        int resultLimit = normalizeLimit(limit);
        List<SalesSilentCustomerRecommendation> candidates = buildRuleCandidates(silentDaysThreshold);
        if (candidates.isEmpty())
        {
            return candidates;
        }
        int llmCandidateSize = Math.min(candidates.size(), Math.max(resultLimit * 3, resultLimit));
        List<SalesSilentCustomerRecommendation> topCandidates = candidates.subList(0, llmCandidateSize);
        List<SalesSilentCustomerRecommendation> llmResult = tryLlmEnrich(topCandidates, resultLimit, silentDaysThreshold);
        if (!llmResult.isEmpty())
        {
            return llmResult;
        }
        return takeWithSource(candidates, resultLimit, "rule_fallback");
    }

    private List<SalesSilentCustomerRecommendation> buildRuleCandidates(int silentDaysThreshold)
    {
        CustomerInfo query = new CustomerInfo();
        customerVisibilityHelper.applyScopedCustomerFilter(query);
        List<CustomerInfo> customers = customerInfoMapper.selectCustomerInfoList(query);
        if (customers == null || customers.isEmpty())
        {
            return Collections.emptyList();
        }
        List<SalesSilentCustomerRecommendation> result = new ArrayList<>();
        for (CustomerInfo customer : customers)
        {
            if (customer == null || customer.getId() == null || Integer.valueOf(1).equals(customer.getIsInPool()) || Integer.valueOf(2).equals(customer.getCustomerStatus()))
            {
                continue;
            }
            Long silentDays = resolveSilentDays(customer);
            if (silentDays != null && silentDays < silentDaysThreshold)
            {
                continue;
            }
            CustomerAiAnalysis analysis = customerAiAnalysisMapper.selectByCustomerId(customer.getId());
            result.add(buildRecommendation(customer, analysis, silentDaysThreshold, silentDays));
        }
        result.sort(Comparator
                .comparing(SalesSilentCustomerRecommendation::getValueScore, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(SalesSilentCustomerRecommendation::getSilentDays, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(SalesSilentCustomerRecommendation::getCustomerId, Comparator.nullsLast(Comparator.naturalOrder())));
        return result;
    }

    private SalesSilentCustomerRecommendation buildRecommendation(CustomerInfo customer, CustomerAiAnalysis analysis, int threshold, Long silentDays)
    {
        SalesSilentCustomerRecommendation item = new SalesSilentCustomerRecommendation();
        item.setCustomerId(customer.getId());
        item.setCustomerName(customer.getCustomerName());
        item.setContactPerson(customer.getContactPerson());
        item.setContactPhone(customer.getContactPhone());
        item.setIntention(customer.getIntention());
        item.setCustomerStatus(customer.getCustomerStatus());
        item.setOwnerName(customer.getOwnerName());
        item.setLastFollowTime(customer.getLastFollowTime());
        item.setSilentDays(silentDays);
        item.setRecommendationSource("rule");
        item.getEvidenceFields().add("customer.lastFollowTime");
        item.getEvidenceFields().add("customer.intention");
        if (analysis != null)
        {
            item.setAiScore(analysis.getAiScore());
            item.setAiLevel(analysis.getAiLevel());
            item.setRiskLevel(analysis.getRiskLevel());
            item.getEvidenceFields().add("customerAi.aiScore");
            item.getEvidenceFields().add("customerAi.riskLevel");
        }
        item.setValueScore(calculateValueScore(customer, analysis, silentDays));
        item.setUrgencyLevel(resolveUrgencyLevel(item.getValueScore(), silentDays));
        item.setSilentReason(resolveSilentReason(silentDays, threshold));
        item.setWakeupMethod(resolveWakeupMethod(customer, item));
        item.setNextAction(resolveNextAction(item));
        item.setSuggestedScript(resolveSuggestedScript(customer, item));
        item.getReasons().add(item.getSilentReason());
        if (!isBlank(customer.getIntention()))
        {
            item.getReasons().add("客户意向等级为" + customer.getIntention());
        }
        if (analysis != null && analysis.getAiScore() != null)
        {
            item.getReasons().add("AI评分" + analysis.getAiScore() + "分");
        }
        if (silentDays == null || silentDays >= 30)
        {
            item.getRisks().add(silentDays == null ? "暂无有效跟进记录" : "超过30天未跟进，存在流失风险");
        }
        if (analysis != null && "high".equalsIgnoreCase(analysis.getRiskLevel()))
        {
            item.getRisks().add("客户画像风险等级高");
        }
        return item;
    }

    private List<SalesSilentCustomerRecommendation> tryLlmEnrich(List<SalesSilentCustomerRecommendation> candidates, int limit, int threshold)
    {
        AgentLlmRequest request = new AgentLlmRequest();
        request.setScenario("silent_customer_wakeup");
        request.setSystemPrompt(buildSystemPrompt());
        request.setUserPrompt(buildUserPrompt(candidates, limit, threshold));
        request.setJsonMode(true);
        request.setTemperature(0.15D);
        request.setMaxTokens(1800);
        request.setThinkingMode("high");
        AgentLlmResponse response = agentLlmGateway.chat(request);
        if (response == null || !response.isSuccess() || response.getJsonContent() == null)
        {
            return Collections.emptyList();
        }
        return validateAndApplyLlmResult(candidates, response.getJsonContent(), limit);
    }

    private List<SalesSilentCustomerRecommendation> validateAndApplyLlmResult(List<SalesSilentCustomerRecommendation> candidates, JSONObject json, int limit)
    {
        JSONArray items = json.getJSONArray("items");
        if (items == null || items.isEmpty())
        {
            return Collections.emptyList();
        }
        Map<Long, SalesSilentCustomerRecommendation> candidateMap = new LinkedHashMap<>();
        for (SalesSilentCustomerRecommendation candidate : candidates)
        {
            candidateMap.put(candidate.getCustomerId(), candidate);
        }
        List<SalesSilentCustomerRecommendation> result = new ArrayList<>();
        Set<Long> usedIds = new HashSet<>();
        for (int i = 0; i < items.size() && result.size() < limit; i++)
        {
            JSONObject jsonItem = items.getJSONObject(i);
            Long customerId = jsonItem.getLong("customerId");
            if (customerId == null || usedIds.contains(customerId) || !candidateMap.containsKey(customerId))
            {
                continue;
            }
            SalesSilentCustomerRecommendation recommendation = candidateMap.get(customerId);
            applyLlmItem(recommendation, jsonItem);
            recommendation.setRecommendationSource("llm_enriched");
            result.add(recommendation);
            usedIds.add(customerId);
        }
        if (result.isEmpty())
        {
            return Collections.emptyList();
        }
        for (SalesSilentCustomerRecommendation candidate : candidates)
        {
            if (result.size() >= limit) break;
            if (!usedIds.contains(candidate.getCustomerId()))
            {
                candidate.setRecommendationSource("fallback_rule");
                result.add(candidate);
            }
        }
        return result;
    }

    private void applyLlmItem(SalesSilentCustomerRecommendation recommendation, JSONObject item)
    {
        putIfPresent(item.getString("silentReason"), recommendation::setSilentReason);
        putIfPresent(item.getString("wakeupMethod"), recommendation::setWakeupMethod);
        putIfPresent(item.getString("suggestedScript"), recommendation::setSuggestedScript);
        putIfPresent(item.getString("nextAction"), recommendation::setNextAction);
        putIfPresent(item.getString("urgencyLevel"), recommendation::setUrgencyLevel);
        String reason = item.getString("reason");
        if (!isBlank(reason))
        {
            recommendation.getReasons().add(0, reason);
        }
        String risk = item.getString("risk");
        if (!isBlank(risk))
        {
            recommendation.getRisks().add(risk);
        }
    }

    private void putIfPresent(String value, java.util.function.Consumer<String> consumer)
    {
        if (!isBlank(value))
        {
            consumer.accept(value);
        }
    }

    private String buildSystemPrompt()
    {
        return "你叫起初小云，是销售跟进Agent，负责从候选客户中筛选沉默客户唤醒优先级，并给出可执行的复联方式和话术。语气要亲切温和，但判断必须专业、清晰、可靠。只能基于输入候选集分析，不得新增客户，不得编造未提供事实。请严格输出JSON：{\"items\":[{\"customerId\":1,\"reason\":\"排序原因\",\"silentReason\":\"沉默原因\",\"wakeupMethod\":\"电话/微信/上门/轻触达\",\"suggestedScript\":\"复联话术\",\"nextAction\":\"下一步动作\",\"urgencyLevel\":\"high/medium/low\",\"risk\":\"风险提示\"}]}";
    }

    private String buildUserPrompt(List<SalesSilentCustomerRecommendation> candidates, int limit, int threshold)
    {
        JSONObject payload = new JSONObject();
        payload.put("limit", limit);
        payload.put("silentDaysThreshold", threshold);
        JSONArray array = new JSONArray();
        for (SalesSilentCustomerRecommendation candidate : candidates)
        {
            JSONObject item = new JSONObject();
            item.put("customerId", candidate.getCustomerId());
            item.put("customerName", candidate.getCustomerName());
            item.put("intention", candidate.getIntention());
            item.put("silentDays", candidate.getSilentDays());
            item.put("aiScore", candidate.getAiScore());
            item.put("aiLevel", candidate.getAiLevel());
            item.put("riskLevel", candidate.getRiskLevel());
            item.put("valueScore", candidate.getValueScore());
            item.put("ruleReasons", candidate.getReasons());
            item.put("ruleRisks", candidate.getRisks());
            array.add(item);
        }
        payload.put("candidates", array);
        return "请基于以下候选客户，输出最需要唤醒的沉默客户Top N及复联建议：" + payload.toJSONString();
    }

    private List<SalesSilentCustomerRecommendation> takeWithSource(List<SalesSilentCustomerRecommendation> candidates, int limit, String source)
    {
        List<SalesSilentCustomerRecommendation> result = new ArrayList<>();
        int size = Math.min(limit, candidates.size());
        for (int i = 0; i < size; i++)
        {
            SalesSilentCustomerRecommendation item = candidates.get(i);
            item.setRecommendationSource(source);
            result.add(item);
        }
        return result;
    }

    private Integer calculateValueScore(CustomerInfo customer, CustomerAiAnalysis analysis, Long silentDays)
    {
        int score = 0;
        String intention = customer.getIntention();
        if ("A".equalsIgnoreCase(intention)) score += 35;
        else if ("B".equalsIgnoreCase(intention)) score += 26;
        else if ("C".equalsIgnoreCase(intention)) score += 16;
        else score += 8;
        if (analysis != null && analysis.getAiScore() != null) score += Math.min(35, Math.max(0, Math.round(analysis.getAiScore() * 0.35f)));
        else if (analysis != null && "A".equalsIgnoreCase(analysis.getAiLevel())) score += 30;
        else if (analysis != null && "B".equalsIgnoreCase(analysis.getAiLevel())) score += 22;
        if (silentDays == null) score += 30;
        else if (silentDays >= 30) score += 25;
        else if (silentDays >= 14) score += 18;
        else if (silentDays >= 7) score += 12;
        if (analysis != null && "high".equalsIgnoreCase(analysis.getRiskLevel())) score += 8;
        return Math.min(100, score);
    }

    private String resolveUrgencyLevel(Integer valueScore, Long silentDays)
    {
        if (silentDays == null || (silentDays >= 30 && valueScore >= 60) || valueScore >= 78) return "high";
        if (silentDays >= 14 || valueScore >= 50) return "medium";
        return "low";
    }

    private String resolveSilentReason(Long silentDays, int threshold)
    {
        if (silentDays == null) return "暂无有效跟进记录，建议尽快建立首次复联";
        return "已连续" + silentDays + "天未跟进，超过" + threshold + "天沉默阈值";
    }

    private String resolveWakeupMethod(CustomerInfo customer, SalesSilentCustomerRecommendation item)
    {
        if ("high".equalsIgnoreCase(item.getUrgencyLevel()) || "A".equalsIgnoreCase(customer.getIntention())) return "电话复联";
        if (!isBlank(customer.getContactPhone())) return "微信/电话轻触达";
        return "补齐联系方式后再复联";
    }

    private String resolveNextAction(SalesSilentCustomerRecommendation item)
    {
        if ("high".equalsIgnoreCase(item.getUrgencyLevel())) return "今天优先电话复联，确认客户当前选址/入园进度，并约定下一次跟进时间";
        if ("medium".equalsIgnoreCase(item.getUrgencyLevel())) return "本周内完成微信或电话触达，更新客户需求和沉默原因";
        return "保持轻量触达，补充客户状态并设置下次提醒";
    }

    private String resolveSuggestedScript(CustomerInfo customer, SalesSilentCustomerRecommendation item)
    {
        String name = isBlank(customer.getContactPerson()) ? "您好" : customer.getContactPerson() + "您好";
        return name + "，我是之前跟您对接园区选址/入园事宜的同事。最近想跟您确认一下当前计划是否有变化，我们可以根据您的最新进度重新整理一版匹配建议。";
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

    private int normalizeDays(Integer days)
    {
        if (days == null) return 14;
        if (days <= 7) return 7;
        if (days <= 14) return 14;
        return 30;
    }

    private int normalizeLimit(Integer limit)
    {
        if (limit == null || limit <= 0) return 10;
        return Math.min(limit, 30);
    }

    private boolean isBlank(String value)
    {
        return value == null || value.trim().isEmpty();
    }
}
