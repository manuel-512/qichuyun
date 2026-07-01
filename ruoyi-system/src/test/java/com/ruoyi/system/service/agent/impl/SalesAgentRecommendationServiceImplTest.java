package com.ruoyi.system.service.agent.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import com.ruoyi.common.core.redis.RedisCache;
import com.ruoyi.system.domain.CustomerAiAnalysis;
import com.ruoyi.system.domain.CustomerInfo;
import com.ruoyi.system.domain.agent.AgentActionLog;
import com.ruoyi.system.domain.agent.AgentLlmRequest;
import com.ruoyi.system.domain.agent.AgentLlmResponse;
import com.ruoyi.system.domain.agent.SalesPriorityRecommendation;
import com.ruoyi.system.mapper.AgentActionLogMapper;
import com.ruoyi.system.mapper.CustomerAiAnalysisMapper;
import com.ruoyi.system.mapper.CustomerInfoMapper;
import com.ruoyi.system.service.agent.IAgentLlmGateway;
import com.ruoyi.system.service.helper.CustomerVisibilityHelper;

/**
 * Sales priority recommendation tests.
 */
public class SalesAgentRecommendationServiceImplTest
{
    @InjectMocks
    private SalesAgentRecommendationServiceImpl recommendationService;

    @Mock
    private CustomerInfoMapper customerInfoMapper;

    @Mock
    private CustomerAiAnalysisMapper customerAiAnalysisMapper;

    @Mock
    private AgentActionLogMapper agentActionLogMapper;

    @Mock
    private CustomerVisibilityHelper customerVisibilityHelper;

    @Mock
    private IAgentLlmGateway agentLlmGateway;

    @Mock
    private RedisCache redisCache;

    @BeforeEach
    public void setUp()
    {
        MockitoAnnotations.openMocks(this);
        when(agentLlmGateway.getStatus()).thenReturn(llmStatus(false));
    }

    @Test
    public void recommendTodayPriority_shouldRankHighIntentSilentCustomerFirst()
    {
        CustomerInfo high = customer(1L, "\u9ad8\u610f\u5411\u5ba2\u6237", 1, 20L, 0, "6000");
        CustomerInfo low = customer(2L, "\u8fd1\u671f\u5df2\u8ddf\u8fdb\u5ba2\u6237", 0, 1L, 0, "500");
        CustomerInfo closed = customer(3L, "\u5df2\u6210\u4ea4\u5ba2\u6237", 2, 40L, 0, "9000");
        when(customerInfoMapper.selectCustomerInfoList(org.mockito.ArgumentMatchers.any(CustomerInfo.class)))
                .thenReturn(Arrays.asList(low, closed, high));
        when(customerAiAnalysisMapper.selectByCustomerId(1L)).thenReturn(analysis(1L, 92, "A", "low"));
        when(customerAiAnalysisMapper.selectByCustomerId(2L)).thenReturn(analysis(2L, 45, "C", "medium"));
        when(customerAiAnalysisMapper.selectByCustomerId(3L)).thenReturn(analysis(3L, 90, "A", "low"));

        List<SalesPriorityRecommendation> result = recommendationService.recommendTodayPriority(3);

        assertEquals(2, result.size());
        assertEquals(1L, result.get(0).getCustomerId());
        assertEquals("high", result.get(0).getPriorityLevel());
        assertEquals("rule_only", result.get(0).getRecommendationSource());
        assertEquals(result.get(0).getPriorityScore(), result.get(0).getRuleScore());
        assertEquals(result.get(0).getDaysSinceLastFollow(), result.get(0).getSilentDays());
        assertTrue(result.get(0).getEvidenceFields().contains("daysSinceLastFollow"));
        assertTrue(result.get(0).getEvidenceFields().contains("customerStatus"));
        assertTrue(result.get(0).getEvidenceFields().contains("customerAi.aiScore"));
        assertTrue(result.get(0).getConclusion().contains("\u4eca\u5929"));
        assertEquals("\u7535\u8bdd\u63a8\u8fdb", result.get(0).getActionType());
        assertEquals("\u4eca\u5929\u4e0b\u73ed\u524d", result.get(0).getActionDeadlineText());
        assertTrue(result.get(0).getReasons().contains("\u5ba2\u6237\u5904\u4e8e\u610f\u5411\u9636\u6bb5"));
        assertTrue(result.get(0).getNextAction().contains("\u4eca\u5929"));
        assertFalse(result.stream().anyMatch(item -> Long.valueOf(3L).equals(item.getCustomerId())));
        verify(customerAiAnalysisMapper, never()).selectByCustomerId(3L);
    }

    @Test
    public void recommendTodayPriority_llmValidResult_shouldRerankWithinCandidates()
    {
        CustomerInfo first = customer(1L, "\u89c4\u5219\u7b2c\u4e00\u5ba2\u6237", 1, 20L, 0, "6000");
        CustomerInfo second = customer(2L, "AI\u91cd\u6392\u5ba2\u6237", 1, 10L, 0, "3000");
        when(customerInfoMapper.selectCustomerInfoList(org.mockito.ArgumentMatchers.any(CustomerInfo.class)))
                .thenReturn(Arrays.asList(first, second));
        when(customerAiAnalysisMapper.selectByCustomerId(1L)).thenReturn(analysis(1L, 92, "A", "low"));
        when(customerAiAnalysisMapper.selectByCustomerId(2L)).thenReturn(analysis(2L, 80, "B", "low"));
        when(agentLlmGateway.getStatus()).thenReturn(llmStatus(true));
        when(agentLlmGateway.chat(org.mockito.ArgumentMatchers.any())).thenReturn(llmResponse(2L));

        List<SalesPriorityRecommendation> result = recommendationService.recommendTodayPriority(2);

        assertEquals(2L, result.get(0).getCustomerId());
        assertEquals("llm_rerank", result.get(0).getRecommendationSource());
        assertEquals("\u5ba2\u6237\u6700\u8fd1\u6709\u660e\u786e\u9700\u6c42\u4fe1\u53f7", result.get(0).getLlmReason());
        assertEquals("\u4eca\u5929\u7535\u8bdd\u786e\u8ba4\u65b9\u6848", result.get(0).getNextAction());
        assertFalse(result.get(0).getEvidenceFields().isEmpty());

        ArgumentCaptor<AgentLlmRequest> requestCaptor = ArgumentCaptor.forClass(AgentLlmRequest.class);
        verify(agentLlmGateway).chat(requestCaptor.capture());
        AgentLlmRequest request = requestCaptor.getValue();
        assertEquals(Integer.valueOf(12), request.getTimeoutSeconds());
        assertEquals(Integer.valueOf(0), request.getMaxRetries());
        assertEquals("disabled", request.getThinkingMode());
        assertEquals("low", request.getReasoningEffort());
    }

    @Test
    public void recommendTodayPriority_llmTechnicalReason_shouldReturnReadableDisplayText()
    {
        CustomerInfo customer = customer(26L, "公海沉默客户", 0, 82L, 1, null);
        when(customerInfoMapper.selectCustomerInfoList(org.mockito.ArgumentMatchers.any(CustomerInfo.class)))
                .thenReturn(Collections.singletonList(customer));
        when(customerAiAnalysisMapper.selectByCustomerId(26L)).thenReturn(analysis(26L, 10, "D", "high"));
        when(agentLlmGateway.getStatus()).thenReturn(llmStatus(true));
        when(agentLlmGateway.chat(org.mockito.ArgumentMatchers.any())).thenReturn(llmResponseWithTechnicalReason(26L));

        List<SalesPriorityRecommendation> result = recommendationService.recommendTodayPriority(1);

        assertEquals(1, result.size());
        SalesPriorityRecommendation item = result.get(0);
        String firstReason = item.getReasons().get(0);
        assertFalse(firstReason.contains("ruleScore"));
        assertFalse(firstReason.contains("daysSinceLastFollow"));
        assertFalse(firstReason.contains("输入显示"));
        assertFalse(item.getLlmReason().contains("isInPool"));
        assertTrue(firstReason.contains("公海池") || firstReason.contains("沉默"));
        assertFalse(String.join("；", item.getRisks()).contains("riskLevel"));
    }

    @Test
    public void recommendTodayPriority_llmInvalidCustomerId_shouldFallbackToRule()
    {
        CustomerInfo first = customer(1L, "\u89c4\u5219\u7b2c\u4e00\u5ba2\u6237", 1, 20L, 0, "6000");
        CustomerInfo second = customer(2L, "\u89c4\u5219\u7b2c\u4e8c\u5ba2\u6237", 1, 10L, 0, "3000");
        when(customerInfoMapper.selectCustomerInfoList(org.mockito.ArgumentMatchers.any(CustomerInfo.class)))
                .thenReturn(Arrays.asList(first, second));
        when(customerAiAnalysisMapper.selectByCustomerId(1L)).thenReturn(analysis(1L, 92, "A", "low"));
        when(customerAiAnalysisMapper.selectByCustomerId(2L)).thenReturn(analysis(2L, 80, "B", "low"));
        when(agentLlmGateway.getStatus()).thenReturn(llmStatus(true));
        when(agentLlmGateway.chat(org.mockito.ArgumentMatchers.any())).thenReturn(llmResponse(999L));

        List<SalesPriorityRecommendation> result = recommendationService.recommendTodayPriority(2);

        assertEquals(1L, result.get(0).getCustomerId());
        assertEquals("fallback_rule", result.get(0).getRecommendationSource());
    }

    @Test
    public void recommendTodayPriority_shouldApplyScopedCustomerFilter()
    {
        when(customerInfoMapper.selectCustomerInfoList(org.mockito.ArgumentMatchers.any(CustomerInfo.class)))
                .thenReturn(Collections.emptyList());

        List<SalesPriorityRecommendation> result = recommendationService.recommendTodayPriority(10);

        assertTrue(result.isEmpty());
        verify(customerVisibilityHelper).applyScopedCustomerFilter(org.mockito.ArgumentMatchers.any(CustomerInfo.class));
    }

    @Test
    public void recommendTodayPriority_missingAi_shouldStillReturnRecommendation()
    {
        CustomerInfo customer = customer(4L, "\u65e0AI\u5ba2\u6237", 1, null, 0, null);
        when(customerInfoMapper.selectCustomerInfoList(org.mockito.ArgumentMatchers.any(CustomerInfo.class)))
                .thenReturn(Collections.singletonList(customer));
        when(customerAiAnalysisMapper.selectByCustomerId(4L)).thenReturn(null);

        List<SalesPriorityRecommendation> result = recommendationService.recommendTodayPriority(10);

        assertEquals(1, result.size());
        assertEquals(4L, result.get(0).getCustomerId());
        assertEquals(null, result.get(0).getAiScore());
        assertFalse(result.get(0).getManualCheckItems().isEmpty());
        assertTrue(result.get(0).getReasons().contains("\u6682\u65e0AI\u8bc4\u5206\uff0c\u5efa\u8bae\u5148\u8865\u5145\u8ddf\u8fdb\u4fe1\u606f"));
        assertTrue(result.get(0).getRisks().contains("\u6682\u65e0\u8ddf\u8fdb\u8bb0\u5f55"));
    }

    @Test
    public void recommendTodayPriority_shouldRespectLimitAndMaxLimit()
    {
        CustomerInfo first = customer(1L, "\u5ba2\u62371", 1, 10L, 0, null);
        CustomerInfo second = customer(2L, "\u5ba2\u62372", 1, 20L, 0, null);
        when(customerInfoMapper.selectCustomerInfoList(org.mockito.ArgumentMatchers.any(CustomerInfo.class)))
                .thenReturn(Arrays.asList(first, second));

        List<SalesPriorityRecommendation> result = recommendationService.recommendTodayPriority(1);

        assertEquals(1, result.size());
        assertEquals(2L, result.get(0).getCustomerId());
    }

    @Test
    public void recommendTodayPriority_poolCustomer_shouldBePenalized()
    {
        CustomerInfo normal = customer(1L, "\u666e\u901a\u5ba2\u6237", 1, 16L, 0, null);
        CustomerInfo pool = customer(2L, "\u516c\u6d77\u5ba2\u6237", 1, 16L, 1, null);
        when(customerInfoMapper.selectCustomerInfoList(org.mockito.ArgumentMatchers.any(CustomerInfo.class)))
                .thenReturn(Arrays.asList(pool, normal));

        List<SalesPriorityRecommendation> result = recommendationService.recommendTodayPriority(2);

        assertEquals(1L, result.get(0).getCustomerId());
        assertEquals(2L, result.get(1).getCustomerId());
        assertFalse(result.get(1).getRisks().isEmpty());
        assertTrue(result.get(1).getRisks().contains("\u5ba2\u6237\u5f53\u524d\u5728\u516c\u6d77\u6c60\uff0c\u9700\u5148\u8ba4\u9886\u6216\u786e\u8ba4\u5206\u914d\u540e\u518d\u590d\u8054"));
    }

    @Test
    public void recommendTodayPriority_recentAdoptedCustomer_shouldAvoidDuplicateTouch()
    {
        CustomerInfo customer = customer(30L, "\u4eca\u5929\u5df2\u91c7\u7eb3\u5ba2\u6237", 1, 20L, 0, "6000");
        when(customerInfoMapper.selectCustomerInfoList(org.mockito.ArgumentMatchers.any(CustomerInfo.class)))
                .thenReturn(Collections.singletonList(customer));
        when(customerAiAnalysisMapper.selectByCustomerId(30L)).thenReturn(analysis(30L, 95, "A", "low"));
        when(agentActionLogMapper.selectLatestAdoptedActionByUserAndCustomer(
                org.mockito.ArgumentMatchers.eq(0L), org.mockito.ArgumentMatchers.eq(30L)))
                .thenReturn(actionLog(30L, System.currentTimeMillis() - 60L * 60L * 1000L));

        List<SalesPriorityRecommendation> result = recommendationService.recommendTodayPriority(10);

        assertEquals(1, result.size());
        SalesPriorityRecommendation item = result.get(0);
        assertEquals(30L, item.getCustomerId());
        assertEquals("adopted_today_pending", item.getAdoptionFeedbackStatus());
        assertEquals(59, item.getPriorityScore());
        assertEquals("medium", item.getPriorityLevel());
        assertTrue(item.getEvidenceFields().contains("agentAction.adoptedTime"));
        assertTrue(item.getManualCheckItems().stream().anyMatch(text -> text.contains("\u907f\u514d\u91cd\u590d\u89e6\u8fbe")));
        assertTrue(item.getRuleScore() > item.getPriorityScore());
    }

    @Test
    public void recommendTodayPriority_todayIgnoredCustomer_shouldBeSuppressed()
    {
        CustomerInfo ignored = customer(31L, "\u6682\u4e0d\u8ddf\u8fdb\u5ba2\u6237", 1, 30L, 0, "6000");
        CustomerInfo normal = customer(32L, "\u6b63\u5e38\u63a8\u8350\u5ba2\u6237", 1, 8L, 0, null);
        when(customerInfoMapper.selectCustomerInfoList(org.mockito.ArgumentMatchers.any(CustomerInfo.class)))
                .thenReturn(Arrays.asList(ignored, normal));
        when(customerAiAnalysisMapper.selectByCustomerId(31L)).thenReturn(analysis(31L, 95, "A", "low"));
        when(customerAiAnalysisMapper.selectByCustomerId(32L)).thenReturn(analysis(32L, 70, "B", "low"));
        when(agentActionLogMapper.selectLatestIgnoredActionByUserAndCustomer(
                org.mockito.ArgumentMatchers.eq(0L), org.mockito.ArgumentMatchers.eq(31L)))
                .thenReturn(ignoredLog(31L, System.currentTimeMillis() - 60L * 60L * 1000L));

        List<SalesPriorityRecommendation> result = recommendationService.recommendTodayPriority(10);

        assertEquals(1, result.size());
        assertEquals(32L, result.get(0).getCustomerId());
    }

    @Test
    public void recommendTodayPriority_recentIgnoredCustomer_shouldDownrankWhenSuppressionExpired()
    {
        CustomerInfo ignored = customer(33L, "\u8fd1\u671f\u6682\u4e0d\u8ddf\u8fdb\u5ba2\u6237", 1, 35L, 0, "9000");
        CustomerInfo normal = customer(34L, "\u6b63\u5e38\u5f85\u8ddf\u8fdb\u5ba2\u6237", 1, 9L, 0, null);
        when(customerInfoMapper.selectCustomerInfoList(org.mockito.ArgumentMatchers.any(CustomerInfo.class)))
                .thenReturn(Arrays.asList(ignored, normal));
        when(customerAiAnalysisMapper.selectByCustomerId(33L)).thenReturn(analysis(33L, 98, "A", "low"));
        when(customerAiAnalysisMapper.selectByCustomerId(34L)).thenReturn(analysis(34L, 60, "B", "low"));
        when(agentActionLogMapper.selectLatestIgnoredActionByUserAndCustomer(
                org.mockito.ArgumentMatchers.eq(0L), org.mockito.ArgumentMatchers.eq(33L)))
                .thenReturn(ignoredLog(33L, System.currentTimeMillis() - 48L * 60L * 60L * 1000L));

        List<SalesPriorityRecommendation> result = recommendationService.recommendTodayPriority(10);

        assertEquals(2, result.size());
        SalesPriorityRecommendation ignoredItem = result.stream()
                .filter(item -> Long.valueOf(33L).equals(item.getCustomerId()))
                .findFirst()
                .orElseThrow(AssertionError::new);
        assertEquals("ignored_recent", ignoredItem.getAdoptionFeedbackStatus());
        assertEquals("low", ignoredItem.getPriorityLevel());
        assertEquals(39, ignoredItem.getPriorityScore());
        assertTrue(ignoredItem.getEvidenceFields().contains("agentAction.ignoredTime"));
        assertTrue(ignoredItem.getManualCheckItems().stream().anyMatch(text -> text.contains("\u6682\u4e0d\u8ddf\u8fdb")));
        assertEquals(34L, result.get(0).getCustomerId());
    }

    @Test
    public void recommendTodayPriority_restoredIgnoredCustomer_shouldIgnoreOldSuppression()
    {
        CustomerInfo restored = customer(38L, "\u5df2\u6062\u590d\u63a8\u8350\u5ba2\u6237", 1, 30L, 0, "6000");
        CustomerInfo normal = customer(39L, "\u6b63\u5e38\u63a8\u8350\u5ba2\u6237", 1, 8L, 0, null);
        when(customerInfoMapper.selectCustomerInfoList(org.mockito.ArgumentMatchers.any(CustomerInfo.class)))
                .thenReturn(Arrays.asList(restored, normal));
        when(customerAiAnalysisMapper.selectByCustomerId(38L)).thenReturn(analysis(38L, 95, "A", "low"));
        when(customerAiAnalysisMapper.selectByCustomerId(39L)).thenReturn(analysis(39L, 70, "B", "low"));
        when(agentActionLogMapper.selectLatestIgnoredActionByUserAndCustomer(
                org.mockito.ArgumentMatchers.eq(0L), org.mockito.ArgumentMatchers.eq(38L)))
                .thenReturn(null);

        List<SalesPriorityRecommendation> result = recommendationService.recommendTodayPriority(10);

        assertEquals(2, result.size());
        assertEquals(38L, result.get(0).getCustomerId());
        assertTrue(result.stream().noneMatch(item -> "ignored_recent".equals(item.getAdoptionFeedbackStatus())));
    }

    @Test
    public void recommendTodayPriority_followClosedAfterAdoption_shouldNotDeduplicateAsPending()
    {
        CustomerInfo customer = customer(35L, "\u5df2\u95ed\u73af\u5ba2\u6237", 1, 0L, 0, "6000");
        long adoptedMillis = System.currentTimeMillis() - 2L * 60L * 60L * 1000L;
        customer.setLastFollowTime(new Date(adoptedMillis + 60L * 60L * 1000L));
        when(customerInfoMapper.selectCustomerInfoList(org.mockito.ArgumentMatchers.any(CustomerInfo.class)))
                .thenReturn(Collections.singletonList(customer));
        when(customerAiAnalysisMapper.selectByCustomerId(35L)).thenReturn(analysis(35L, 92, "A", "low"));
        when(agentActionLogMapper.selectLatestAdoptedActionByUserAndCustomer(
                org.mockito.ArgumentMatchers.eq(0L), org.mockito.ArgumentMatchers.eq(35L)))
                .thenReturn(actionLog(35L, adoptedMillis));

        List<SalesPriorityRecommendation> result = recommendationService.recommendTodayPriority(10);

        assertEquals(1, result.size());
        SalesPriorityRecommendation item = result.get(0);
        assertEquals("closed_after_adoption", item.getAdoptionFeedbackStatus());
        assertTrue(item.getEvidenceFields().contains("customer.lastFollowTime"));
        assertFalse(item.getManualCheckItems().stream().anyMatch(text -> text.contains("\u907f\u514d\u91cd\u590d\u89e6\u8fbe")));
        assertTrue(item.getPriorityScore() > 59);
    }

    @Test
    public void recommendTodayPriority_missingBusinessData_shouldExposeEvidenceLimits()
    {
        CustomerInfo customer = customer(36L, "\u4fe1\u606f\u7f3a\u5931\u5ba2\u6237", 1, null, 0, null);
        when(customerInfoMapper.selectCustomerInfoList(org.mockito.ArgumentMatchers.any(CustomerInfo.class)))
                .thenReturn(Collections.singletonList(customer));
        when(customerAiAnalysisMapper.selectByCustomerId(36L)).thenReturn(null);

        List<SalesPriorityRecommendation> result = recommendationService.recommendTodayPriority(10);

        assertEquals(1, result.size());
        SalesPriorityRecommendation item = result.get(0);
        assertEquals("low", item.getConfidenceLevel());
        assertFalse(item.getMissingInfo().isEmpty());
        assertTrue(item.getMissingInfo().stream().anyMatch(text -> text.contains("AI") || text.contains("\u753b\u50cf")));
        assertTrue(item.getManualCheckItems().stream().anyMatch(text -> text.contains("\u8865") || text.contains("\u9996\u6b21")));
        assertTrue(item.getEvidenceFields().contains("daysSinceLastFollow"));
        assertFalse(item.getEvidenceFields().contains("customerAi.aiScore"));
    }

    @Test
    public void recommendTodayPriority_llmInventedEvidence_shouldBeDiscarded()
    {
        CustomerInfo customer = customer(37L, "\u9632\u5e7b\u89c9\u5ba2\u6237", 1, 18L, 0, "6000");
        when(customerInfoMapper.selectCustomerInfoList(org.mockito.ArgumentMatchers.any(CustomerInfo.class)))
                .thenReturn(Collections.singletonList(customer));
        when(customerAiAnalysisMapper.selectByCustomerId(37L)).thenReturn(analysis(37L, 86, "A", "low"));
        when(agentLlmGateway.getStatus()).thenReturn(llmStatus(true));
        when(agentLlmGateway.chat(org.mockito.ArgumentMatchers.any())).thenReturn(llmResponseWithInventedEvidence(37L));

        List<SalesPriorityRecommendation> result = recommendationService.recommendTodayPriority(1);

        assertEquals(1, result.size());
        SalesPriorityRecommendation item = result.get(0);
        assertEquals("llm_rerank", item.getRecommendationSource());
        assertTrue(item.getEvidenceFields().contains("customerAi.aiScore"));
        assertTrue(item.getEvidenceFields().contains("daysSinceLastFollow"));
        assertFalse(item.getEvidenceFields().contains("customerBudget"));
        assertFalse(item.getEvidenceFields().contains("decisionMakerConfirmed"));
        assertFalse(String.join(",", item.getReasons()).contains("ruleScore"));
    }


    @Test
    public void recommendTodayPriority_sampleData_shouldKeepClosedCustomerOutOfExpansionPriority()
    {
        CustomerInfo poolLead = customer(10L, "\u5f3a\u5f3a\u4e94\u5343\u4e07", 0, 51L, 1, null);
        CustomerInfo closedHighValue = customer(11L, "\u676d\u5dde\u661f\u5b87\u7cbe\u5bc6\u5236\u9020\u6709\u9650\u516c\u53f8", 2, 60L, 0, "6000");
        when(customerInfoMapper.selectCustomerInfoList(org.mockito.ArgumentMatchers.any(CustomerInfo.class)))
                .thenReturn(Arrays.asList(poolLead, closedHighValue));
        when(customerAiAnalysisMapper.selectByCustomerId(10L)).thenReturn(analysis(10L, 75, "B", "medium"));

        List<SalesPriorityRecommendation> result = recommendationService.recommendTodayPriority(10);

        assertEquals(1, result.size());
        assertEquals(10L, result.get(0).getCustomerId());
        assertEquals(46, result.get(0).getPriorityScore());
        assertEquals("medium", result.get(0).getPriorityLevel());
        assertEquals("\u786e\u8ba4\u5f52\u5c5e", result.get(0).getActionType());
        assertFalse(result.get(0).getManualCheckItems().isEmpty());
        assertTrue(result.get(0).getNextAction().contains("\u516c\u6d77\u8ba4\u9886"));
        assertFalse(result.stream().anyMatch(item -> Long.valueOf(11L).equals(item.getCustomerId())));
        verify(customerAiAnalysisMapper, never()).selectByCustomerId(11L);
    }

    @Test
    public void recommendTodayPriority_llmShouldNotPromotePoolCustomerAboveActionableCustomer()
    {
        CustomerInfo actionable = customer(20L, "\u53ef\u8ddf\u8fdb\u5ba2\u6237", 1, 16L, 0, null);
        CustomerInfo pool = customer(21L, "\u9ad8\u5206\u516c\u6d77\u5ba2\u6237", 0, 60L, 1, "6000");
        when(customerInfoMapper.selectCustomerInfoList(org.mockito.ArgumentMatchers.any(CustomerInfo.class)))
                .thenReturn(Arrays.asList(pool, actionable));
        when(customerAiAnalysisMapper.selectByCustomerId(20L)).thenReturn(null);
        when(customerAiAnalysisMapper.selectByCustomerId(21L)).thenReturn(analysis(21L, 100, "A", "low"));
        when(agentLlmGateway.getStatus()).thenReturn(llmStatus(true));
        when(agentLlmGateway.chat(org.mockito.ArgumentMatchers.any())).thenReturn(llmResponse(21L));

        List<SalesPriorityRecommendation> result = recommendationService.recommendTodayPriority(2);

        assertEquals(20L, result.get(0).getCustomerId());
        assertEquals(21L, result.get(1).getCustomerId());
        assertEquals("medium", result.get(1).getPriorityLevel());
        assertEquals(49, result.get(1).getPriorityScore());
        assertTrue(result.get(1).getNextAction().contains("\u516c\u6d77\u8ba4\u9886"));
    }

    @Test
    public void recommendTodayPriority_cachedSameUserAndDay_shouldSkipRecompute()
    {
        SalesPriorityRecommendation cached = new SalesPriorityRecommendation();
        cached.setCustomerId(9L);
        when(redisCache.getCacheObject(org.mockito.ArgumentMatchers.anyString()))
                .thenReturn(Collections.singletonList(cached));

        List<SalesPriorityRecommendation> result = recommendationService.recommendTodayPriority(10);

        assertEquals(1, result.size());
        assertEquals(9L, result.get(0).getCustomerId());
        verify(customerInfoMapper, never()).selectCustomerInfoList(org.mockito.ArgumentMatchers.any(CustomerInfo.class));
    }

    @Test
    public void recommendTodayPriority_refresh_shouldBypassCacheAndWriteTodayCache()
    {
        SalesPriorityRecommendation cached = new SalesPriorityRecommendation();
        cached.setCustomerId(9L);
        CustomerInfo customer = customer(5L, "\u5f3a\u5237\u5ba2\u6237", 1, 9L, 0, "2000");
        when(redisCache.getCacheObject(org.mockito.ArgumentMatchers.anyString()))
                .thenReturn(Collections.singletonList(cached));
        when(customerInfoMapper.selectCustomerInfoList(org.mockito.ArgumentMatchers.any(CustomerInfo.class)))
                .thenReturn(Collections.singletonList(customer));
        when(customerAiAnalysisMapper.selectByCustomerId(5L)).thenReturn(analysis(5L, 88, "A", "low"));

        List<SalesPriorityRecommendation> result = recommendationService.recommendTodayPriority(10, true);

        assertEquals(1, result.size());
        assertEquals(5L, result.get(0).getCustomerId());
        verify(redisCache, never()).getCacheObject(org.mockito.ArgumentMatchers.anyString());
        verify(redisCache, times(1)).setCacheObject(org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyList(), org.mockito.ArgumentMatchers.anyInt(),
                org.mockito.ArgumentMatchers.eq(TimeUnit.SECONDS));
    }

    private Map<String, Object> llmStatus(boolean available)
    {
        Map<String, Object> status = new HashMap<>();
        status.put("available", available);
        return status;
    }

    private AgentLlmResponse llmResponse(Long customerId)
    {
        JSONObject root = new JSONObject();
        JSONArray items = new JSONArray();
        JSONObject item = new JSONObject();
        item.put("customerId", customerId);
        item.put("priorityLevel", "high");
        item.put("reason", "\u5ba2\u6237\u6700\u8fd1\u6709\u660e\u786e\u9700\u6c42\u4fe1\u53f7");
        item.put("risk", "\u9700\u9632\u6b62\u957f\u65f6\u95f4\u672a\u56de\u8bbf");
        item.put("nextAction", "\u4eca\u5929\u7535\u8bdd\u786e\u8ba4\u65b9\u6848");
        item.put("suggestedScript", "\u60a8\u597d\uff0c\u60f3\u548c\u60a8\u786e\u8ba4\u4e0b\u6700\u65b0\u9700\u6c42");
        JSONArray evidence = new JSONArray();
        evidence.add("aiScore");
        evidence.add("daysSinceLastFollow");
        item.put("evidence", evidence);
        items.add(item);
        root.put("items", items);
        return AgentLlmResponse.success(root.toJSONString(), root.toJSONString(), root, "test-model", 10L, 0);
    }

    private AgentLlmResponse llmResponseWithTechnicalReason(Long customerId)
    {
        JSONObject root = new JSONObject();
        JSONArray items = new JSONArray();
        JSONObject item = new JSONObject();
        item.put("customerId", customerId);
        item.put("priorityLevel", "low");
        item.put("reason", "输入显示：ruleScore=20, ruleLevel=low, aiScore=10, aiLevel=D, riskLevel=high, daysSinceLastFollow=82, isInPool=1, customerStatus=0。规则风险：超过30天未跟进且客户当前在公海池需先认领。");
        item.put("risk", "riskLevel=high, daysSinceLastFollow=82。客户当前在公海池，需先认领或确认分配后再复联");
        item.put("nextAction", "先完成公海认领或确认分配权限，再安排当日电话复联");
        item.put("suggestedScript", "您好，我是XX公司的销售代表，想确认一下是否由我继续为您服务。");
        items.add(item);
        root.put("items", items);
        return AgentLlmResponse.success(root.toJSONString(), root.toJSONString(), root, "test-model", 10L, 0);
    }

    private AgentLlmResponse llmResponseWithInventedEvidence(Long customerId)
    {
        JSONObject root = new JSONObject();
        JSONArray items = new JSONArray();
        JSONObject item = new JSONObject();
        item.put("customerId", customerId);
        item.put("priorityLevel", "high");
        item.put("reason", "\u5ba2\u6237AI\u8bc4\u5206\u8f83\u9ad8\u4e14\u8d85\u8fc714\u5929\u672a\u8ddf\u8fdb");
        item.put("risk", "");
        item.put("nextAction", "\u4eca\u5929\u7535\u8bdd\u590d\u8054");
        JSONArray evidence = new JSONArray();
        evidence.add("customerAi.aiScore");
        evidence.add("daysSinceLastFollow");
        evidence.add("customerBudget");
        evidence.add("decisionMakerConfirmed");
        item.put("evidence", evidence);
        items.add(item);
        root.put("items", items);
        return AgentLlmResponse.success(root.toJSONString(), root.toJSONString(), root, "test-model", 10L, 0);
    }

    private CustomerInfo customer(Long id, String name, Integer status, Long silentDays, Integer isInPool, String outputValue)
    {
        CustomerInfo customer = new CustomerInfo();
        customer.setId(id);
        customer.setCustomerName(name);
        customer.setCustomerStatus(status);
        customer.setDaysSinceLastFollow(silentDays);
        customer.setIsInPool(isInPool);
        customer.setOwnerId(7L);
        customer.setOwnerName("\u9500\u552e\u5c0f\u738b");
        if (outputValue != null)
        {
            customer.setOutputValue(new BigDecimal(outputValue));
        }
        return customer;
    }

    private CustomerAiAnalysis analysis(Long customerId, Integer score, String level, String risk)
    {
        CustomerAiAnalysis analysis = new CustomerAiAnalysis();
        analysis.setCustomerId(customerId);
        analysis.setAiScore(score);
        analysis.setAiLevel(level);
        analysis.setRiskLevel(risk);
        return analysis;
    }

    private AgentActionLog actionLog(Long customerId, long adoptedMillis)
    {
        AgentActionLog log = new AgentActionLog();
        log.setActionTargetType("customer");
        log.setActionTargetId(customerId);
        log.setActionType("today_priority_todo_created");
        log.setAdopted(1);
        log.setAdoptedTime(new Date(adoptedMillis));
        return log;
    }

    private AgentActionLog ignoredLog(Long customerId, long createMillis)
    {
        AgentActionLog log = new AgentActionLog();
        log.setActionTargetType("customer");
        log.setActionTargetId(customerId);
        log.setActionType("today_priority_ignored");
        log.setAdopted(0);
        log.setCreateTime(new Date(createMillis));
        return log;
    }
}
