package com.ruoyi.system.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;
import com.ruoyi.common.core.redis.RedisCache;
import com.ruoyi.system.domain.CustomerFollowRecord;
import com.ruoyi.system.domain.CustomerInfo;
import com.ruoyi.system.mapper.CustomerFollowAiAnalysisMapper;
import com.ruoyi.system.mapper.CustomerFollowRecordMapper;
import com.ruoyi.system.mapper.CustomerInfoMapper;
import com.ruoyi.system.service.ICustomerReminderService;
import com.ruoyi.system.service.ISysUserService;
import com.ruoyi.system.service.ITodoTaskService;
import com.ruoyi.system.service.helper.CustomerVisibilityHelper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

/**
 * Customer follow record service tests.
 */
public class CustomerFollowRecordServiceImplTest
{
    @InjectMocks
    private CustomerFollowRecordServiceImpl service;

    @Mock
    private CustomerFollowRecordMapper customerFollowRecordMapper;

    @Mock
    private CustomerInfoMapper customerInfoMapper;

    @Mock
    private CustomerVisibilityHelper customerVisibilityHelper;

    @Mock
    private ISysUserService userService;

    @Mock
    private ICustomerReminderService customerReminderService;

    @Mock
    private ITodoTaskService todoTaskService;

    @Mock
    private RedisCache redisCache;

    @Mock
    private CustomerFollowAiAnalysisMapper followAiAnalysisMapper;

    @BeforeEach
    public void setUp()
    {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    public void insertCustomerFollowRecord_shouldCompleteCurrentUsersAgentTodo()
    {
        CustomerFollowRecord record = new CustomerFollowRecord();
        record.setCustomerId(1L);
        record.setFollowType(0);
        record.setFollowBy(7L);
        record.setFollowContent("已电话沟通客户，确认下周继续推进。");

        CustomerInfo customer = new CustomerInfo();
        customer.setId(1L);

        when(customerVisibilityHelper.canAccessCustomerId(1L)).thenReturn(true);
        when(customerInfoMapper.selectCustomerInfoById(1L)).thenReturn(customer);
        when(customerFollowRecordMapper.insertCustomerFollowRecord(any(CustomerFollowRecord.class))).thenReturn(1);
        when(todoTaskService.completeUserTodo(7L, ICustomerReminderService.TYPE_AGENT_FOLLOW_TODO, 1L)).thenReturn(1);
        when(redisCache.keys("sales_agent:today_priority:v4:7:*")).thenReturn(Collections.singleton("sales_agent:today_priority:v4:7:20260514:10"));

        int result = service.insertCustomerFollowRecord(record);

        assertEquals(1, result);
        assertNotNull(record.getFollowTime());
        verify(customerReminderService).clearActiveFollowReminders(1L);
        verify(todoTaskService).completeUserTodo(7L, ICustomerReminderService.TYPE_AGENT_FOLLOW_TODO, 1L);
        verify(redisCache).deleteObject(Collections.singleton("sales_agent:today_priority:v4:7:20260514:10"));
    }
}
