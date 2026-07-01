package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.system.domain.CustomerChangeLog;
import com.ruoyi.system.domain.CustomerInfo;

public interface ICustomerChangeLogService
{
    List<CustomerChangeLog> selectCustomerChangeLogList(CustomerChangeLog log);

    void recordCreate(CustomerInfo after, String source, Long operatorId, String operatorName);

    void recordCreate(CustomerInfo after, String source, Long operatorId, String operatorName,
                      Long batchId, String sourceFileName, String sourceSheet, Integer sourceRow);

    void recordUpdate(CustomerInfo before, CustomerInfo after, String source, Long operatorId, String operatorName);

    void recordUpdate(CustomerInfo before, CustomerInfo after, String source, Long operatorId, String operatorName,
                      Long batchId, String sourceFileName, String sourceSheet, Integer sourceRow);

    void recordDelete(CustomerInfo before, String source, Long operatorId, String operatorName);

    void recordDelete(CustomerInfo before, String source, Long operatorId, String operatorName,
                      Long batchId, String sourceFileName, String sourceSheet, Integer sourceRow);
}
