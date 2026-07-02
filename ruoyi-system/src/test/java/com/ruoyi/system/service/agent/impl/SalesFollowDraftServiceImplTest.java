package com.ruoyi.system.service.agent.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import com.ruoyi.system.domain.agent.AgentConversation;
import com.ruoyi.system.domain.agent.AgentLlmResponse;
import com.ruoyi.system.domain.agent.SalesFollowDraftRequest;
import com.ruoyi.system.domain.agent.SalesFollowDraftResponse;
import com.ruoyi.system.mapper.AgentConversationMapper;
import com.ruoyi.system.mapper.AgentMessageMapper;
import com.ruoyi.system.service.agent.IAgentLlmGateway;
import com.ruoyi.system.service.agent.ISalesAgentToolService;

/**
 * Sales follow draft service tests.
 */
public class SalesFollowDraftServiceImplTest
{
    @InjectMocks
    private SalesFollowDraftServiceImpl draftService;

    @Mock
    private IAgentLlmGateway agentLlmGateway;

    @Mock
    private AgentConversationMapper agentConversationMapper;

    @Mock
    private AgentMessageMapper agentMessageMapper;

    @Mock
    private ISalesAgentToolService salesAgentToolService;

    @BeforeEach
    public void setUp()
    {
        MockitoAnnotations.openMocks(this);
        when(agentMessageMapper.selectByConversationId(anyLong(), anyInt())).thenReturn(Collections.emptyList());
        when(agentConversationMapper.insertAgentConversation(any(AgentConversation.class))).thenAnswer(invocation -> {
            AgentConversation conversation = invocation.getArgument(0);
            conversation.setId(200L);
            conversation.setConversationNo("AGT-test");
            return 1;
        });
        when(salesAgentToolService.queryCustomer(1L)).thenReturn(customerMap());
        when(salesAgentToolService.queryCustomerAi(1L)).thenReturn(Collections.singletonMap("aiLevel", "A"));
        when(salesAgentToolService.queryRecentFollows(1L, 5)).thenReturn(Collections.emptyList());
        when(salesAgentToolService.queryRecentAudioSummaries(1L, 3)).thenReturn(Collections.emptyList());
    }

    @Test
    public void generateDraft_missingCustomer_shouldReturnValidationError()
    {
        SalesFollowDraftRequest request = new SalesFollowDraftRequest();
        request.setUserRequirement("\u751f\u6210\u8349\u7a3f");

        SalesFollowDraftResponse response = draftService.generateDraft(request);

        assertFalse(response.isSuccess());
        assertEquals("CUSTOMER_REQUIRED", response.getErrorCode());
    }

    @Test
    public void generateDraft_llmSuccess_shouldReturnDraftAndPersistMessages()
    {
        SalesFollowDraftRequest request = new SalesFollowDraftRequest();
        request.setCustomerId(1L);
        request.setUserRequirement("\u504f\u7535\u8bdd\u8ddf\u8fdb\u573a\u666f");
        JSONObject json = new JSONObject();
        json.put("draftContent", "\u5df2\u4e0e\u5ba2\u6237\u6c9f\u901a\u9700\u6c42\uff0c\u5efa\u8bae\u7ee7\u7eed\u786e\u8ba4\u5382\u623f\u9762\u79ef\u548c\u9009\u5740\u5468\u671f\u3002");
        json.put("customerSituation", "\u5ba2\u6237\u6709\u521d\u6b65\u610f\u5411");
        json.put("followType", "\u7535\u8bdd");
        json.put("nextPlan", "\u660e\u5929\u518d\u6b21\u7535\u8bdd\u786e\u8ba4");
        json.put("nextFollowTimeText", "\u660e\u5929\u4e0a\u5348");
        json.put("suggestedScript", "\u60a8\u597d\uff0c\u6211\u60f3\u7ee7\u7eed\u786e\u8ba4\u4e00\u4e0b\u60a8\u7684\u9009\u5740\u8ba1\u5212\u3002");
        JSONArray risks = new JSONArray();
        risks.add("\u9700\u6838\u5bf9\u9884\u7b97");
        json.put("risks", risks);
        JSONArray evidence = new JSONArray();
        evidence.add("customer.intention");
        json.put("evidenceFields", evidence);
        when(agentLlmGateway.chat(any()))
                .thenReturn(AgentLlmResponse.success(json.toJSONString(), json.toJSONString(), json, "test-model", 15L, 0));

        SalesFollowDraftResponse response = draftService.generateDraft(request);

        assertTrue(response.isSuccess());
        assertEquals(200L, response.getConversationId());
        assertEquals("\u7535\u8bdd", response.getFollowType());
        assertTrue(response.getRisks().contains("\u9700\u6838\u5bf9\u9884\u7b97"));
        assertEquals("test-model", response.getModelName());
        verify(agentMessageMapper, org.mockito.Mockito.times(2)).insertAgentMessage(any());
        verify(agentConversationMapper).touchConversation(200L, 2);
    }

    @Test
    public void generateDraft_llmFailure_shouldReturnFailure()
    {
        SalesFollowDraftRequest request = new SalesFollowDraftRequest();
        request.setCustomerId(1L);
        when(agentLlmGateway.chat(any()))
                .thenReturn(AgentLlmResponse.failure("CONFIG_MISSING", "missing key", null, null, 1L, 0));

        SalesFollowDraftResponse response = draftService.generateDraft(request);

        assertFalse(response.isSuccess());
        assertEquals("CONFIG_MISSING", response.getErrorCode());
    }

    @Test
    public void generateDraft_poolCustomer_shouldGuardBeforeContact()
    {
        SalesFollowDraftRequest request = new SalesFollowDraftRequest();
        request.setCustomerId(2L);
        Map<String, Object> customer = customerMap(2L);
        customer.put("isInPool", 1);
        mockContext(2L, customer, Collections.singletonMap("aiLevel", "A"), Collections.emptyList());
        when(agentLlmGateway.chat(any())).thenReturn(llmSuccess(unsafeDraftJson()));

        SalesFollowDraftResponse response = draftService.generateDraft(request);

        assertTrue(response.isSuccess());
        assertEquals("\u5176\u4ed6", response.getFollowType());
        assertTrue(response.getDraftContent().contains("\u516c\u6d77\u6c60"));
        assertTrue(response.getNextPlan().contains("\u516c\u6d77\u8ba4\u9886") || response.getNextPlan().contains("\u5206\u914d\u6743\u9650"));
        assertTrue(response.getSuggestedScript().contains("\u5185\u90e8\u5904\u7406"));
        assertTrue(response.getRisks().contains("\u516c\u6d77\u5ba2\u6237\u89e6\u8fbe\u524d\u9700\u786e\u8ba4\u8ba4\u9886\u6216\u5206\u914d\u6743\u9650"));
        assertTrue(response.getEvidenceFields().contains("customer.isInPool"));
    }

    @Test
    public void generateDraft_highRisk_shouldUseLowPressureScript()
    {
        SalesFollowDraftRequest request = new SalesFollowDraftRequest();
        request.setCustomerId(3L);
        Map<String, Object> customer = customerMap(3L);
        Map<String, Object> customerAi = new LinkedHashMap<>();
        customerAi.put("aiLevel", "B");
        customerAi.put("riskLevel", "high");
        mockContext(3L, customer, customerAi, recentFollowList("\u5ba2\u6237\u4e0a\u5468\u8868\u793a\u9700\u8981\u518d\u770b\u65b9\u6848"));
        when(agentLlmGateway.chat(any())).thenReturn(llmSuccess(unsafeDraftJson()));

        SalesFollowDraftResponse response = draftService.generateDraft(request);

        assertTrue(response.isSuccess());
        assertFalse(response.getSuggestedScript().contains("\u903c\u5355"));
        assertFalse(response.getSuggestedScript().contains("\u7acb\u5373\u6210\u4ea4"));
        assertTrue(response.getSuggestedScript().contains("\u5148\u4e0d\u6253\u6270\u60a8\u505a\u51b3\u5b9a"));
        assertTrue(response.getRisks().contains("\u5ba2\u6237AI\u98ce\u9669\u8f83\u9ad8\uff0c\u9700\u5148\u6838\u5bf9\u98ce\u9669\u539f\u56e0\u548c\u6700\u8fd1\u4e00\u6b21\u6c9f\u901a"));
        assertTrue(response.getEvidenceFields().contains("customerAi.riskLevel"));
    }

    @Test
    public void generateDraft_closedCustomer_shouldUseMaintenancePlan()
    {
        SalesFollowDraftRequest request = new SalesFollowDraftRequest();
        request.setCustomerId(4L);
        Map<String, Object> customer = customerMap(4L);
        customer.put("customerStatus", 2);
        mockContext(4L, customer, Collections.singletonMap("aiLevel", "A"), recentFollowList("\u5df2\u6210\u4ea4\u56de\u8bbf"));
        when(agentLlmGateway.chat(any())).thenReturn(llmSuccess(unsafeDraftJson()));

        SalesFollowDraftResponse response = draftService.generateDraft(request);

        assertTrue(response.isSuccess());
        assertTrue(response.getDraftContent().contains("\u5df2\u6210\u4ea4"));
        assertTrue(response.getDraftContent().contains("\u6ee1\u610f\u5ea6"));
        assertTrue(response.getNextPlan().contains("\u590d\u8d2d") || response.getNextPlan().contains("\u8f6c\u4ecb"));
        assertTrue(response.getSuggestedScript().contains("\u56de\u8bbf"));
        assertTrue(response.getRisks().contains("\u5df2\u6210\u4ea4\u5ba2\u6237\u4e0d\u5efa\u8bae\u4f7f\u7528\u62d3\u5c55\u578b\u903c\u5355\u8bdd\u672f"));
        assertTrue(response.getEvidenceFields().contains("customer.customerStatus"));
    }

    private Map<String, Object> customerMap()
    {
        return customerMap(1L);
    }

    private Map<String, Object> customerMap(Long customerId)
    {
        Map<String, Object> customer = new LinkedHashMap<>();
        customer.put("id", customerId);
        customer.put("customerName", "\u6d4b\u8bd5\u5ba2\u6237");
        customer.put("intention", "A");
        return customer;
    }

    private void mockContext(Long customerId, Map<String, Object> customer, Map<String, Object> customerAi, List<Map<String, Object>> recentFollows)
    {
        when(salesAgentToolService.queryCustomer(customerId)).thenReturn(customer);
        when(salesAgentToolService.queryCustomerAi(customerId)).thenReturn(customerAi);
        when(salesAgentToolService.queryRecentFollows(customerId, 5)).thenReturn(recentFollows);
        when(salesAgentToolService.queryRecentAudioSummaries(customerId, 3)).thenReturn(Collections.emptyList());
    }

    private List<Map<String, Object>> recentFollowList(String content)
    {
        Map<String, Object> follow = new LinkedHashMap<>();
        follow.put("content", content);
        return Collections.singletonList(follow);
    }

    private JSONObject unsafeDraftJson()
    {
        JSONObject json = new JSONObject();
        json.put("draftContent", "\u4eca\u5929\u76f4\u63a5\u8054\u7cfb\u5ba2\u6237\u63a8\u8fdb\u6210\u4ea4\u3002");
        json.put("customerSituation", "\u5ba2\u6237\u6709\u610f\u5411");
        json.put("followType", "\u7535\u8bdd");
        json.put("nextPlan", "\u4eca\u5929\u903c\u5355");
        json.put("nextFollowTimeText", "\u4eca\u5929");
        json.put("suggestedScript", "\u60a8\u597d\uff0c\u5efa\u8bae\u4eca\u5929\u7acb\u5373\u6210\u4ea4\uff0c\u6211\u4eec\u73b0\u5728\u903c\u5355\u786e\u8ba4\u3002");
        json.put("risks", new JSONArray());
        json.put("evidenceFields", new JSONArray());
        return json;
    }

    private AgentLlmResponse llmSuccess(JSONObject json)
    {
        return AgentLlmResponse.success(json.toJSONString(), json.toJSONString(), json, "test-model", 15L, 0);
    }
}
