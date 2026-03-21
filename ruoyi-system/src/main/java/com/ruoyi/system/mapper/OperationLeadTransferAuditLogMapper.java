package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.OperationLeadTransferAuditLog;

/**
 * 线索转客户审计日志Mapper
 *
 * @author 阿然
 */
public interface OperationLeadTransferAuditLogMapper
{
    public int insertOperationLeadTransferAuditLog(OperationLeadTransferAuditLog auditLog);

    public List<OperationLeadTransferAuditLog> selectRecentAuditList(int limit);
}
