package com.ruoyi.system.service;

import java.util.List;
import java.util.Map;
import com.ruoyi.system.domain.SalesTarget;

/**
 * 销售业绩Service接口
 */
public interface ISalesPerformanceService
{
    List<Map<String, Object>> getSalesPerformanceData(Integer year, String targetType);

    Map<String, Object> getMarketingOverview(Integer year);

    int saveSalesTarget(SalesTarget salesTarget);

    int deleteSalesTarget(Long targetId);

    void initSalesTargetsForDept(Integer year);

    List<Map<String, Object>> getMarketingDeptUsers();
}
