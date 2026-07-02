package com.ruoyi.system.service.agent.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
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
import com.ruoyi.system.domain.agent.AgentLlmRequest;
import com.ruoyi.system.domain.agent.AgentLlmResponse;
import com.ruoyi.system.domain.agent.AgentMessage;
import com.ruoyi.system.domain.agent.SalesAgentAdoptRequest;
import com.ruoyi.system.domain.agent.SalesAgentAdoptResponse;
import com.ruoyi.system.domain.agent.SalesAgentChatRequest;
import com.ruoyi.system.domain.agent.SalesAgentChatResponse;
import com.ruoyi.system.domain.agent.SalesFollowDraftResponse;
import com.ruoyi.system.domain.agent.SalesPriorityRecommendation;
import com.ruoyi.system.mapper.AgentConversationMapper;
import com.ruoyi.system.mapper.AgentMessageMapper;
import com.ruoyi.system.service.agent.IAgentLlmGateway;
import com.ruoyi.system.service.agent.ISalesAgentAdoptionService;
import com.ruoyi.system.service.agent.ISalesAgentRecommendationService;
import com.ruoyi.system.service.agent.ISalesAudioFollowDraftService;
import com.ruoyi.system.service.agent.ISalesAgentToolService;
import com.ruoyi.system.service.agent.ISalesFollowDraftService;

/**
 * Sales Agent chat service tests.
 */
public class SalesAgentChatServiceImplTest
{
    @InjectMocks
    private SalesAgentChatServiceImpl chatService;

    @Mock
    private IAgentLlmGateway agentLlmGateway;

    @Mock
    private AgentConversationMapper agentConversationMapper;

    @Mock
    private AgentMessageMapper agentMessageMapper;

    @Mock
    private ISalesAgentToolService salesAgentToolService;

    @Mock
    private ISalesAgentRecommendationService salesAgentRecommendationService;

    @Mock
    private ISalesFollowDraftService salesFollowDraftService;

    @Mock
    private ISalesAudioFollowDraftService salesAudioFollowDraftService;

    @Mock
    private ISalesAgentAdoptionService salesAgentAdoptionService;

    @BeforeEach
    public void setUp()
    {
        MockitoAnnotations.openMocks(this);
        when(agentMessageMapper.selectByConversationId(org.mockito.ArgumentMatchers.anyLong(), org.mockito.ArgumentMatchers.anyInt()))
                .thenReturn(Collections.emptyList());
        when(agentConversationMapper.insertAgentConversation(org.mockito.ArgumentMatchers.any(AgentConversation.class)))
                .thenAnswer(invocation -> {
                    AgentConversation conversation = invocation.getArgument(0);
                    conversation.setId(100L);
                    return 1;
                });
    }

    @Test
    public void chat_emptyMessage_shouldReturnValidationError()
    {
        SalesAgentChatRequest request = new SalesAgentChatRequest();
        request.setMessage("   ");

        SalesAgentChatResponse response = chatService.chat(request);

        assertFalse(response.isSuccess());
        assertEquals("EMPTY_MESSAGE", response.getErrorCode());
    }

    @Test
    public void chat_llmSuccess_shouldReturnAnswerAndSuggestions()
    {
        SalesAgentChatRequest request = new SalesAgentChatRequest();
        request.setMessage("\u4eca\u5929\u5e94\u8be5\u600e\u4e48\u8ddf\u8fdb\u5ba2\u6237");
        JSONObject json = new JSONObject();
        json.put("answer", "\u4f18\u5148\u8054\u7cfbA\u7c7b\u4e14\u8d85\u8fc714\u5929\u672a\u8ddf\u8fdb\u7684\u5ba2\u6237");
        JSONArray suggestions = new JSONArray();
        suggestions.add("\u5e2e\u6211\u751f\u6210\u7535\u8bdd\u8bdd\u672f");
        json.put("suggestions", suggestions);
        when(agentLlmGateway.chat(org.mockito.ArgumentMatchers.any()))
                .thenReturn(AgentLlmResponse.success(json.toJSONString(), json.toJSONString(), json, "test-model", 12L, 0));

        SalesAgentChatResponse response = chatService.chat(request);

        assertTrue(response.isSuccess());
        assertEquals("\u4f18\u5148\u8054\u7cfbA\u7c7b\u4e14\u8d85\u8fc714\u5929\u672a\u8ddf\u8fdb\u7684\u5ba2\u6237", response.getAnswer());
        assertEquals(100L, response.getConversationId());
        assertEquals(1, response.getSuggestions().size());
        assertEquals("test-model", response.getModelName());
        assertNull(response.getConfidenceLevel());
        assertTrue(response.getEvidenceFields().isEmpty());
        verify(agentMessageMapper, org.mockito.Mockito.times(2)).insertAgentMessage(org.mockito.ArgumentMatchers.any());
        verify(agentConversationMapper).touchConversation(100L, 2);
    }

    @Test
    public void chat_llmFailureForPlainQuestion_shouldReturnLocalFallbackAnswer()
    {
        SalesAgentChatRequest request = new SalesAgentChatRequest();
        request.setMessage("你是谁");
        when(agentLlmGateway.chat(org.mockito.ArgumentMatchers.any()))
                .thenReturn(AgentLlmResponse.failure("CONFIG_MISSING", "missing key", null, null, 1L, 0));

        SalesAgentChatResponse response = chatService.chat(request);

        assertTrue(response.isSuccess());
        assertEquals("chat", response.getIntent());
        assertTrue(response.getAnswer().contains("销售跟进助手"));
        assertTrue(response.getAnswer().contains("日常办公助手"));
    }

    @Test
    public void chat_todayPriorityIntent_shouldCallRecommendationTool()
    {
        SalesAgentChatRequest request = new SalesAgentChatRequest();
        request.setMessage("\u4eca\u5929\u6211\u5e94\u8be5\u4f18\u5148\u8ddf\u8fdb\u54ea\u4e9b\u5ba2\u6237");
        SalesPriorityRecommendation item = new SalesPriorityRecommendation();
        item.setCustomerId(1L);
        item.setCustomerName("\u5ba2\u6237A");
        item.setPriorityLevel("high");
        item.setPriorityScore(92);
        item.setConclusion("\u4eca\u5929\u4f18\u5148\u7535\u8bdd\u63a8\u8fdb\uff0c\u786e\u8ba4\u5165\u9a7b\u65f6\u95f4");
        item.setActionType("\u7535\u8bdd\u63a8\u8fdb");
        item.setActionDeadlineText("\u4eca\u5929\u4e0b\u73ed\u524d");
        item.setNextAction("\u786e\u8ba4\u9884\u7b97\u548c\u51b3\u7b56\u4eba");
        item.setSuggestedScript("\u60a8\u597d\uff0c\u6211\u60f3\u548c\u60a8\u786e\u8ba4\u4e00\u4e0b\u5165\u9a7b\u8ba1\u5212\u3002");
        item.setReasons(Collections.singletonList("\u8d85\u8fc714\u5929\u672a\u8ddf\u8fdb"));
        item.setRisks(Collections.singletonList("\u53ef\u80fd\u88ab\u7ade\u54c1\u622a\u7559"));
        item.setManualCheckItems(Collections.singletonList("\u6838\u5bf9\u6700\u8fd1\u4e00\u6b21\u901a\u8bdd\u8bb0\u5f55"));
        when(salesAgentRecommendationService.recommendTodayPriority(10, false))
                .thenReturn(Collections.singletonList(item));

        SalesAgentChatResponse response = chatService.chat(request);

        assertTrue(response.isSuccess());
        assertEquals("today_priority", response.getIntent());
        assertEquals("recommendTodayPriority", response.getToolName());
        assertTrue(response.getAnswer().contains("\u7ed3\u8bba"));
        assertTrue(response.getAnswer().contains("\u5ba2\u6237A"));
        assertTrue(response.getAnswer().contains("\u7535\u8bdd\u63a8\u8fdb"));
        assertTrue(response.getAnswer().contains("\u8bdd\u672f"));
        assertTrue(response.getAnswer().contains("\u9700\u786e\u8ba4"));
        assertEquals(100L, response.getConversationId());
        verify(agentMessageMapper, org.mockito.Mockito.times(2)).insertAgentMessage(org.mockito.ArgumentMatchers.any());
    }

    @Test
    public void chat_todayPriorityNaturalQuestion_shouldCallRecommendationTool()
    {
        SalesAgentChatRequest request = new SalesAgentChatRequest();
        request.setMessage("\u4eca\u5929\u5e94\u8be5\u8ddf\u8fdb\u54ea\u4e9b\u5ba2\u6237\uff1f");
        SalesPriorityRecommendation item = new SalesPriorityRecommendation();
        item.setCustomerId(2L);
        item.setCustomerName("\u5ba2\u6237B");
        when(salesAgentRecommendationService.recommendTodayPriority(10, false))
                .thenReturn(Collections.singletonList(item));

        SalesAgentChatResponse response = chatService.chat(request);

        assertTrue(response.isSuccess());
        assertEquals("today_priority", response.getIntent());
        assertEquals("recommendTodayPriority", response.getToolName());
        assertEquals(100L, response.getConversationId());
        verify(agentMessageMapper, org.mockito.Mockito.times(2)).insertAgentMessage(org.mockito.ArgumentMatchers.any());
    }

    @Test
    public void chat_customerOverviewNaturalQuestion_shouldReadCustomersAndPriority()
    {
        SalesAgentChatRequest request = new SalesAgentChatRequest();
        request.setMessage("\u73b0\u5728\u5ba2\u6237\u6709\u54ea\u4e9b\uff0c\u7136\u540e\u54ea\u4e9b\u9700\u8981\u91cd\u70b9\u5173\u6ce8\u7684\uff1f");
        Map<String, Object> customerA = new HashMap<>();
        customerA.put("id", 1L);
        customerA.put("customerName", "\u5ba2\u6237A");
        customerA.put("customerStatus", 1);
        customerA.put("intention", "\u9ad8\u610f\u5411");
        customerA.put("lastFollowTime", "2026-05-10T10:00:00");
        Map<String, Object> customerB = new HashMap<>();
        customerB.put("id", 2L);
        customerB.put("customerName", "\u5ba2\u6237B");
        customerB.put("customerStatus", 0);
        customerB.put("isInPool", 1);
        when(salesAgentToolService.searchCustomers("", 20))
                .thenReturn(java.util.Arrays.asList(customerA, customerB));
        SalesPriorityRecommendation item = new SalesPriorityRecommendation();
        item.setCustomerId(2L);
        item.setCustomerName("\u5ba2\u6237B");
        item.setPriorityLevel("high");
        item.setPriorityScore(91);
        item.setConclusion("\u516c\u6d77\u5ba2\u6237\u9700\u5148\u786e\u8ba4\u6743\u9650");
        item.setActionType("\u6743\u9650\u786e\u8ba4");
        item.setRisks(Collections.singletonList("\u516c\u6d77\u89e6\u8fbe\u98ce\u9669"));
        when(salesAgentRecommendationService.recommendTodayPriority(10, false))
                .thenReturn(Collections.singletonList(item));

        SalesAgentChatResponse response = chatService.chat(request);

        assertTrue(response.isSuccess());
        assertEquals("customer_overview", response.getIntent());
        assertEquals("recommendTodayPriority", response.getToolName());
        assertTrue(response.getAnswer().contains("\u5ba2\u6237\u76d8\u70b9"));
        assertTrue(response.getAnswer().contains("\u5ba2\u6237A"));
        assertTrue(response.getAnswer().contains("\u5ba2\u6237B"));
        assertTrue(response.getAnswer().contains("\u9700\u8981\u91cd\u70b9\u5173\u6ce8"));
        assertTrue(response.getAnswer().contains("\u6570\u636e\u8d28\u91cf\u63d0\u793a"));
        assertTrue(response.getAnswer().contains("\u7f3a\u5c11\u610f\u5411\u5b57\u6bb5"));
        assertTrue(response.getAnswer().contains("\u516c\u6d77\u5ba2\u6237\u9700\u5148\u786e\u8ba4\u6743\u9650"));
        verify(salesAgentToolService).searchCustomers("", 20);
        verify(salesAgentRecommendationService).recommendTodayPriority(10, false);
    }

    @Test
    public void chat_lowIntentCustomerListQuestion_shouldUseCustomerOverviewTool()
    {
        SalesAgentChatRequest request = new SalesAgentChatRequest();
        request.setMessage("\u6211\u8fd9\u4e9b\u5ba2\u6237\u54ea\u4e9b\u770b\u8d77\u6765\u8fd8\u4e0d\u7b97\u6709\u610f\u5411\u7684\uff1f");
        Map<String, Object> customer = new HashMap<>();
        customer.put("id", 26L);
        customer.put("customerName", "\u5ba2\u6237\u4f4e\u610f\u5411");
        customer.put("customerStatus", 0);
        customer.put("intention", "D\u7c7b\u5ba2\u6237");
        when(salesAgentToolService.searchCustomers("", 20))
                .thenReturn(Collections.singletonList(customer));
        SalesPriorityRecommendation item = new SalesPriorityRecommendation();
        item.setCustomerId(26L);
        item.setCustomerName("\u5ba2\u6237\u4f4e\u610f\u5411");
        item.setCustomerStatus(0);
        item.setAiScore(10);
        item.setAiLevel("D");
        item.setRiskLevel("high");
        when(salesAgentRecommendationService.recommendTodayPriority(10, false))
                .thenReturn(Collections.singletonList(item));

        SalesAgentChatResponse response = chatService.chat(request);

        assertTrue(response.isSuccess());
        assertEquals("customer_overview", response.getIntent());
        assertEquals("recommendTodayPriority", response.getToolName());
        assertTrue(response.getAnswer().contains("\u770b\u8d77\u6765\u8fd8\u4e0d\u7b97\u6709\u610f\u5411"));
        assertTrue(response.getAnswer().contains("\u5ba2\u6237\u4f4e\u610f\u5411"));
        assertTrue(response.getAnswer().contains("AI\u8bc4\u520610\u5206"));
    }

    @Test
    public void chat_generalLowIntentAdvice_shouldStayChatAndNotRecommendCustomers()
    {
        SalesAgentChatRequest request = new SalesAgentChatRequest();
        request.setMessage("\u5ba2\u6237\u5982\u679c\u610f\u5411\u5ea6\u4e0d\u9ad8\u6211\u8be5\u600e\u4e48\u529e\u5462\uff1f");
        JSONObject json = new JSONObject();
        json.put("answer", "\u4f4e\u610f\u5411\u5ba2\u6237\u5148\u5224\u65ad\u539f\u56e0\uff0c\u518d\u7528\u4f4e\u95e8\u69db\u4e0b\u4e00\u6b65\u63a8\u8fdb\uff0c\u4e0d\u8981\u76f4\u63a5\u786c\u63a8\u6210\u4ea4\u3002");
        JSONArray suggestions = new JSONArray();
        suggestions.add("\u5e2e\u6211\u751f\u6210\u4f4e\u610f\u5411\u5ba2\u6237\u8bdd\u672f");
        json.put("suggestions", suggestions);
        when(agentLlmGateway.chat(org.mockito.ArgumentMatchers.any()))
                .thenAnswer(invocation -> {
                    AgentLlmRequest llmRequest = invocation.getArgument(0);
                    assertFalse("sales_agent_intent_router".equals(llmRequest.getScenario()));
                    return AgentLlmResponse.success(json.toJSONString(), json.toJSONString(), json, "advice-model", 9L, 0);
                });

        SalesAgentChatResponse response = chatService.chat(request);

        assertTrue(response.isSuccess());
        assertEquals("chat", response.getIntent());
        assertTrue(response.getAnswer().contains("\u4f4e\u610f\u5411\u5ba2\u6237"));
        assertEquals(1, response.getSuggestions().size());
        verify(salesAgentRecommendationService, org.mockito.Mockito.never())
                .recommendTodayPriority(org.mockito.ArgumentMatchers.anyInt(), org.mockito.ArgumentMatchers.anyBoolean());
    }

    @Test
    public void chat_generalPriorityMethod_shouldStayChatAndNotRecommendCustomers()
    {
        SalesAgentChatRequest request = new SalesAgentChatRequest();
        request.setMessage("\u5ba2\u6237\u4f18\u5148\u7ea7\u5e94\u8be5\u600e\u4e48\u5224\u65ad\uff1f");
        JSONObject json = new JSONObject();
        json.put("answer", "\u53ef\u4ee5\u4ece\u610f\u5411\u3001\u9700\u6c42\u3001\u9884\u7b97\u3001\u65f6\u95f4\u548c\u98ce\u9669\u4e94\u4e2a\u7ef4\u5ea6\u5224\u65ad\u5ba2\u6237\u4f18\u5148\u7ea7\u3002");
        json.put("suggestions", new JSONArray());
        when(agentLlmGateway.chat(org.mockito.ArgumentMatchers.any()))
                .thenAnswer(invocation -> {
                    AgentLlmRequest llmRequest = invocation.getArgument(0);
                    assertFalse("sales_agent_intent_router".equals(llmRequest.getScenario()));
                    return AgentLlmResponse.success(json.toJSONString(), json.toJSONString(), json, "advice-model", 9L, 0);
                });

        SalesAgentChatResponse response = chatService.chat(request);

        assertTrue(response.isSuccess());
        assertEquals("chat", response.getIntent());
        assertTrue(response.getAnswer().contains("\u4e94\u4e2a\u7ef4\u5ea6"));
        verify(salesAgentRecommendationService, org.mockito.Mockito.never())
                .recommendTodayPriority(org.mockito.ArgumentMatchers.anyInt(), org.mockito.ArgumentMatchers.anyBoolean());
    }

    @Test
    public void chat_routerCustomerContextWithoutCustomer_shouldFallBackToChatNotOverview()
    {
        SalesAgentChatRequest request = new SalesAgentChatRequest();
        request.setMessage("\u5e2e\u6211\u5206\u6790\u4e00\u4e0b\u5ba2\u6237\u610f\u5411\u98ce\u9669");
        JSONObject routeJson = new JSONObject();
        routeJson.put("intent", "customer_context");
        routeJson.put("confidence", 0.9D);
        routeJson.put("customerName", "");
        JSONObject answerJson = new JSONObject();
        answerJson.put("answer", "\u6ca1\u6709\u5177\u4f53\u5ba2\u6237\u65f6\uff0c\u5148\u7528\u610f\u5411\u3001\u9884\u7b97\u3001\u65f6\u95f4\u548c\u51b3\u7b56\u4eba\u56db\u9879\u6765\u5224\u65ad\u98ce\u9669\u3002");
        answerJson.put("suggestions", new JSONArray());
        when(agentLlmGateway.chat(org.mockito.ArgumentMatchers.any()))
                .thenAnswer(invocation -> {
                    AgentLlmRequest llmRequest = invocation.getArgument(0);
                    if ("sales_agent_intent_router".equals(llmRequest.getScenario()))
                    {
                        return AgentLlmResponse.success(routeJson.toJSONString(), routeJson.toJSONString(), routeJson, "router-model", 8L, 0);
                    }
                    return AgentLlmResponse.success(answerJson.toJSONString(), answerJson.toJSONString(), answerJson, "advice-model", 10L, 0);
                });

        SalesAgentChatResponse response = chatService.chat(request);

        assertTrue(response.isSuccess());
        assertEquals("chat", response.getIntent());
        assertTrue(response.getAnswer().contains("\u56db\u9879\u6765\u5224\u65ad\u98ce\u9669"));
        verify(salesAgentRecommendationService, org.mockito.Mockito.never())
                .recommendTodayPriority(org.mockito.ArgumentMatchers.anyInt(), org.mockito.ArgumentMatchers.anyBoolean());
    }

    @Test
    public void chat_routerToolIntentWithoutDataRequest_shouldFallBackToChat()
    {
        SalesAgentChatRequest request = new SalesAgentChatRequest();
        request.setMessage("\u6d41\u5931\u98ce\u9669\u5e94\u8be5\u600e\u4e48\u5224\u65ad\uff1f");
        JSONObject routeJson = new JSONObject();
        routeJson.put("intent", "customer_overview");
        routeJson.put("confidence", 0.92D);
        routeJson.put("customerName", "");
        JSONObject answerJson = new JSONObject();
        answerJson.put("answer", "\u5224\u65ad\u6d41\u5931\u98ce\u9669\u8981\u770b\u6c89\u9ed8\u5929\u6570\u3001\u9700\u6c42\u5f3a\u5ea6\u3001\u7ade\u54c1\u4fe1\u53f7\u548c\u4e0b\u6b21\u52a8\u4f5c\u662f\u5426\u660e\u786e\u3002");
        answerJson.put("suggestions", new JSONArray());
        when(agentLlmGateway.chat(org.mockito.ArgumentMatchers.any()))
                .thenAnswer(invocation -> {
                    AgentLlmRequest llmRequest = invocation.getArgument(0);
                    if ("sales_agent_intent_router".equals(llmRequest.getScenario()))
                    {
                        return AgentLlmResponse.success(routeJson.toJSONString(), routeJson.toJSONString(), routeJson, "router-model", 8L, 0);
                    }
                    return AgentLlmResponse.success(answerJson.toJSONString(), answerJson.toJSONString(), answerJson, "advice-model", 10L, 0);
                });

        SalesAgentChatResponse response = chatService.chat(request);

        assertTrue(response.isSuccess());
        assertEquals("chat", response.getIntent());
        assertTrue(response.getAnswer().contains("\u6c89\u9ed8\u5929\u6570"));
        verify(salesAgentToolService, org.mockito.Mockito.never())
                .searchCustomers(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyInt());
        verify(salesAgentRecommendationService, org.mockito.Mockito.never())
                .recommendTodayPriority(org.mockito.ArgumentMatchers.anyInt(), org.mockito.ArgumentMatchers.anyBoolean());
    }

    @Test
    public void chat_customRiskWording_shouldRouteByLlmAndReadBusinessData()
    {
        SalesAgentChatRequest request = new SalesAgentChatRequest();
        request.setMessage("\u54ea\u51e0\u4e2a\u5355\u5b50\u73b0\u5728\u6700\u4e0d\u7a33\uff0c\u5148\u76ef\u4e00\u4e0b");
        JSONObject routeJson = new JSONObject();
        routeJson.put("intent", "customer_overview");
        routeJson.put("confidence", 0.88D);
        routeJson.put("customerName", "");
        when(agentLlmGateway.chat(org.mockito.ArgumentMatchers.any()))
                .thenReturn(AgentLlmResponse.success(routeJson.toJSONString(), routeJson.toJSONString(), routeJson, "router-model", 8L, 0));
        Map<String, Object> customer = new HashMap<>();
        customer.put("id", 3L);
        customer.put("customerName", "\u98ce\u9669\u5ba2\u6237");
        customer.put("customerStatus", 0);
        when(salesAgentToolService.searchCustomers("", 20)).thenReturn(Collections.singletonList(customer));
        SalesPriorityRecommendation item = new SalesPriorityRecommendation();
        item.setCustomerId(3L);
        item.setCustomerName("\u98ce\u9669\u5ba2\u6237");
        item.setPriorityLevel("high");
        item.setRiskLevel("high");
        item.setConclusion("\u9700\u4f18\u5148\u590d\u6838\u98ce\u9669\u539f\u56e0");
        when(salesAgentRecommendationService.recommendTodayPriority(10, false))
                .thenReturn(Collections.singletonList(item));

        SalesAgentChatResponse response = chatService.chat(request);

        assertTrue(response.isSuccess());
        assertEquals("customer_overview", response.getIntent());
        assertTrue(response.getAnswer().contains("\u5ba2\u6237\u76d8\u70b9"));
        assertTrue(response.getAnswer().contains("\u98ce\u9669\u5ba2\u6237"));
        assertTrue(response.getAnswer().contains("\u9700\u8981\u91cd\u70b9\u5173\u6ce8"));
    }

    @Test
    public void chat_batchPriorityTodoIntent_shouldCreateTodosForTopRecommendations()
    {
        SalesAgentChatRequest request = new SalesAgentChatRequest();
        request.setMessage("\u628a\u4eca\u5929\u91cd\u70b9\u5ba2\u6237\u90fd\u521b\u5efa\u5f85\u529e");
        SalesPriorityRecommendation first = new SalesPriorityRecommendation();
        first.setCustomerId(11L);
        first.setCustomerName("\u5ba2\u6237A");
        first.setPriorityLevel("high");
        first.setPriorityScore(90);
        first.setActionType("\u7535\u8bdd\u590d\u8054");
        SalesPriorityRecommendation second = new SalesPriorityRecommendation();
        second.setCustomerId(12L);
        second.setCustomerName("\u5ba2\u6237B");
        second.setPriorityLevel("medium");
        second.setPriorityScore(80);
        second.setActionType("\u5fae\u4fe1\u786e\u8ba4");
        when(salesAgentRecommendationService.recommendTodayPriority(5, false))
                .thenReturn(java.util.Arrays.asList(first, second));
        when(salesAgentAdoptionService.adopt(org.mockito.ArgumentMatchers.any(SalesAgentAdoptRequest.class)))
                .thenAnswer(invocation -> {
                    SalesAgentAdoptRequest adoptRequest = invocation.getArgument(0);
                    SalesAgentAdoptResponse response = new SalesAgentAdoptResponse();
                    response.setSuccess(true);
                    response.setTodoCreated(true);
                    response.setTodoId(adoptRequest.getCustomerId() + 100);
                    return response;
                });

        SalesAgentChatResponse response = chatService.chat(request);

        assertTrue(response.isSuccess());
        assertEquals("batch_priority_todo", response.getIntent());
        assertEquals("createPriorityTodos", response.getToolName());
        assertTrue(response.getAnswer().contains("\u5df2\u6309\u4eca\u65e5\u91cd\u70b9\u5ba2\u6237\u6e05\u5355\u6267\u884c"));
        assertTrue(response.getAnswer().contains("\u5ba2\u6237A"));
        assertTrue(response.getAnswer().contains("\u5ba2\u6237B"));
        verify(salesAgentAdoptionService, org.mockito.Mockito.times(2)).adopt(org.mockito.ArgumentMatchers.any(SalesAgentAdoptRequest.class));
    }

    @Test
    public void chat_followDraftIntent_shouldCallDraftTool()
    {
        SalesAgentChatRequest request = new SalesAgentChatRequest();
        request.setMessage("\u5e2e\u6211\u751f\u6210\u8ddf\u8fdb\u8349\u7a3f");
        request.setCustomerId(1L);
        SalesFollowDraftResponse draft = new SalesFollowDraftResponse();
        draft.setSuccess(true);
        draft.setConversationId(100L);
        draft.setDraftContent("\u8ddf\u8fdb\u8349\u7a3f");
        when(salesFollowDraftService.generateDraft(org.mockito.ArgumentMatchers.any())).thenReturn(draft);

        SalesAgentChatResponse response = chatService.chat(request);

        assertTrue(response.isSuccess());
        assertEquals("follow_draft", response.getIntent());
        assertEquals("generateFollowDraft", response.getToolName());
        assertEquals("\u8ddf\u8fdb\u8349\u7a3f", response.getDraft().getDraftContent());
    }

    @Test
    public void chat_followDraftIntentWithoutCustomer_shouldAskForCustomer()
    {
        SalesAgentChatRequest request = new SalesAgentChatRequest();
        request.setMessage("\u5e2e\u6211\u751f\u6210\u8ddf\u8fdb\u8349\u7a3f");

        SalesAgentChatResponse response = chatService.chat(request);

        assertFalse(response.isSuccess());
        assertEquals("CUSTOMER_REQUIRED", response.getErrorCode());
        assertEquals("follow_draft", response.getIntent());
    }

    @Test
    public void chat_customerNameInMessage_shouldResolveCustomerContext()
    {
        SalesAgentChatRequest request = new SalesAgentChatRequest();
        request.setMessage("能不能根据强强五千万这个客户生成电话开场白");
        Map<String, Object> customer = new HashMap<>();
        customer.put("id", 88L);
        customer.put("customerName", "强强5000万");
        when(salesAgentToolService.searchCustomers("强强五千万", 3)).thenReturn(Collections.singletonList(customer));

        SalesAgentChatResponse response = chatService.chat(request);

        assertTrue(response.isSuccess());
        assertEquals("customer_context", response.getIntent());
        assertEquals("queryCustomerContext", response.getToolName());
        assertEquals(Long.valueOf(88L), request.getCustomerId());
    }

    @Test
    public void chat_followupOrdinal_shouldUsePreviousCustomerReferenceForContext()
    {
        SalesAgentChatRequest request = new SalesAgentChatRequest();
        request.setConversationId(200L);
        request.setMessage("分析第二个客户今天怎么跟进");
        AgentConversation conversation = new AgentConversation();
        conversation.setId(200L);
        conversation.setStatus("active");
        conversation.setUserId(0L);
        when(agentConversationMapper.selectById(200L)).thenReturn(conversation);
        when(agentMessageMapper.selectByConversationId(org.mockito.ArgumentMatchers.eq(200L), org.mockito.ArgumentMatchers.anyInt()))
                .thenReturn(Collections.singletonList(assistantMessageWithCustomerRefs(
                        customerRef(101L, "客户A"), customerRef(102L, "客户B"))));
        Map<String, Object> customer = new HashMap<>();
        customer.put("id", 102L);
        customer.put("customerName", "客户B");
        customer.put("customerStatus", 0);
        customer.put("isInPool", 0);
        when(salesAgentToolService.queryCustomer(102L)).thenReturn(customer);
        when(salesAgentToolService.queryCustomerAi(102L)).thenReturn(Collections.emptyMap());
        when(salesAgentToolService.queryRecentFollows(102L, 5)).thenReturn(Collections.emptyList());
        when(salesAgentToolService.queryRecentAudioSummaries(102L, 3)).thenReturn(Collections.emptyList());

        SalesAgentChatResponse response = chatService.chat(request);

        assertTrue(response.isSuccess());
        assertEquals(Long.valueOf(102L), request.getCustomerId());
        assertEquals("customer_context", response.getIntent());
        assertEquals("queryCustomerContext", response.getToolName());
        assertTrue(response.getAnswer().contains("客户B"));
        verify(agentConversationMapper).updateAgentConversation(org.mockito.ArgumentMatchers.argThat(item ->
                item != null && Long.valueOf(102L).equals(item.getCustomerId())));
    }

    @Test
    public void chat_followupOrdinalDraft_shouldUsePreviousCustomerReferenceForDraft()
    {
        SalesAgentChatRequest request = new SalesAgentChatRequest();
        request.setConversationId(201L);
        request.setMessage("给第一个客户生成跟进草稿");
        AgentConversation conversation = new AgentConversation();
        conversation.setId(201L);
        conversation.setStatus("active");
        conversation.setUserId(0L);
        when(agentConversationMapper.selectById(201L)).thenReturn(conversation);
        when(agentMessageMapper.selectByConversationId(org.mockito.ArgumentMatchers.eq(201L), org.mockito.ArgumentMatchers.anyInt()))
                .thenReturn(Collections.singletonList(assistantMessageWithCustomerRefs(
                        customerRef(301L, "客户甲"), customerRef(302L, "客户乙"))));
        SalesFollowDraftResponse draft = new SalesFollowDraftResponse();
        draft.setSuccess(true);
        draft.setConversationId(201L);
        draft.setDraftContent("客户甲跟进草稿");
        when(salesFollowDraftService.generateDraft(org.mockito.ArgumentMatchers.any())).thenReturn(draft);

        SalesAgentChatResponse response = chatService.chat(request);

        assertTrue(response.isSuccess());
        assertEquals(Long.valueOf(301L), request.getCustomerId());
        assertEquals("follow_draft", response.getIntent());
        assertEquals("generateFollowDraft", response.getToolName());
        assertEquals("客户甲跟进草稿", response.getDraft().getDraftContent());
        verify(salesFollowDraftService).generateDraft(org.mockito.ArgumentMatchers.argThat(item ->
                item != null && Long.valueOf(301L).equals(item.getCustomerId())));
    }

    @Test
    public void chat_customerContextIntent_shouldReturnActionableContextSummary()
    {
        SalesAgentChatRequest request = new SalesAgentChatRequest();
        request.setMessage("分析这个客户今天应该怎么跟进");
        request.setCustomerId(1L);
        Map<String, Object> customer = new HashMap<>();
        customer.put("id", 1L);
        customer.put("customerName", "客户A");
        customer.put("customerStatus", 1);
        customer.put("intention", "高意向");
        customer.put("industryType", "智能制造");
        customer.put("isInPool", 1);
        customer.put("ownerName", "admin");
        Map<String, Object> customerAi = new HashMap<>();
        customerAi.put("aiScore", 72);
        customerAi.put("aiLevel", "B");
        customerAi.put("riskLevel", "high");
        customerAi.put("suggestion", "先确认预算和入驻时间");
        Map<String, Object> follow = new HashMap<>();
        follow.put("followTime", "2026-05-12T10:30:00");
        follow.put("followType", "电话");
        follow.put("followContent", "客户关注交付周期");
        Map<String, Object> audio = new HashMap<>();
        audio.put("createTime", "2026-05-12T11:00:00");
        audio.put("summary", "客户提到需要内部确认");
        when(salesAgentToolService.queryCustomer(1L)).thenReturn(customer);
        when(salesAgentToolService.queryCustomerAi(1L)).thenReturn(customerAi);
        when(salesAgentToolService.queryRecentFollows(1L, 5)).thenReturn(Collections.singletonList(follow));
        when(salesAgentToolService.queryRecentAudioSummaries(1L, 3)).thenReturn(Collections.singletonList(audio));

        SalesAgentChatResponse response = chatService.chat(request);

        assertTrue(response.isSuccess());
        assertEquals("customer_context", response.getIntent());
        assertEquals("queryCustomerContext", response.getToolName());
        assertTrue(response.getAnswer().contains("客户现状"));
        assertTrue(response.getAnswer().contains("AI画像"));
        assertTrue(response.getAnswer().contains("最近跟进"));
        assertTrue(response.getAnswer().contains("通话摘要"));
        assertTrue(response.getAnswer().contains("关键判断"));
        assertTrue(response.getAnswer().contains("跟进风险"));
        assertTrue(response.getAnswer().contains("今天动作"));
        assertTrue(response.getAnswer().contains("建议话术"));
        assertTrue(response.getAnswer().contains("需人工确认"));
        assertTrue(response.getAnswer().contains("公海认领"));
    }

    @Test
    public void chat_customerContextIntent_shouldUseStructuredLlmEnhancement()
    {
        SalesAgentChatRequest request = new SalesAgentChatRequest();
        request.setMessage("帮我分析这个客户今天怎么推进");
        request.setCustomerId(2L);
        Map<String, Object> customer = new HashMap<>();
        customer.put("id", 2L);
        customer.put("customerName", "客户B");
        customer.put("customerStatus", 1);
        customer.put("isInPool", 0);
        Map<String, Object> customerAi = new HashMap<>();
        customerAi.put("aiScore", 86);
        customerAi.put("aiLevel", "A");
        customerAi.put("riskLevel", "low");
        Map<String, Object> follow = new HashMap<>();
        follow.put("followTime", "2026-05-12T09:00:00");
        follow.put("followType", "微信");
        follow.put("followContent", "客户表示本周想看场地");
        when(salesAgentToolService.queryCustomer(2L)).thenReturn(customer);
        when(salesAgentToolService.queryCustomerAi(2L)).thenReturn(customerAi);
        when(salesAgentToolService.queryRecentFollows(2L, 5)).thenReturn(Collections.singletonList(follow));
        when(salesAgentToolService.queryRecentAudioSummaries(2L, 3)).thenReturn(Collections.emptyList());
        when(agentLlmGateway.chat(org.mockito.ArgumentMatchers.any()))
                .thenReturn(customerContextEnhancementResponse("客户本周有看场地信号，今天适合推进到预约确认",
                        "今天微信确认看场地时间，并同步可选方案",
                        "您好，想和您确认一下本周看场地的时间，我这边可以先把适合的方案整理好。",
                        "确认看场地时间"));

        SalesAgentChatResponse response = chatService.chat(request);

        assertTrue(response.isSuccess());
        assertEquals("queryCustomerContext", response.getToolName());
        assertTrue(response.getAnswer().contains("客户本周有看场地信号"));
        assertTrue(response.getAnswer().contains("今天微信确认看场地时间"));
        assertTrue(response.getAnswer().contains("适合的方案整理好"));
        assertTrue(response.getAnswer().contains("确认看场地时间"));
        assertEquals("context-model", response.getModelName());
    }

    @Test
    public void chat_customerContextIntent_poolCustomer_shouldOverrideUnsafeLlmAction()
    {
        SalesAgentChatRequest request = new SalesAgentChatRequest();
        request.setMessage("这个客户今天要不要直接电话推进");
        request.setCustomerId(3L);
        Map<String, Object> customer = new HashMap<>();
        customer.put("id", 3L);
        customer.put("customerName", "公海客户");
        customer.put("customerStatus", 0);
        customer.put("isInPool", 1);
        Map<String, Object> customerAi = new HashMap<>();
        customerAi.put("riskLevel", "low");
        when(salesAgentToolService.queryCustomer(3L)).thenReturn(customer);
        when(salesAgentToolService.queryCustomerAi(3L)).thenReturn(customerAi);
        when(salesAgentToolService.queryRecentFollows(3L, 5)).thenReturn(Collections.emptyList());
        when(salesAgentToolService.queryRecentAudioSummaries(3L, 3)).thenReturn(Collections.emptyList());
        when(agentLlmGateway.chat(org.mockito.ArgumentMatchers.any()))
                .thenReturn(customerContextEnhancementResponse("客户可以直接推进",
                        "今天直接电话逼单",
                        "您好，今天请直接确认成交。",
                        "确认成交时间"));

        SalesAgentChatResponse response = chatService.chat(request);

        assertTrue(response.isSuccess());
        assertTrue(response.getAnswer().contains("公海认领"));
        assertTrue(response.getAnswer().contains("分配权限"));
        assertTrue(response.getAnswer().contains("内部处理建议"));
        assertFalse(response.getAnswer().contains("今天直接电话逼单"));
        assertFalse(response.getAnswer().contains("直接确认成交"));
    }

    @Test
    public void chat_customerContextIntent_noRecentFollow_shouldReturnFirstTouchPlan()
    {
        SalesAgentChatRequest request = new SalesAgentChatRequest();
        request.setMessage("分析这个客户今天应该怎么跟进");
        request.setCustomerId(4L);
        Map<String, Object> customer = new HashMap<>();
        customer.put("id", 4L);
        customer.put("customerName", "新客户");
        customer.put("customerStatus", 0);
        customer.put("isInPool", 0);
        when(salesAgentToolService.queryCustomer(4L)).thenReturn(customer);
        when(salesAgentToolService.queryCustomerAi(4L)).thenReturn(Collections.emptyMap());
        when(salesAgentToolService.queryRecentFollows(4L, 5)).thenReturn(Collections.emptyList());
        when(salesAgentToolService.queryRecentAudioSummaries(4L, 3)).thenReturn(Collections.emptyList());
        when(agentLlmGateway.chat(org.mockito.ArgumentMatchers.any()))
                .thenReturn(AgentLlmResponse.failure("LLM_EMPTY", "empty", null, "context-model", 5L, 0));

        SalesAgentChatResponse response = chatService.chat(request);

        assertTrue(response.isSuccess());
        assertTrue(response.getAnswer().contains("首次"));
        assertTrue(response.getAnswer().contains("补全"));
        assertTrue(response.getAnswer().contains("联系方"));
        assertTrue(response.getAnswer().contains("首\u6b21\u6709\u6548\u8ddf\u8fdb\u8bb0\u5f55"));
        assertTrue(response.getAnswer().contains("\u4f9d\u636e\u63d0\u793a"));
        assertTrue(response.getMissingInfo().contains("\u7f3a\u5c11\u5ba2\u6237AI\u753b\u50cf"));
    }

    @Test
    public void chatStream_customerContextIntent_shouldStreamStructuredPlanWithoutNarrativeRewrite()
    {
        SalesAgentChatRequest request = new SalesAgentChatRequest();
        request.setMessage("分析这个客户今天应该怎么跟进");
        request.setCustomerId(5L);
        Map<String, Object> customer = new HashMap<>();
        customer.put("id", 5L);
        customer.put("customerName", "客户C");
        customer.put("customerStatus", 1);
        customer.put("isInPool", 0);
        Map<String, Object> follow = new HashMap<>();
        follow.put("followContent", "客户希望下周确认方案");
        when(salesAgentToolService.queryCustomer(5L)).thenReturn(customer);
        when(salesAgentToolService.queryCustomerAi(5L)).thenReturn(Collections.emptyMap());
        when(salesAgentToolService.queryRecentFollows(5L, 5)).thenReturn(Collections.singletonList(follow));
        when(salesAgentToolService.queryRecentAudioSummaries(5L, 3)).thenReturn(Collections.emptyList());
        when(agentLlmGateway.chat(org.mockito.ArgumentMatchers.any()))
                .thenReturn(AgentLlmResponse.failure("LLM_EMPTY", "empty", null, "context-model", 5L, 0));

        List<String> answerDeltas = new ArrayList<>();
        SalesAgentChatResponse response = chatService.chatStream(request, (eventName, data) -> {
            if ("answer_delta".equals(eventName))
            {
                Map<?, ?> payload = (Map<?, ?>) data;
                answerDeltas.add(String.valueOf(payload.get("delta")));
            }
        });

        assertTrue(response.isSuccess());
        String streamedAnswer = String.join("", answerDeltas);
        assertTrue(streamedAnswer.contains("关键判断"));
        assertTrue(streamedAnswer.contains("建议话术"));
        assertTrue(streamedAnswer.contains("需人工确认"));
        verify(agentLlmGateway, org.mockito.Mockito.never()).chatStream(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    public void chatStream_plainChat_shouldForwardLlmDeltas()
    {
        SalesAgentChatRequest request = new SalesAgentChatRequest();
        request.setMessage("简单聊一下今天怎么跟进客户");
        when(agentLlmGateway.chatStream(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any()))
                .thenAnswer(invocation -> {
                    com.ruoyi.system.service.agent.AgentStreamCallback callback = invocation.getArgument(1);
                    callback.onEvent("answer_delta", "先联系高意向客户");
                    callback.onEvent("answer_delta", "，再处理沉默客户。");
                    return AgentLlmResponse.success("先联系高意向客户，再处理沉默客户。", "raw", null, "stream-model", 15L, 0);
                });

        List<String> answerDeltas = new ArrayList<>();
        SalesAgentChatResponse response = chatService.chatStream(request, (eventName, data) -> {
            if ("answer_delta".equals(eventName))
            {
                Map<?, ?> payload = (Map<?, ?>) data;
                answerDeltas.add(String.valueOf(payload.get("delta")));
            }
        });

        assertTrue(response.isSuccess());
        assertEquals("先联系高意向客户，再处理沉默客户。", response.getAnswer());
        assertTrue(answerDeltas.size() >= 2);
        assertTrue(String.join("", answerDeltas).contains("先联系高意向客户"));
        verify(agentLlmGateway).chatStream(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    public void chatStream_llmStreamFailure_shouldStillEmitAnswerDeltasFromBackendFallback()
    {
        SalesAgentChatRequest request = new SalesAgentChatRequest();
        request.setMessage("给我一个跟进建议");
        when(agentLlmGateway.chatStream(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any()))
                .thenReturn(AgentLlmResponse.failure("EMPTY_STREAM", "empty", null, "stream-model", 10L, 0));
        when(agentLlmGateway.chat(org.mockito.ArgumentMatchers.any()))
                .thenReturn(AgentLlmResponse.success("这是阻塞兜底回答", "raw", null, "fallback-model", 20L, 0));

        List<String> events = new ArrayList<>();
        List<String> answerDeltas = new ArrayList<>();
        SalesAgentChatResponse response = chatService.chatStream(request, (eventName, data) -> {
            events.add(eventName);
            if ("answer_delta".equals(eventName))
            {
                Map<?, ?> payload = (Map<?, ?>) data;
                answerDeltas.add(String.valueOf(payload.get("delta")));
            }
        });

        assertTrue(response.isSuccess());
        assertEquals("这是阻塞兜底回答", response.getAnswer());
        assertTrue(events.contains("stream_fallback"));
        assertTrue(String.join("", answerDeltas).contains("这是阻塞兜底回答"));
    }

    @Test
    public void chatStream_llmStreamAndBlockingFailureForIdentity_shouldStillEmitLocalFallbackAnswer()
    {
        SalesAgentChatRequest request = new SalesAgentChatRequest();
        request.setMessage("你是谁");
        when(agentLlmGateway.chatStream(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any()))
                .thenReturn(AgentLlmResponse.failure("SERVER_ERROR", "LLM流式接口返回HTTP 503", null, "stream-model", 10L, 0));
        when(agentLlmGateway.chat(org.mockito.ArgumentMatchers.any()))
                .thenReturn(AgentLlmResponse.failure("SERVER_ERROR", "LLM接口返回HTTP 503", null, "fallback-model", 20L, 0));

        List<String> answerDeltas = new ArrayList<>();
        SalesAgentChatResponse response = chatService.chatStream(request, (eventName, data) -> {
            if ("answer_delta".equals(eventName))
            {
                Map<?, ?> payload = (Map<?, ?>) data;
                answerDeltas.add(String.valueOf(payload.get("delta")));
            }
        });

        assertTrue(response.isSuccess());
        assertEquals("chat", response.getIntent());
        assertTrue(response.getAnswer().contains("销售跟进助手"));
        assertTrue(String.join("", answerDeltas).contains("销售跟进助手"));
    }

    @Test
    public void chatStream_followDraftIntent_shouldStreamVisibleDraftContent()
    {
        SalesAgentChatRequest request = new SalesAgentChatRequest();
        request.setMessage("帮我生成跟进草稿");
        request.setCustomerId(1L);
        SalesFollowDraftResponse draft = new SalesFollowDraftResponse();
        draft.setSuccess(true);
        draft.setConversationId(100L);
        draft.setDraftContent("建议今天电话复联，确认预算和入驻时间。");
        draft.setCustomerSituation("客户已表达初步兴趣。");
        draft.setNextPlan("今天完成电话沟通。");
        draft.setSuggestedScript("您好，我想和您确认一下入驻计划。");
        when(salesFollowDraftService.generateDraft(org.mockito.ArgumentMatchers.any())).thenReturn(draft);

        List<String> answerDeltas = new ArrayList<>();
        SalesAgentChatResponse response = chatService.chatStream(request, (eventName, data) -> {
            if ("answer_delta".equals(eventName))
            {
                Map<?, ?> payload = (Map<?, ?>) data;
                answerDeltas.add(String.valueOf(payload.get("delta")));
            }
        });

        assertTrue(response.isSuccess());
        assertEquals("follow_draft", response.getIntent());
        assertEquals("generateFollowDraft", response.getToolName());
        String streamedAnswer = String.join("", answerDeltas);
        assertTrue(streamedAnswer.contains("建议今天电话复联"));
        assertTrue(streamedAnswer.contains("建议话术"));
    }

    @Test
    public void chatStream_todayPriorityIntent_shouldUseDeterministicReadableAnswer()
    {
        SalesAgentChatRequest request = new SalesAgentChatRequest();
        request.setMessage("今天我应该优先跟进哪些客户？");
        SalesPriorityRecommendation item = new SalesPriorityRecommendation();
        item.setCustomerId(1L);
        item.setCustomerName("客户A");
        item.setPriorityLevel("high");
        item.setPriorityScore(88);
        item.setSilentDays(21L);
        item.setConclusion("今天优先电话推进");
        item.setActionType("电话推进");
        item.setActionDeadlineText("今天下班前");
        item.setSuggestedScript("您好，我想和您确认一下本周入驻安排。");
        item.setManualCheckItems(Collections.singletonList("确认客户归属"));
        when(salesAgentRecommendationService.recommendTodayPriority(10, false))
                .thenReturn(Collections.singletonList(item));

        List<String> answerDeltas = new ArrayList<>();
        List<String> events = new ArrayList<>();
        SalesAgentChatResponse response = chatService.chatStream(request, (eventName, data) -> {
            events.add(eventName);
            if ("answer_delta".equals(eventName))
            {
                Map<?, ?> payload = (Map<?, ?>) data;
                answerDeltas.add(String.valueOf(payload.get("delta")));
            }
        });

        assertTrue(response.isSuccess());
        assertEquals("today_priority", response.getIntent());
        assertEquals("recommendTodayPriority", response.getToolName());
        assertTrue(events.contains("tool_result"));
        String streamedAnswer = String.join("", answerDeltas);
        assertTrue(streamedAnswer.contains("结论"));
        assertTrue(streamedAnswer.contains("客户A"));
        assertTrue(streamedAnswer.contains("电话推进"));
        assertTrue(streamedAnswer.contains("需确认"));
        verify(agentLlmGateway, org.mockito.Mockito.never()).chatStream(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    private AgentLlmResponse customerContextEnhancementResponse(String keyJudgment, String todayAction,
            String suggestedScript, String manualCheckItem)
    {
        JSONObject json = new JSONObject();
        json.put("keyJudgment", keyJudgment);
        json.put("todayAction", todayAction);
        json.put("suggestedScript", suggestedScript);
        JSONArray manualCheckItems = new JSONArray();
        manualCheckItems.add(manualCheckItem);
        json.put("manualCheckItems", manualCheckItems);
        return AgentLlmResponse.success(json.toJSONString(), json.toJSONString(), json, "context-model", 18L, 0);
    }

    private AgentMessage assistantMessageWithCustomerRefs(JSONObject... refs)
    {
        JSONObject content = new JSONObject();
        JSONArray customerRefs = new JSONArray();
        for (int i = 0; i < refs.length; i++)
        {
            JSONObject ref = refs[i];
            ref.put("index", i + 1);
            customerRefs.add(ref);
        }
        content.put("intent", "today_priority");
        content.put("customerRefs", customerRefs);
        AgentMessage message = new AgentMessage();
        message.setRole("assistant");
        message.setContent("上一轮客户推荐");
        message.setContentJson(content.toJSONString());
        return message;
    }

    private JSONObject customerRef(Long customerId, String customerName)
    {
        JSONObject ref = new JSONObject();
        ref.put("customerId", customerId);
        ref.put("customerName", customerName);
        return ref;
    }
}
