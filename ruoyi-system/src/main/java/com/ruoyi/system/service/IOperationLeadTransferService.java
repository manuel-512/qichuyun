package com.ruoyi.system.service;

import java.util.List;
import java.util.Map;
import com.ruoyi.system.domain.OperationLeadTransferSummary;

/**
 * 线索转客户Service
 *
 * @author 阿然
 */
public interface IOperationLeadTransferService
{
    List<Map<String, Object>> previewLeadTransfer(int limit);

    OperationLeadTransferSummary runLeadTransfer(int limit, boolean appendFollow, String assignStrategy,
        Long operatorId, String operator);

    OperationLeadTransferSummary runLeadTransferQuick(Long profileId, Long operatorId, String operator);

    List<Map<String, Object>> listRecentAuditLogs(int limit);
}
