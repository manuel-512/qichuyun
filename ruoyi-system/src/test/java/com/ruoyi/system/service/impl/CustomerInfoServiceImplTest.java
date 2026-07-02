package com.ruoyi.system.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.when;

import com.ruoyi.system.mapper.CustomerInfoMapper;
import com.ruoyi.system.service.helper.CustomerVisibilityHelper;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

/**
 * Customer info service tests.
 */
public class CustomerInfoServiceImplTest
{
    @InjectMocks
    private CustomerInfoServiceImpl service;

    @Mock
    private CustomerInfoMapper customerInfoMapper;

    @Mock
    private CustomerVisibilityHelper customerVisibilityHelper;

    @BeforeEach
    public void setUp()
    {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    public void deleteCustomerInfoByIds_shouldCascadeRelatedRowsBeforeCustomerRows()
    {
        Long[] ids = new Long[] {1L, 2L};
        List<String> customerNames = Arrays.asList("Acme", "Beta");

        when(customerVisibilityHelper.canAccessCustomerId(1L)).thenReturn(true);
        when(customerVisibilityHelper.canAccessCustomerId(2L)).thenReturn(true);
        when(customerInfoMapper.selectCustomerNamesByIds(ids)).thenReturn(customerNames);
        when(customerInfoMapper.deleteCustomerInfoByIds(ids)).thenReturn(2);

        int result = service.deleteCustomerInfoByIds(ids);

        assertEquals(2, result);
        InOrder inOrder = inOrder(customerInfoMapper);
        inOrder.verify(customerInfoMapper).selectCustomerNamesByIds(ids);
        inOrder.verify(customerInfoMapper).deleteCustomerFollowAiAnalysisByCustomerIds(ids);
        inOrder.verify(customerInfoMapper).deleteAudioAnalysisByCustomerIds(ids);
        inOrder.verify(customerInfoMapper).deleteCustomerCallRecordsByCustomerIds(ids);
        inOrder.verify(customerInfoMapper).deleteCallRecordsByCustomerIds(ids);
        inOrder.verify(customerInfoMapper).deleteCustomerFollowRecordsByCustomerIds(ids);
        inOrder.verify(customerInfoMapper).deleteCustomerAiLevelHistoryByCustomerIds(ids);
        inOrder.verify(customerInfoMapper).deleteCustomerAiAnalysisByCustomerIds(ids);
        inOrder.verify(customerInfoMapper).deleteCustomerArchivesByCustomerIds(ids);
        inOrder.verify(customerInfoMapper).deleteCustomerIndustryChainsByCustomerIds(ids);
        inOrder.verify(customerInfoMapper).deleteAgentMessagesByCustomerIds(ids);
        inOrder.verify(customerInfoMapper).deleteAgentConversationsByCustomerIds(ids);
        inOrder.verify(customerInfoMapper).deleteAgentActionLogsByCustomerIds(ids);
        inOrder.verify(customerInfoMapper).deleteAgentApprovalsByCustomerIds(ids);
        inOrder.verify(customerInfoMapper).deleteTodoTasksByCustomerIds(ids);
        inOrder.verify(customerInfoMapper).deleteSysNoticesByCustomerIds(ids);
        inOrder.verify(customerInfoMapper).deleteParkEntryRemindsByCustomerIds(ids);
        inOrder.verify(customerInfoMapper).deleteParkEntryLogsByCustomerIds(ids);
        inOrder.verify(customerInfoMapper).deleteParkEntryMaterialsByCustomerIds(ids);
        inOrder.verify(customerInfoMapper).deleteParkEntryStepsByCustomerIds(ids);
        inOrder.verify(customerInfoMapper).deleteParkEntryOrdersByCustomerIds(ids);
        inOrder.verify(customerInfoMapper).deleteCustomerFilesByCustomerNames(customerNames, ids);
        inOrder.verify(customerInfoMapper).deleteCustomerFoldersByCustomerNames(customerNames, ids);
        inOrder.verify(customerInfoMapper).deleteCustomerInfoByIds(ids);
    }
}
