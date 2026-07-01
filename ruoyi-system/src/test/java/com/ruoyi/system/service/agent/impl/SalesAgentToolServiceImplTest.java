package com.ruoyi.system.service.agent.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.domain.AudioAnalysisRecord;
import com.ruoyi.system.domain.CustomerAiAnalysis;
import com.ruoyi.system.domain.CustomerFollowRecord;
import com.ruoyi.system.domain.CustomerInfo;
import com.ruoyi.system.domain.TodoTask;
import com.ruoyi.system.mapper.AudioAnalysisMapper;
import com.ruoyi.system.mapper.CustomerAiAnalysisMapper;
import com.ruoyi.system.mapper.CustomerFollowRecordMapper;
import com.ruoyi.system.mapper.CustomerInfoMapper;
import com.ruoyi.system.mapper.TodoTaskMapper;
import com.ruoyi.system.service.helper.CustomerVisibilityHelper;

/**
 * Sales Agent read-only tool tests.
 */
public class SalesAgentToolServiceImplTest
{
    @InjectMocks
    private SalesAgentToolServiceImpl toolService;

    @Mock
    private CustomerInfoMapper customerInfoMapper;

    @Mock
    private CustomerFollowRecordMapper followRecordMapper;

    @Mock
    private CustomerAiAnalysisMapper customerAiAnalysisMapper;

    @Mock
    private AudioAnalysisMapper audioAnalysisMapper;

    @Mock
    private TodoTaskMapper todoTaskMapper;

    @Mock
    private CustomerVisibilityHelper customerVisibilityHelper;

    @BeforeEach
    public void setUp()
    {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    public void queryCustomer_accessible_shouldReturnProfile()
    {
        CustomerInfo customer = customer(100L);
        customer.setCustomerName("\u5ba2\u6237A");
        customer.setOwnerName("\u5f20\u4e09");
        customer.setIntention("\u9ad8\u610f\u5411");
        when(customerInfoMapper.selectCustomerInfoById(100L)).thenReturn(customer);
        when(customerVisibilityHelper.canAccessCustomer(customer)).thenReturn(true);

        Map<String, Object> result = toolService.queryCustomer(100L);

        assertEquals(100L, result.get("id"));
        assertEquals("\u5ba2\u6237A", result.get("customerName"));
        assertEquals("\u5f20\u4e09", result.get("ownerName"));
        assertEquals("\u9ad8\u610f\u5411", result.get("intention"));
    }

    @Test
    public void queryCustomer_noPermission_shouldThrow()
    {
        CustomerInfo customer = customer(100L);
        when(customerInfoMapper.selectCustomerInfoById(100L)).thenReturn(customer);
        when(customerVisibilityHelper.canAccessCustomer(customer)).thenReturn(false);

        ServiceException ex = assertThrows(ServiceException.class, () -> toolService.queryCustomer(100L));

        assertEquals("\u65e0\u6743\u8bbf\u95ee\u8be5\u5ba2\u6237", ex.getMessage());
    }

    @Test
    public void searchCustomers_blankKeyword_shouldReturnAccessibleCustomerOverview()
    {
        CustomerInfo oldCustomer = customer(101L);
        oldCustomer.setCustomerName("\u5ba2\u6237A");
        oldCustomer.setLastFollowTime(new Date(1000L));
        CustomerInfo newCustomer = customer(102L);
        newCustomer.setCustomerName("\u5ba2\u6237B");
        newCustomer.setLastFollowTime(new Date(3000L));
        when(customerInfoMapper.selectCustomerInfoList(org.mockito.ArgumentMatchers.any(CustomerInfo.class)))
                .thenReturn(Arrays.asList(oldCustomer, newCustomer));

        List<Map<String, Object>> result = toolService.searchCustomers("", 10);

        assertEquals(2, result.size());
        assertEquals(102L, result.get(0).get("id"));
        assertEquals("\u5ba2\u6237B", result.get(0).get("customerName"));
        assertEquals(101L, result.get(1).get("id"));
    }

    @Test
    public void queryRecentFollows_shouldSortByFollowTimeAndLimit()
    {
        CustomerInfo customer = customer(100L);
        when(customerInfoMapper.selectCustomerInfoById(100L)).thenReturn(customer);
        when(customerVisibilityHelper.canAccessCustomer(customer)).thenReturn(true);

        CustomerFollowRecord oldRecord = follow(1L, 100L, new Date(1000L));
        oldRecord.setFollowContent("\u65e7\u8ddf\u8fdb");
        CustomerFollowRecord newRecord = follow(2L, 100L, new Date(3000L));
        newRecord.setFollowContent("\u65b0\u8ddf\u8fdb");
        CustomerFollowRecord middleRecord = follow(3L, 100L, new Date(2000L));
        middleRecord.setFollowContent("\u4e2d\u95f4\u8ddf\u8fdb");
        when(followRecordMapper.selectCustomerFollowRecordList(org.mockito.ArgumentMatchers.any(CustomerFollowRecord.class)))
                .thenReturn(Arrays.asList(oldRecord, newRecord, middleRecord));

        List<Map<String, Object>> result = toolService.queryRecentFollows(100L, 2);

        assertEquals(2, result.size());
        assertEquals(2L, result.get(0).get("id"));
        assertEquals("\u65b0\u8ddf\u8fdb", result.get(0).get("followContent"));
        assertEquals(3L, result.get(1).get("id"));
    }

    @Test
    public void queryCustomerAi_missingAnalysis_shouldReturnExistsFalse()
    {
        CustomerInfo customer = customer(100L);
        when(customerInfoMapper.selectCustomerInfoById(100L)).thenReturn(customer);
        when(customerVisibilityHelper.canAccessCustomer(customer)).thenReturn(true);
        when(customerAiAnalysisMapper.selectByCustomerId(100L)).thenReturn(null);

        Map<String, Object> result = toolService.queryCustomerAi(100L);

        assertEquals(false, result.get("exists"));
    }

    @Test
    public void queryCustomerAi_existingAnalysis_shouldReturnScoreAndRisk()
    {
        CustomerInfo customer = customer(100L);
        CustomerAiAnalysis analysis = new CustomerAiAnalysis();
        analysis.setCustomerId(100L);
        analysis.setAiScore(86);
        analysis.setAiLevel("A");
        analysis.setRiskLevel("low");
        when(customerInfoMapper.selectCustomerInfoById(100L)).thenReturn(customer);
        when(customerVisibilityHelper.canAccessCustomer(customer)).thenReturn(true);
        when(customerAiAnalysisMapper.selectByCustomerId(100L)).thenReturn(analysis);

        Map<String, Object> result = toolService.queryCustomerAi(100L);

        assertEquals(true, result.get("exists"));
        assertEquals(86, result.get("aiScore"));
        assertEquals("A", result.get("aiLevel"));
        assertEquals("low", result.get("riskLevel"));
    }

    @Test
    public void queryRecentAudioSummaries_shouldSortAndLimit()
    {
        CustomerInfo customer = customer(100L);
        when(customerInfoMapper.selectCustomerInfoById(100L)).thenReturn(customer);
        when(customerVisibilityHelper.canAccessCustomer(customer)).thenReturn(true);

        AudioAnalysisRecord first = audio(1L, 100L, new Date(1000L));
        first.setSummary("\u65e7\u5f55\u97f3\u6458\u8981");
        AudioAnalysisRecord second = audio(2L, 100L, new Date(3000L));
        second.setSummary("\u65b0\u5f55\u97f3\u6458\u8981");
        when(audioAnalysisMapper.selectAudioAnalysisRecordList(org.mockito.ArgumentMatchers.any(AudioAnalysisRecord.class)))
                .thenReturn(Arrays.asList(first, second));

        List<Map<String, Object>> result = toolService.queryRecentAudioSummaries(100L, 1);

        assertEquals(1, result.size());
        assertEquals(2L, result.get(0).get("id"));
        assertEquals("\u65b0\u5f55\u97f3\u6458\u8981", result.get(0).get("summary"));
    }

    @Test
    public void queryExistingTodo_shouldFilterByBusinessId()
    {
        TodoTask other = todo(1L, 7L, "customer", 100L);
        TodoTask matched = todo(2L, 7L, "customer", 200L);
        matched.setTitle("\u5ba2\u6237B");
        when(todoTaskMapper.selectTodoTaskList(org.mockito.ArgumentMatchers.any(TodoTask.class)))
                .thenReturn(Arrays.asList(other, matched));

        Map<String, Object> result = toolService.queryExistingTodo(7L, "customer", 200L);

        assertEquals(true, result.get("exists"));
        assertEquals(2L, result.get("id"));
        assertEquals("\u5ba2\u6237B", result.get("title"));
    }

    @Test
    public void queryExistingTodo_invalidInput_shouldReturnExistsFalse()
    {
        Map<String, Object> result = toolService.queryExistingTodo(null, "customer", 200L);

        assertEquals(false, result.get("exists"));
        assertTrue(result.size() == 1);
    }

    private CustomerInfo customer(Long id)
    {
        CustomerInfo customer = new CustomerInfo();
        customer.setId(id);
        customer.setCustomerStatus(1);
        customer.setOwnerId(7L);
        customer.setIsInPool(0);
        return customer;
    }

    private CustomerFollowRecord follow(Long id, Long customerId, Date followTime)
    {
        CustomerFollowRecord record = new CustomerFollowRecord();
        record.setId(id);
        record.setCustomerId(customerId);
        record.setFollowTime(followTime);
        record.setFollowType(1);
        return record;
    }

    private AudioAnalysisRecord audio(Long id, Long customerId, Date createTime)
    {
        AudioAnalysisRecord record = new AudioAnalysisRecord();
        record.setId(id);
        record.setCustomerId(customerId);
        record.setStatus("completed");
        record.setCreateTime(createTime);
        return record;
    }

    private TodoTask todo(Long id, Long userId, String businessType, Long businessId)
    {
        TodoTask task = new TodoTask();
        task.setId(id);
        task.setUserId(userId);
        task.setBusinessType(businessType);
        task.setBusinessId(businessId);
        task.setStatus(0);
        return task;
    }
}
