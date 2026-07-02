package com.ruoyi.system.service.agent.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.system.domain.agent.AgentApproval;
import com.ruoyi.system.domain.agent.SalesAgentAdoptRequest;
import com.ruoyi.system.domain.agent.SalesAgentAdoptResponse;
import com.ruoyi.system.mapper.AgentApprovalMapper;
import com.ruoyi.system.service.agent.ISalesAgentAdoptionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

/**
 * Agent approval service tests.
 */
public class AgentApprovalServiceImplTest
{
    @InjectMocks
    private AgentApprovalServiceImpl approvalService;

    @Mock
    private AgentApprovalMapper agentApprovalMapper;

    @Mock
    private ISalesAgentAdoptionService salesAgentAdoptionService;

    @BeforeEach
    public void setUp()
    {
        MockitoAnnotations.openMocks(this);
        when(agentApprovalMapper.insertAgentApproval(any(AgentApproval.class))).thenAnswer(invocation -> {
            AgentApproval approval = invocation.getArgument(0);
            approval.setId(100L);
            return 1;
        });
    }

    @Test
    public void createAdoptionApproval_shouldStoreRequestSnapshot()
    {
        SalesAgentAdoptRequest request = request();

        AgentApproval approval = approvalService.createAdoptionApproval(request, 9L);

        assertEquals(100L, approval.getId());
        assertEquals("agent_follow_todo", approval.getApprovalType());
        assertEquals("pending", approval.getApprovalStatus());
        assertEquals(1L, approval.getTargetId());
        JSONObject content = JSONObject.parseObject(approval.getRequestContent());
        assertEquals(9L, content.getLong("runId"));
        assertEquals("today_priority_todo_created", content.getString("actionType"));
        assertTrue(content.getBooleanValue("createTodo"));
    }

    @Test
    public void approve_shouldExecuteAdoptionAndMarkExecuted()
    {
        AgentApproval approval = approval();
        when(agentApprovalMapper.selectByIdForUpdate(100L)).thenReturn(approval);
        SalesAgentAdoptResponse adoptResponse = new SalesAgentAdoptResponse();
        adoptResponse.setSuccess(true);
        adoptResponse.setActionLogId(10L);
        adoptResponse.setTodoId(20L);
        when(salesAgentAdoptionService.adopt(any(SalesAgentAdoptRequest.class))).thenReturn(adoptResponse);

        SalesAgentAdoptResponse response = approvalService.approve(100L, 88L);

        assertTrue(response.isSuccess());
        assertEquals(100L, response.getApprovalId());
        assertEquals("executed", response.getApprovalStatus());
        ArgumentCaptor<SalesAgentAdoptRequest> requestCaptor = ArgumentCaptor.forClass(SalesAgentAdoptRequest.class);
        verify(salesAgentAdoptionService).adopt(requestCaptor.capture());
        assertEquals(88L, requestCaptor.getValue().getRunId());
        ArgumentCaptor<AgentApproval> updateCaptor = ArgumentCaptor.forClass(AgentApproval.class);
        verify(agentApprovalMapper).updateAgentApproval(updateCaptor.capture());
        assertEquals("executed", updateCaptor.getValue().getApprovalStatus());
        assertEquals(88L, updateCaptor.getValue().getRunId());
    }

    @Test
    public void approve_notPending_shouldReturnError()
    {
        AgentApproval approval = approval();
        approval.setApprovalStatus("executed");
        when(agentApprovalMapper.selectByIdForUpdate(100L)).thenReturn(approval);

        SalesAgentAdoptResponse response = approvalService.approve(100L, 88L);

        assertFalse(response.isSuccess());
        assertEquals("APPROVAL_NOT_PENDING", response.getErrorCode());
    }

    private AgentApproval approval()
    {
        AgentApproval approval = new AgentApproval();
        approval.setId(100L);
        approval.setRunId(9L);
        approval.setApprovalType("agent_follow_todo");
        approval.setTargetType("customer");
        approval.setTargetId(1L);
        approval.setApprovalStatus("pending");
        approval.setRequesterId(0L);
        approval.setRequesterName("agent");
        approval.setRequestContent(JSONObject.toJSONString(request()));
        return approval;
    }

    private SalesAgentAdoptRequest request()
    {
        SalesAgentAdoptRequest request = new SalesAgentAdoptRequest();
        request.setConversationId(2L);
        request.setCustomerId(1L);
        request.setActionType("today_priority_todo_created");
        request.setTitle("跟进客户：客户A");
        request.setContent("客户：客户A\n建议动作：今天电话跟进");
        request.setCreateTodo(true);
        request.setSourceType("today_priority");
        request.setSourcePayload("{\"customerId\":1,\"customerName\":\"客户A\"}");
        return request;
    }
}
