package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.system.domain.OperationChannelRoiItem;
import com.ruoyi.system.domain.OperationChannelTrendItem;
import com.ruoyi.system.domain.OperationContentHotItem;
import com.ruoyi.system.domain.OperationFunnelItem;
import com.ruoyi.system.domain.OperationLeadAlertSummary;
import com.ruoyi.system.domain.OperationDashboardOverview;
import com.ruoyi.system.domain.OperationPeakHourItem;
import com.ruoyi.system.domain.OperationRealtimeLeadItem;
import com.ruoyi.system.domain.OperationStaffPerformanceItem;

/**
 * 运营驾驶舱Service接口
 *
 * @author 阿然
 */
public interface IOperationDashboardService
{
    public OperationDashboardOverview getOverview();

    public List<OperationChannelTrendItem> getChannelTrend();

    public List<OperationContentHotItem> getHotContents(int limit);

    public List<OperationPeakHourItem> getPeakHourStats();

    public List<OperationFunnelItem> getFunnelData();

    public List<OperationChannelRoiItem> getChannelRoiData();

    public List<OperationRealtimeLeadItem> getRealtimeLeads(int limit);

    public OperationLeadAlertSummary getLeadAlertSummary();

    public List<OperationStaffPerformanceItem> getStaffTimelinessRanking(int limit);

    public List<OperationStaffPerformanceItem> getStaffFollowupConversionRanking(int limit);

    public List<OperationStaffPerformanceItem> getStaffLeadContributionRanking(int limit);
}
