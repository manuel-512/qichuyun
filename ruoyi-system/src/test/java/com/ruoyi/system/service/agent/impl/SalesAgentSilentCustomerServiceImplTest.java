package com.ruoyi.system.service.agent.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import com.ruoyi.system.domain.CustomerAiAnalysis;
import com.ruoyi.system.domain.CustomerInfo;
import com.ruoyi.system.domain.agent.AgentLlmResponse;
import com.ruoyi.system.domain.agent.SalesSilentCustomerRecommendation;
import com.ruoyi.system.mapper.CustomerAiAnalysisMapper;
import com.ruoyi.system.mapper.CustomerInfoMapper;
import com.ruoyi.system.service.agent.IAgentLlmGateway;
import com.ruoyi.system.service.helper.CustomerVisibilityHelper;

/**
 * 沉默客户唤醒服务测试。
 */
public class SalesAgentSilentCustomerServiceImplTest
{
    @InjectMocks
    private SalesAgentSilentCustomerServiceImpl silentCustomerService;

    @Mock
    private CustomerInfoMapper customerInfoMapper;

    @Mock
    private CustomerAiAnalysisMapper customerAiAnalysisMapper;

    @Mock
    private CustomerVisibilityHelper customerVisibilityHelper;

    @Mock
    private IAgentLlmGateway agentLlmGateway;

    @BeforeEach
    public void setUp()
    {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    public void recommendSilentCustomers_noCustomers_shouldReturnEmpty()
    {
        when(customerInfoMapper.selectCustomerInfoList(any())).thenReturn(Collections.emptyList());

        List<SalesSilentCustomerRecommendation> rows = silentCustomerService.recommendSilentCustomers(14, 10, false);

        assertTrue(rows.isEmpty());
    }

    @Test
    public void recommendSilentCustomers_llmFailure_shouldUseRuleFallback()
    {
        when(customerInfoMapper.selectCustomerInfoList(any())).thenReturn(Arrays.asList(customer(1L, "A客户", "A", 35), customer(2L, "B客户", "C", 5)));
        when(customerAiAnalysisMapper.selectByCustomerId(1L)).thenReturn(analysis(90, "A", "high"));
        when(customerAiAnalysisMapper.selectByCustomerId(2L)).thenReturn(analysis(60, "B", "low"));
        when(agentLlmGateway.chat(any())).thenReturn(AgentLlmResponse.failure("CONFIG_MISSING", "missing key", null, null, 1L, 0));

        List<SalesSilentCustomerRecommendation> rows = silentCustomerService.recommendSilentCustomers(14, 10, false);

        assertEquals(1, rows.size());
        assertEquals(1L, rows.get(0).getCustomerId());
        assertEquals("rule_fallback", rows.get(0).getRecommendationSource());
        assertEquals("high", rows.get(0).getUrgencyLevel());
        assertFalse(rows.get(0).getSuggestedScript().isEmpty());
    }

    @Test
    public void recommendSilentCustomers_llmSuccess_shouldApplyLlmResult()
    {
        when(customerInfoMapper.selectCustomerInfoList(any())).thenReturn(Arrays.asList(customer(1L, "A客户", "A", 35), customer(2L, "B客户", "B", 20)));
        when(customerAiAnalysisMapper.selectByCustomerId(1L)).thenReturn(analysis(90, "A", "high"));
        when(customerAiAnalysisMapper.selectByCustomerId(2L)).thenReturn(analysis(80, "B", "medium"));
        JSONObject root = new JSONObject();
        JSONArray items = new JSONArray();
        JSONObject item = new JSONObject();
        item.put("customerId", 2L);
        item.put("reason", "近期仍有价值但沉默较久");
        item.put("silentReason", "超过20天未触达");
        item.put("wakeupMethod", "微信轻触达");
        item.put("suggestedScript", "您好，想确认一下最新选址计划。");
        item.put("nextAction", "今天先微信触达");
        item.put("urgencyLevel", "medium");
        item.put("risk", "可能被竞品跟进");
        items.add(item);
        root.put("items", items);
        when(agentLlmGateway.chat(any())).thenReturn(AgentLlmResponse.success(root.toJSONString(), root.toJSONString(), root, "test-model", 10L, 0));

        List<SalesSilentCustomerRecommendation> rows = silentCustomerService.recommendSilentCustomers(14, 1, true);

        assertEquals(1, rows.size());
        assertEquals(2L, rows.get(0).getCustomerId());
        assertEquals("llm_enriched", rows.get(0).getRecommendationSource());
        assertEquals("微信轻触达", rows.get(0).getWakeupMethod());
        assertEquals("今天先微信触达", rows.get(0).getNextAction());
        assertTrue(rows.get(0).getRisks().contains("可能被竞品跟进"));
    }

    @Test
    public void recommendSilentCustomers_shouldExcludePoolAndClosedCustomers()
    {
        CustomerInfo normal = customer(1L, "正常沉默客户", "A", 35);
        CustomerInfo pool = customer(2L, "公海沉默客户", "A", 60);
        pool.setIsInPool(1);
        CustomerInfo closed = customer(3L, "已成交沉默客户", "A", 60);
        closed.setCustomerStatus(2);
        when(customerInfoMapper.selectCustomerInfoList(any())).thenReturn(Arrays.asList(pool, closed, normal));
        when(customerAiAnalysisMapper.selectByCustomerId(1L)).thenReturn(analysis(90, "A", "high"));
        when(agentLlmGateway.chat(any())).thenReturn(AgentLlmResponse.failure("CONFIG_MISSING", "missing key", null, null, 1L, 0));

        List<SalesSilentCustomerRecommendation> rows = silentCustomerService.recommendSilentCustomers(14, 10, false);

        assertEquals(1, rows.size());
        assertEquals(1L, rows.get(0).getCustomerId());
        assertFalse(rows.stream().anyMatch(item -> Long.valueOf(2L).equals(item.getCustomerId())));
        assertFalse(rows.stream().anyMatch(item -> Long.valueOf(3L).equals(item.getCustomerId())));
    }

    private CustomerInfo customer(Long id, String name, String intention, int daysAgo)
    {
        CustomerInfo customer = new CustomerInfo();
        customer.setId(id);
        customer.setCustomerName(name);
        customer.setContactPerson("张三");
        customer.setContactPhone("13800000000");
        customer.setIntention(intention);
        customer.setCustomerStatus(1);
        customer.setIsInPool(0);
        customer.setLastFollowTime(daysAgo(daysAgo));
        return customer;
    }

    private CustomerAiAnalysis analysis(Integer score, String level, String riskLevel)
    {
        CustomerAiAnalysis analysis = new CustomerAiAnalysis();
        analysis.setAiScore(score);
        analysis.setAiLevel(level);
        analysis.setRiskLevel(riskLevel);
        return analysis;
    }

    private java.util.Date daysAgo(int days)
    {
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DAY_OF_YEAR, -days);
        return calendar.getTime();
    }
}
