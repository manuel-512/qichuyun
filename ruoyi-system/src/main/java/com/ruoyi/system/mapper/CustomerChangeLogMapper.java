package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.CustomerChangeLog;

/**
 * 客户字段变更审计Mapper接口
 */
public interface CustomerChangeLogMapper
{
    int insertCustomerChangeLog(CustomerChangeLog log);

    List<CustomerChangeLog> selectCustomerChangeLogList(CustomerChangeLog log);
}
