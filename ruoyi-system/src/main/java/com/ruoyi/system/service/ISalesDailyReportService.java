package com.ruoyi.system.service;

import java.util.Date;
import java.util.Map;
import com.ruoyi.system.domain.SalesDailyReport;

/**
 * 招商日报 Service
 */
public interface ISalesDailyReportService
{
    SalesDailyReport getTodayReport(Date reportDate);

    SalesDailyReport saveReport(SalesDailyReport report);

    SalesDailyReport submitReport(SalesDailyReport report);

    SalesDailyReport selectReportById(Long id);

    Map<String, Object> getDashboard(Date reportDate);

    String getWechatText(Long reportId, Date reportDate);
}
