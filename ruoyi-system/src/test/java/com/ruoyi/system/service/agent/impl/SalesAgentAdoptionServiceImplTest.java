package com.ruoyi.system.service.agent.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.HashMap;
import java.util.Map;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import com.ruoyi.system.domain.TodoTask;
import com.ruoyi.system.domain.agent.AgentActionLog;
import com.ruoyi.system.domain.agent.SalesAgentAdoptRequest;
import com.ruoyi.system.domain.agent.SalesAgentAdoptResponse;
import com.ruoyi.system.domain.agent.SalesAgentClosureMetricsResponse;
import com.ruoyi.system.domain.agent.SalesAgentFollowPrefillResponse;
import com.ruoyi.system.mapper.AgentActionLogMapper;
import com.ruoyi.system.mapper.AgentRunMapper;
import com.ruoyi.system.mapper.TodoTaskMapper;
import com.ruoyi.system.service.agent.ISalesAgentToolService;

/**
 * Sales Agent adoption service tests.
 */
public class SalesAgentAdoptionServiceImplTest
{
    @InjectMocks
    private SalesAgentAdoptionServiceImpl adoptionService;

    @Mock
    private AgentActionLogMapper agentActionLogMapper;

    @Mock
    private AgentRunMapper agentRunMapper;

    @Mock
    private TodoTaskMapper todoTaskMapper;

    @Mock
    private ISalesAgentToolService salesAgentToolService;

    @BeforeEach
    public void setUp()
    {
        MockitoAnnotations.openMocks(this);
        Map<String, Object> customer = new HashMap<>();
        customer.put("id", 1L);
        customer.put("customerName", "客户A");
        when(salesAgentToolService.queryCustomer(1L)).thenReturn(customer);
        when(agentActionLogMapper.insertAgentActionLog(any(AgentActionLog.class))).thenAnswer(invocation -> {
            AgentActionLog log = invocation.getArgument(0);
            log.setId(10L);
            return 1;
        });
        when(todoTaskMapper.insertTodoTask(any(TodoTask.class))).thenAnswer(invocation -> {
            TodoTask todo = invocation.getArgument(0);
            todo.setId(20L);
            return 1;
        });
    }

    @Test
    public void adopt_missingCustomer_shouldReturnValidationError()
    {
        SalesAgentAdoptRequest request = new SalesAgentAdoptRequest();
        request.setContent("draft");

        SalesAgentAdoptResponse response = adoptionService.adopt(request);

        assertFalse(response.isSuccess());
        assertEquals("CUSTOMER_REQUIRED", response.getErrorCode());
    }

    @Test
    public void adopt_withoutTodo_shouldOnlyInsertActionLog()
    {
        SalesAgentAdoptRequest request = request(false);

        SalesAgentAdoptResponse response = adoptionService.adopt(request);

        assertTrue(response.isSuccess());
        assertEquals(10L, response.getActionLogId());
        assertEquals(null, response.getTodoId());
        verify(agentActionLogMapper).insertAgentActionLog(any(AgentActionLog.class));
    }

    @Test
    public void adopt_withTodo_shouldInsertTodoWhenNotExists()
    {
        SalesAgentAdoptRequest request = request(true);
        when(todoTaskMapper.selectByUserIdAndBusiness(0L, "agent_follow_todo", 1L)).thenReturn(null);

        SalesAgentAdoptResponse response = adoptionService.adopt(request);

        assertTrue(response.isSuccess());
        assertEquals(20L, response.getTodoId());
        assertTrue(response.isTodoCreated());
        verify(todoTaskMapper).insertTodoTask(any(TodoTask.class));
    }

    @Test
    public void adopt_withTodo_shouldUpdateTodoWhenExists()
    {
        SalesAgentAdoptRequest request = request(true);
        TodoTask existing = new TodoTask();
        existing.setId(30L);
        existing.setCreateTime(new java.util.Date());
        when(todoTaskMapper.selectByUserIdAndBusiness(0L, "agent_follow_todo", 1L)).thenReturn(existing);

        SalesAgentAdoptResponse response = adoptionService.adopt(request);

        assertTrue(response.isSuccess());
        assertEquals(30L, response.getTodoId());
        assertTrue(response.isTodoUpdated());
        verify(todoTaskMapper).updateTodoTask(existing);
    }

    @Test
    public void adopt_todayPriorityTodo_shouldRecordSourcePayload()
    {
        SalesAgentAdoptRequest request = request(true);
        request.setActionType("today_priority_todo_created");
        request.setTitle("跟进客户：客户A");
        request.setSourceType("today_priority");
        request.setSourcePayload("{\"customerId\":1,\"priorityLevel\":\"high\"}");
        when(todoTaskMapper.selectByUserIdAndBusiness(0L, "agent_follow_todo", 1L)).thenReturn(null);

        SalesAgentAdoptResponse response = adoptionService.adopt(request);

        assertTrue(response.isSuccess());
        ArgumentCaptor<AgentActionLog> captor = ArgumentCaptor.forClass(AgentActionLog.class);
        verify(agentActionLogMapper).insertAgentActionLog(captor.capture());
        AgentActionLog log = captor.getValue();
        assertEquals("today_priority_todo_created", log.getActionType());
        assertEquals("跟进客户：客户A", log.getActionTitle());
        JSONObject content = JSONObject.parseObject(log.getActionContent());
        assertEquals("today_priority", content.getString("sourceType"));
        assertTrue(content.getString("sourcePayload").contains("priorityLevel"));
    }

    @Test
    public void recordFeedback_shouldStoreReasonMetadata()
    {
        SalesAgentAdoptRequest request = request(false);
        request.setActionType("today_priority_ignored");
        request.setFeedbackReason("duplicate_recommendation");
        request.setFeedbackReasonText("重复推荐");

        SalesAgentAdoptResponse response = adoptionService.recordFeedback(request);

        assertTrue(response.isSuccess());
        assertEquals("duplicate_recommendation", response.getFeedbackReason());
        assertEquals("重复推荐", response.getFeedbackReasonText());
        ArgumentCaptor<AgentActionLog> captor = ArgumentCaptor.forClass(AgentActionLog.class);
        verify(agentActionLogMapper).insertAgentActionLog(captor.capture());
        AgentActionLog log = captor.getValue();
        JSONObject content = JSONObject.parseObject(log.getActionContent());
        assertEquals("duplicate_recommendation", content.getString("feedbackReason"));
        assertEquals("重复推荐", content.getString("feedbackReasonText"));
    }

    @Test
    public void restoreFeedback_shouldInsertRestoreAction()
    {
        SalesAgentAdoptRequest request = request(false);
        request.setActionType("today_priority_restored");
        request.setTitle("恢复推荐客户：客户A");

        SalesAgentAdoptResponse response = adoptionService.restoreFeedback(request);

        assertTrue(response.isSuccess());
        ArgumentCaptor<AgentActionLog> captor = ArgumentCaptor.forClass(AgentActionLog.class);
        verify(agentActionLogMapper).insertAgentActionLog(captor.capture());
        AgentActionLog log = captor.getValue();
        assertEquals("today_priority_restored", log.getActionType());
        assertEquals("恢复推荐客户：客户A", log.getActionTitle());
        assertEquals(0, log.getAdopted());
    }

    @Test
    public void adopt_contextPlanTodo_shouldBuildActionableTodoContent()
    {
        SalesAgentAdoptRequest request = request(true);
        request.setActionType("customer_context_todo_created");
        request.setTitle("跟进客户：客户A");
        request.setSourceType("customer_context_plan");
        request.setContent("今天动作：先确认公海认领权限，再安排电话复联。\n跟进风险：客户在公海池。\n建议话术：先做内部确认。");
        JSONObject sourcePayload = new JSONObject();
        sourcePayload.put("customerId", 1L);
        sourcePayload.put("customerName", "客户A");
        sourcePayload.put("todayAction", "先确认公海认领权限，再安排电话复联");
        JSONArray risks = new JSONArray();
        risks.add("公海客户触达前需确认权限");
        sourcePayload.put("risks", risks);
        JSONArray manualCheckItems = new JSONArray();
        manualCheckItems.add("确认是否可认领或已分配");
        sourcePayload.put("manualCheckItems", manualCheckItems);
        sourcePayload.put("suggestedScript", "内部确认权限后，再使用对客联系话术。");
        request.setSourcePayload(sourcePayload.toJSONString());
        when(todoTaskMapper.selectByUserIdAndBusiness(0L, "agent_follow_todo", 1L)).thenReturn(null);

        SalesAgentAdoptResponse response = adoptionService.adopt(request);

        assertTrue(response.isSuccess());
        ArgumentCaptor<TodoTask> todoCaptor = ArgumentCaptor.forClass(TodoTask.class);
        verify(todoTaskMapper).insertTodoTask(todoCaptor.capture());
        String todoContent = todoCaptor.getValue().getContent();
        assertTrue(todoContent.contains("单客户跟进方案"));
        assertTrue(todoContent.contains("客户：客户A"));
        assertTrue(todoContent.contains("今日动作：先确认公海认领权限"));
        assertTrue(todoContent.contains("风险提示：公海客户触达前需确认权限"));
        assertTrue(todoContent.contains("人工确认：确认是否可认领或已分配"));
        assertTrue(todoContent.contains("建议话术：内部确认权限后"));
    }

    @Test
    public void adopt_longDraftTodo_shouldStoreShortTodoContentAndKeepFullActionLog()
    {
        String longScript = "客户担心成本和品质，需要继续解释方案价值。".repeat(40);
        SalesAgentAdoptRequest request = request(true);
        request.setContent("客户情况：" + longScript + "\n下一步计划：" + longScript + "\n下次跟进：" + longScript + "\n建议话术：" + longScript);
        when(todoTaskMapper.selectByUserIdAndBusiness(0L, "agent_follow_todo", 1L)).thenReturn(null);

        SalesAgentAdoptResponse response = adoptionService.adopt(request);

        assertTrue(response.isSuccess());
        ArgumentCaptor<TodoTask> todoCaptor = ArgumentCaptor.forClass(TodoTask.class);
        verify(todoTaskMapper).insertTodoTask(todoCaptor.capture());
        TodoTask todo = todoCaptor.getValue();
        assertTrue(todo.getContent().length() <= 480);
        assertTrue(todo.getContent().contains("完整草稿已保存至Agent采纳记录"));

        ArgumentCaptor<AgentActionLog> logCaptor = ArgumentCaptor.forClass(AgentActionLog.class);
        verify(agentActionLogMapper).insertAgentActionLog(logCaptor.capture());
        JSONObject actionContent = JSONObject.parseObject(logCaptor.getValue().getActionContent());
        assertTrue(actionContent.getString("content").contains(longScript));
    }

    @Test
    public void getFollowPrefill_shouldReturnOnlyFollowContentFromLatestAdoptedDraft()
    {
        String draft = "跟进内容：已电话沟通客户，确认其仍关注成本和交付周期。\n下一步计划：安排本周内上门拜访。\n建议话术：先确认客户近期选址计划，再推进预约拜访。";
        JSONObject actionContent = new JSONObject();
        actionContent.put("content", draft);

        AgentActionLog log = new AgentActionLog();
        log.setId(99L);
        log.setActionContent(actionContent.toJSONString());
        when(agentActionLogMapper.selectLatestAdoptedActionByUserAndCustomer(0L, 1L)).thenReturn(log);

        TodoTask todo = new TodoTask();
        todo.setId(20L);
        todo.setUserId(0L);
        todo.setBusinessType("agent_follow_todo");
        todo.setBusinessId(1L);
        todo.setContent("待办摘要");
        when(todoTaskMapper.selectByUserIdAndBusiness(0L, "agent_follow_todo", 1L)).thenReturn(todo);

        SalesAgentFollowPrefillResponse response = adoptionService.getFollowPrefill(1L, null);

        assertTrue(response.isSuccess());
        assertEquals("客户A", response.getCustomerName());
        assertEquals(20L, response.getTodoId());
        assertEquals(99L, response.getActionLogId());
        assertEquals("已电话沟通客户，确认其仍关注成本和交付周期。", response.getFollowContent());
        assertFalse(response.getFollowContent().contains("下一步计划"));
        assertFalse(response.getFollowContent().contains("建议话术"));
    }

    @Test
    public void getFollowPrefill_shouldUseLeadingDraftContentWhenDraftHasNoFollowContentLabel()
    {
        String draft = "已微信联系客户，客户希望本周五再确认面积需求。\n客户情况：客户仍在比较园区位置和租金。\n跟进方式：微信\n下一步计划：周五上午发送户型资料。\n建议话术：强调交付周期和成本优势。";
        JSONObject actionContent = new JSONObject();
        actionContent.put("content", draft);

        AgentActionLog log = new AgentActionLog();
        log.setId(100L);
        log.setActionContent(actionContent.toJSONString());
        when(agentActionLogMapper.selectLatestAdoptedActionByUserAndCustomer(0L, 1L)).thenReturn(log);

        SalesAgentFollowPrefillResponse response = adoptionService.getFollowPrefill(1L, null);

        assertTrue(response.isSuccess());
        assertEquals("已微信联系客户，客户希望本周五再确认面积需求。", response.getFollowContent());
        assertFalse(response.getFollowContent().contains("客户情况"));
        assertFalse(response.getFollowContent().contains("建议话术"));
    }

    @Test
    public void getClosureMetrics_shouldAggregateAdoptionAndTodoStats()
    {
        Map<String, Object> adoptedMetrics = new HashMap<>();
        adoptedMetrics.put("adoptedCount", 5L);
        adoptedMetrics.put("adoptedCustomerCount", 3L);
        Map<String, Object> todoMetrics = new HashMap<>();
        todoMetrics.put("todoCreatedCount", 4L);
        todoMetrics.put("todoCompletedCount", 3L);
        todoMetrics.put("openTodoCount", 1L);
        Map<String, Object> runMetrics = new HashMap<>();
        runMetrics.put("agentRunCount", 10L);
        runMetrics.put("agentRunSuccessCount", 8L);
        runMetrics.put("agentRunFailedCount", 1L);
        runMetrics.put("agentRunDisabledCount", 1L);
        runMetrics.put("averageLatencyMs", 320L);
        when(agentActionLogMapper.selectAdoptedClosureMetricsByUser(any(Long.class), any(java.util.Date.class))).thenReturn(adoptedMetrics);
        when(todoTaskMapper.selectClosureMetricsByUser(any(Long.class), any(String.class), any(java.util.Date.class))).thenReturn(todoMetrics);
        when(agentRunMapper.selectClosureMetricsByUser(any(Long.class), any(java.util.Date.class))).thenReturn(runMetrics);

        SalesAgentClosureMetricsResponse response = adoptionService.getClosureMetrics(30);

        assertTrue(response.isSuccess());
        assertEquals(30, response.getDays());
        assertEquals(5, response.getAdoptedCount());
        assertEquals(3, response.getAdoptedCustomerCount());
        assertEquals(4, response.getTodoCreatedCount());
        assertEquals(3, response.getTodoCompletedCount());
        assertEquals(1, response.getOpenTodoCount());
        assertEquals(75, response.getTodoCompletionRate());
        assertEquals(10, response.getAgentRunCount());
        assertEquals(8, response.getAgentRunSuccessCount());
        assertEquals(1, response.getAgentRunFailedCount());
        assertEquals(1, response.getAgentRunDisabledCount());
        assertEquals(89, response.getAgentRunSuccessRate());
        assertEquals(11, response.getAgentRunFailureRate());
        assertEquals(320L, response.getAverageLatencyMs());
    }

    private SalesAgentAdoptRequest request(boolean createTodo)
    {
        SalesAgentAdoptRequest request = new SalesAgentAdoptRequest();
        request.setCustomerId(1L);
        request.setContent("\u8ddf\u8fdb\u8349\u7a3f");
        request.setCreateTodo(createTodo);
        return request;
    }
}
