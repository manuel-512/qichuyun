package com.ruoyi.system.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import org.springframework.stereotype.Service;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.system.domain.OperationChannelRoiItem;
import com.ruoyi.system.domain.OperationChannelTrendItem;
import com.ruoyi.system.domain.OperationContentHotItem;
import com.ruoyi.system.domain.OperationDashboardOverview;
import com.ruoyi.system.domain.OperationFunnelItem;
import com.ruoyi.system.domain.OperationFunnelSummary;
import com.ruoyi.system.domain.OperationLeadAlertSummary;
import com.ruoyi.system.domain.OperationPeakHourItem;
import com.ruoyi.system.domain.OperationRealtimeLeadItem;
import com.ruoyi.system.domain.OperationStaffPerformanceItem;
import com.ruoyi.system.mapper.OperationDashboardMapper;
import com.ruoyi.system.service.IOperationDashboardService;

/**
 * 运营驾驶舱Service实现
 *
 * @author 阿然
 */
@Service
public class OperationDashboardServiceImpl implements IOperationDashboardService
{
    private final OperationDashboardMapper operationDashboardMapper;

    public OperationDashboardServiceImpl(OperationDashboardMapper operationDashboardMapper)
    {
        this.operationDashboardMapper = operationDashboardMapper;
    }

    @Override
    public OperationDashboardOverview getOverview()
    {
        Date now = DateUtils.getNowDate();
        Date todayStart = startOfDay(now);
        Date tomorrowStart = addDays(todayStart, 1);

        Date weekStart = startOfWeek(now);
        Date nextWeekStart = addDays(weekStart, 7);

        Date monthStart = startOfMonth(now);
        Date nextMonthStart = addMonths(monthStart, 1);
        Date lastMonthStart = addMonths(monthStart, -1);

        Long todayImpression = toLong(operationDashboardMapper.sumImpressionByRange(todayStart, tomorrowStart));
        Long weekImpression = toLong(operationDashboardMapper.sumImpressionByRange(weekStart, nextWeekStart));
        Long monthImpression = toLong(operationDashboardMapper.sumImpressionByRange(monthStart, nextMonthStart));

        Long interactionTotal = toLong(operationDashboardMapper.countInteractionsByRange(monthStart, nextMonthStart));
        Long leadTotal = toLong(operationDashboardMapper.countValidLeadsByRange(monthStart, nextMonthStart));
        Long highIntentLeadTotal = toLong(operationDashboardMapper.countHighIntentLeadsByRange(monthStart, nextMonthStart));
        Long lastMonthHighIntent = toLong(operationDashboardMapper.countHighIntentLeadsByRange(lastMonthStart, monthStart));

        OperationDashboardOverview overview = new OperationDashboardOverview();
        overview.setTodayImpression(todayImpression);
        overview.setWeekImpression(weekImpression);
        overview.setMonthImpression(monthImpression);
        overview.setInteractionTotal(interactionTotal);
        overview.setLeadTotal(leadTotal);
        overview.setHighIntentLeadTotal(highIntentLeadTotal);
        overview.setConversionRate(percent(highIntentLeadTotal, leadTotal));
        overview.setHighIntentMomRate(calculateMomRate(highIntentLeadTotal, lastMonthHighIntent));
        return overview;
    }

    @Override
    public List<OperationChannelTrendItem> getChannelTrend()
    {
        Date endTime = DateUtils.getNowDate();
        Date startTime = addDays(startOfDay(endTime), -6);
        return operationDashboardMapper.selectChannelTrend(startTime, endTime);
    }

    @Override
    public List<OperationContentHotItem> getHotContents(int limit)
    {
        int realLimit = limit <= 0 ? 10 : Math.min(limit, 20);
        Date endTime = DateUtils.getNowDate();
        Date startTime = addDays(startOfDay(endTime), -30);
        return operationDashboardMapper.selectHotContents(startTime, endTime, realLimit);
    }

    @Override
    public List<OperationPeakHourItem> getPeakHourStats()
    {
        Date endTime = DateUtils.getNowDate();
        Date startTime = addDays(startOfDay(endTime), -7);
        return operationDashboardMapper.selectPeakHourStats(startTime, endTime);
    }

    @Override
    public List<OperationFunnelItem> getFunnelData()
    {
        Date endTime = DateUtils.getNowDate();
        Date startTime = addDays(startOfDay(endTime), -30);
        OperationFunnelSummary summary = operationDashboardMapper.selectFunnelSummary(startTime, endTime);
        if (summary == null)
        {
            summary = new OperationFunnelSummary();
        }

        List<OperationFunnelItem> list = new ArrayList<>();
        list.add(buildFunnelItem("touch", "渠道触达", toLong(summary.getTouchCount())));
        list.add(buildFunnelItem("interaction", "互动", toLong(summary.getInteractionCount())));
        list.add(buildFunnelItem("lead", "线索", toLong(summary.getLeadCount())));
        list.add(buildFunnelItem("convert", "转化", toLong(summary.getConvertCount())));
        return list;
    }

    @Override
    public List<OperationChannelRoiItem> getChannelRoiData()
    {
        Date endTime = DateUtils.getNowDate();
        Date startTime = addDays(startOfDay(endTime), -30);
        List<OperationChannelRoiItem> list = operationDashboardMapper.selectChannelRoiItems(startTime, endTime);
        if (list == null)
        {
            return new ArrayList<>();
        }
        if (list.isEmpty())
        {
            return list;
        }

        // 过滤 MyBatis 返回的 null 元素
        list.removeIf(item -> item == null);
        if (list.isEmpty())
        {
            return list;
        }

        long totalConvert = 0L;
        for (OperationChannelRoiItem item : list)
        {
            item.setTouchCount(toLong(item.getTouchCount()));
            item.setInteractionCount(toLong(item.getInteractionCount()));
            item.setLeadCount(toLong(item.getLeadCount()));
            item.setConvertCount(toLong(item.getConvertCount()));
            if (item.getCostIndex() == null)
            {
                item.setCostIndex(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
            }
            if (item.getRoiValue() == null)
            {
                item.setRoiValue(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
            }
            totalConvert += item.getConvertCount();
        }

        for (OperationChannelRoiItem item : list)
        {
            item.setContributionRate(percent(item.getConvertCount(), totalConvert));
        }
        return list;
    }

    @Override
    public List<OperationRealtimeLeadItem> getRealtimeLeads(int limit)
    {
        int realLimit = limit <= 0 ? 20 : Math.min(limit, 100);
        Date endTime = DateUtils.getNowDate();
        Date startTime = addDays(startOfDay(endTime), -1);
        List<OperationRealtimeLeadItem> list = operationDashboardMapper.selectRealtimeLeads(startTime, endTime, realLimit);
        return list == null ? new ArrayList<>() : list;
    }

    @Override
    public OperationLeadAlertSummary getLeadAlertSummary()
    {
        Date now = DateUtils.getNowDate();
        Date dayStart = addDays(startOfDay(now), -1);
        Date deadline = addHours(now, -24);

        OperationLeadAlertSummary summary = new OperationLeadAlertSummary();
        summary.setHighIntentPendingCount(toLong(operationDashboardMapper.countHighIntentPending(dayStart, now)));
        summary.setTimeoutPendingCount(toLong(operationDashboardMapper.countTimeoutPending(deadline)));
        return summary;
    }

    @Override
    public List<OperationStaffPerformanceItem> getStaffTimelinessRanking(int limit)
    {
        int realLimit = limit <= 0 ? 10 : Math.min(limit, 30);
        Date endTime = DateUtils.getNowDate();
        Date startTime = addDays(startOfDay(endTime), -30);
        List<OperationStaffPerformanceItem> list = operationDashboardMapper
            .selectStaffTimelinessRanking(startTime, endTime, realLimit);
        return list == null ? new ArrayList<>() : list;
    }

    @Override
    public List<OperationStaffPerformanceItem> getStaffFollowupConversionRanking(int limit)
    {
        int realLimit = limit <= 0 ? 10 : Math.min(limit, 30);
        Date endTime = DateUtils.getNowDate();
        Date startTime = addDays(startOfDay(endTime), -30);
        List<OperationStaffPerformanceItem> list = operationDashboardMapper
            .selectStaffFollowupConversionRanking(startTime, endTime, realLimit);
        return list == null ? new ArrayList<>() : list;
    }

    @Override
    public List<OperationStaffPerformanceItem> getStaffLeadContributionRanking(int limit)
    {
        int realLimit = limit <= 0 ? 10 : Math.min(limit, 30);
        Date endTime = DateUtils.getNowDate();
        Date startTime = addDays(startOfDay(endTime), -30);
        List<OperationStaffPerformanceItem> list = operationDashboardMapper
            .selectStaffLeadContributionRanking(startTime, endTime, realLimit);
        return list == null ? new ArrayList<>() : list;
    }

    private OperationFunnelItem buildFunnelItem(String stageCode, String stageName, Long stageValue)
    {
        OperationFunnelItem item = new OperationFunnelItem();
        item.setStageCode(stageCode);
        item.setStageName(stageName);
        item.setStageValue(stageValue);
        return item;
    }

    private Date startOfDay(Date date)
    {
        Calendar cal = Calendar.getInstance();
        cal.setTime(date);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTime();
    }

    private Date startOfWeek(Date date)
    {
        Calendar cal = Calendar.getInstance();
        cal.setFirstDayOfWeek(Calendar.MONDAY);
        cal.setTime(date);
        cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTime();
    }

    private Date startOfMonth(Date date)
    {
        Calendar cal = Calendar.getInstance();
        cal.setTime(date);
        cal.set(Calendar.DAY_OF_MONTH, 1);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTime();
    }

    private Date addDays(Date date, int days)
    {
        Calendar cal = Calendar.getInstance();
        cal.setTime(date);
        cal.add(Calendar.DAY_OF_MONTH, days);
        return cal.getTime();
    }

    private Date addMonths(Date date, int months)
    {
        Calendar cal = Calendar.getInstance();
        cal.setTime(date);
        cal.add(Calendar.MONTH, months);
        return cal.getTime();
    }

    private Date addHours(Date date, int hours)
    {
        Calendar cal = Calendar.getInstance();
        cal.setTime(date);
        cal.add(Calendar.HOUR_OF_DAY, hours);
        return cal.getTime();
    }

    private Long toLong(Long value)
    {
        return value == null ? 0L : value;
    }

    private BigDecimal percent(Long numerator, Long denominator)
    {
        if (denominator == null || denominator <= 0)
        {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return new BigDecimal(numerator)
                .multiply(new BigDecimal("100"))
                .divide(new BigDecimal(denominator), 2, RoundingMode.HALF_UP);
    }

    private BigDecimal calculateMomRate(Long current, Long previous)
    {
        if (previous == null || previous <= 0)
        {
            return current > 0 ? new BigDecimal("100.00") : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return new BigDecimal(current - previous)
                .multiply(new BigDecimal("100"))
                .divide(new BigDecimal(previous), 2, RoundingMode.HALF_UP);
    }
}
