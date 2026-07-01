package com.ruoyi.system.mapper;

import java.util.Date;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.SalesDailyMetric;
import com.ruoyi.system.domain.SalesDailyReport;

/**
 * 招商日报 Mapper
 */
public interface SalesDailyReportMapper
{
    SalesDailyReport selectReportById(Long id);

    SalesDailyReport selectReportByUserDate(@Param("userId") Long userId, @Param("reportDate") Date reportDate);

    List<SalesDailyReport> selectReportsByDate(@Param("reportDate") Date reportDate);

    int insertReport(SalesDailyReport report);

    int updateReport(SalesDailyReport report);

    int deleteMetricsByReportId(Long reportId);

    int insertMetric(SalesDailyMetric metric);

    List<SalesDailyMetric> selectMetricsByReportId(Long reportId);

    List<SalesDailyMetric> selectMetricsByReportIds(@Param("reportIds") List<Long> reportIds);

    List<Map<String, Object>> selectMarketingUsers();

    List<Map<String, Object>> selectApprovedLeavesByDate(@Param("reportDate") Date reportDate);

    List<Map<String, Object>> selectApprovedDayOffsByDate(@Param("reportDate") Date reportDate);
}
