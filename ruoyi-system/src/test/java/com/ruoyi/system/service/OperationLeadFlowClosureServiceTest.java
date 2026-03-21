package com.ruoyi.system.service;

import java.math.BigDecimal;
import java.util.Date;
import com.ruoyi.system.domain.CustomerInfo;
import com.ruoyi.system.domain.OperationInteractionRaw;
import com.ruoyi.system.mapper.CustomerInfoMapper;
import com.ruoyi.system.mapper.OperationAiFeedbackSampleMapper;
import com.ruoyi.system.mapper.OperationAiRuleWeightMapper;
import com.ruoyi.system.mapper.OperationInteractionRawMapper;
import com.ruoyi.system.mapper.SysUserMapper;
import com.ruoyi.system.service.impl.OperationLeadAiServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 闭环流程测试（8.1.3）
 */
@ExtendWith(MockitoExtension.class)
class OperationLeadFlowClosureServiceTest
{
    private static final Long LEAD_ID = 2001L;
    private static final Long CUSTOMER_ID = 3001L;
    private static final String OPERATOR = "tester";

    @Mock
    private OperationInteractionRawMapper operationInteractionRawMapper;

    @Mock
    private OperationAiRuleWeightMapper operationAiRuleWeightMapper;

    @Mock
    private OperationAiFeedbackSampleMapper operationAiFeedbackSampleMapper;

    @Mock
    private CustomerInfoMapper customerInfoMapper;

    @Mock
    private SysUserMapper sysUserMapper;

    @InjectMocks
    private OperationLeadAiServiceImpl operationLeadAiService;

    @Test
    void testLeadToCustomerFollowToDealFullClosureSuccess()
    {
        OperationInteractionRaw pendingLead = new OperationInteractionRaw();
        pendingLead.setId(LEAD_ID);
        pendingLead.setLeadState("pending");

        OperationInteractionRaw followingLead = new OperationInteractionRaw();
        followingLead.setId(LEAD_ID);
        followingLead.setLeadState("following");

        OperationInteractionRaw opportunityLead = new OperationInteractionRaw();
        opportunityLead.setId(LEAD_ID);
        opportunityLead.setLeadState("opportunity");

        when(operationInteractionRawMapper.selectOperationInteractionRawById(LEAD_ID))
            .thenReturn(pendingLead, followingLead, opportunityLead, opportunityLead);
        when(operationInteractionRawMapper.updateLeadState(any(OperationInteractionRaw.class))).thenReturn(1);
        when(operationInteractionRawMapper.updatePhoneFollowClosure(any(OperationInteractionRaw.class))).thenReturn(1);
        when(operationInteractionRawMapper.updateDealFeedback(any(OperationInteractionRaw.class))).thenReturn(1);

        CustomerInfo customer = new CustomerInfo();
        customer.setId(CUSTOMER_ID);
        customer.setCustomerName("测试客户A");
        when(customerInfoMapper.selectCustomerInfoById(CUSTOMER_ID)).thenReturn(customer);
        when(customerInfoMapper.updateCustomerInfo(any(CustomerInfo.class))).thenReturn(1);

        int toFollowing = operationLeadAiService.changeLeadState(
            LEAD_ID, "following", "首次联系", "沟通记录#1", OPERATOR);
        int toOpportunity = operationLeadAiService.changeLeadState(
            LEAD_ID, "opportunity", "预算明确", "沟通记录#2", OPERATOR);
        Date nextFollowTime = new Date(System.currentTimeMillis() + 24L * 3600L * 1000L);
        int phoneFollowRows = operationLeadAiService.submitPhoneFollow(
            LEAD_ID, "success", null, nextFollowTime, OPERATOR);
        int dealRows = operationLeadAiService.submitDealFeedback(
            LEAD_ID, CUSTOMER_ID, new Date(), new BigDecimal("128000.00"), "成交回流完成", OPERATOR);

        assertEquals(1, toFollowing);
        assertEquals(1, toOpportunity);
        assertEquals(1, phoneFollowRows);
        assertEquals(1, dealRows);

        verify(operationInteractionRawMapper, times(2)).updateLeadState(any(OperationInteractionRaw.class));
        verify(operationInteractionRawMapper, times(1)).updatePhoneFollowClosure(any(OperationInteractionRaw.class));

        ArgumentCaptor<OperationInteractionRaw> dealCaptor = ArgumentCaptor.forClass(OperationInteractionRaw.class);
        verify(operationInteractionRawMapper, times(1)).updateDealFeedback(dealCaptor.capture());
        OperationInteractionRaw dealUpdate = dealCaptor.getValue();
        assertEquals(LEAD_ID, dealUpdate.getId());
        assertEquals("deal", dealUpdate.getLeadState());
        assertEquals(CUSTOMER_ID, dealUpdate.getDealCustomerId());
        assertEquals("测试客户A", dealUpdate.getDealCustomerName());
        assertEquals(new BigDecimal("128000.00"), dealUpdate.getDealAmount());
        assertEquals(OPERATOR, dealUpdate.getDealFeedbackBy());
        assertNotNull(dealUpdate.getDealFeedbackTime());

        ArgumentCaptor<CustomerInfo> customerCaptor = ArgumentCaptor.forClass(CustomerInfo.class);
        verify(customerInfoMapper, times(1)).updateCustomerInfo(customerCaptor.capture());
        assertEquals(CUSTOMER_ID, customerCaptor.getValue().getId());
        assertEquals(2, customerCaptor.getValue().getCustomerStatus());
    }

    @Test
    void testLeadStateCannotSkipDirectlyToDeal()
    {
        OperationInteractionRaw pendingLead = new OperationInteractionRaw();
        pendingLead.setId(LEAD_ID);
        pendingLead.setLeadState("pending");

        when(operationInteractionRawMapper.selectOperationInteractionRawById(LEAD_ID)).thenReturn(pendingLead);

        int rows = operationLeadAiService.changeLeadState(
            LEAD_ID, "deal", "尝试跨级流转", "无", OPERATOR);

        assertEquals(0, rows);
        verify(operationInteractionRawMapper, times(0)).updateLeadState(any(OperationInteractionRaw.class));
    }
}
