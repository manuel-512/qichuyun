package com.ruoyi.system.service;

import java.util.List;
import java.util.Map;
import com.ruoyi.system.domain.OperationLeadTransferAuditLog;
import com.ruoyi.system.mapper.CustomerFollowRecordMapper;
import com.ruoyi.system.mapper.CustomerInfoMapper;
import com.ruoyi.system.mapper.OperationChannelAccountMapper;
import com.ruoyi.system.mapper.OperationCompanyProfileMapper;
import com.ruoyi.system.mapper.OperationInteractionRawMapper;
import com.ruoyi.system.mapper.OperationLeadTransferAuditLogMapper;
import com.ruoyi.system.service.impl.OperationLeadTransferServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

/**
 * 审计日志完整性测试（8.2.2）
 */
@ExtendWith(MockitoExtension.class)
class OperationTransferAuditIntegrityTest
{
    @Mock
    private OperationCompanyProfileMapper operationCompanyProfileMapper;

    @Mock
    private CustomerInfoMapper customerInfoMapper;

    @Mock
    private CustomerFollowRecordMapper customerFollowRecordMapper;

    @Mock
    private OperationInteractionRawMapper operationInteractionRawMapper;

    @Mock
    private OperationChannelAccountMapper operationChannelAccountMapper;

    @Mock
    private OperationLeadTransferAuditLogMapper operationLeadTransferAuditLogMapper;

    @InjectMocks
    private OperationLeadTransferServiceImpl operationLeadTransferService;

    @Test
    void testAuditLogContainsRequiredFields()
    {
        OperationLeadTransferAuditLog auditLog = new OperationLeadTransferAuditLog();
        auditLog.setId(1L);
        auditLog.setProfileId(11L);
        auditLog.setCustomerId(21L);
        auditLog.setActionType("merge");
        auditLog.setOperatorId(100L);
        auditLog.setOperatorName("tester");
        auditLog.setSourceChannel("wechat_mp");
        auditLog.setSourceRemark("from lead");
        auditLog.setBeforeData("{\"mobile\":\"138****5678\"}");
        auditLog.setAfterData("{\"mobile\":\"138****5678\"}");
        auditLog.setFieldChanges("{\"status\":\"new->active\"}");

        when(operationLeadTransferAuditLogMapper.selectRecentAuditList(100)).thenReturn(List.of(auditLog));

        List<Map<String, Object>> result = operationLeadTransferService.listRecentAuditLogs(100);

        assertEquals(1, result.size());
        Map<String, Object> row = result.get(0);
        assertEquals("merge", row.get("actionType"));
        assertEquals("tester", row.get("operatorName"));
        assertNotNull(row.get("beforeData"));
        assertNotNull(row.get("afterData"));
        assertNotNull(row.get("fieldChanges"));
        assertTrue(row.containsKey("sourceChannel"));
        assertTrue(row.containsKey("sourceRemark"));
    }

    @Test
    void testAuditLogQueryFallbackToEmptyList()
    {
        when(operationLeadTransferAuditLogMapper.selectRecentAuditList(100)).thenReturn(null);
        List<Map<String, Object>> result = operationLeadTransferService.listRecentAuditLogs(100);
        assertTrue(result.isEmpty());
    }
}
