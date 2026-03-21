package com.ruoyi.system.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.system.mapper.OperationAttributionMapper;
import com.ruoyi.system.service.IOperationAttributionService;

/**
 * 转化归因Service实现
 *
 * @author 阿然
 */
@Service
public class OperationAttributionServiceImpl implements IOperationAttributionService
{
    private static final String CHANNEL_UNKNOWN = "unknown";
    private static final String CHANNEL_TYPE_KEY = "channelType";
    private static final String CUSTOMER_ID_KEY = "customerId";
    private static final String INTERACTION_ID_KEY = "interactionId";
    private static final String DEAL_COUNT_KEY = "dealCount";
    private static final String DEAL_AMOUNT_KEY = "dealAmount";
    private static final String TOTAL_DEAL_AMOUNT_KEY = "totalDealAmount";
    private static final String OPERATOR_NAME_KEY = "operatorName";
    private static final String MONTHS_KEY = "months";
    private static final String ITEMS_KEY = "items";
    private static final String WEEKLY_CODE = "weekly";
    private static final String MONTHLY_CODE = "monthly";

    private final OperationAttributionMapper operationAttributionMapper;

    public OperationAttributionServiceImpl(OperationAttributionMapper operationAttributionMapper)
    {
        this.operationAttributionMapper = operationAttributionMapper;
    }

    @Override
    public Map<String, Object> getFirstTouchAttribution(Integer months)
    {
        List<Map<String, Object>> events = loadEvents(months);
        Map<String, List<Map<String, Object>>> grouped = groupByCustomer(events);

        Map<String, BigDecimal> channelScores = new LinkedHashMap<>();
        long uniqueCustomerCount = 0L;
        long anonymousCount = 0L;

        for (Map.Entry<String, List<Map<String, Object>>> entry : grouped.entrySet())
        {
            String customerKey = entry.getKey();
            List<Map<String, Object>> customerEvents = entry.getValue();
            if (isAnonymousCustomer(customerKey))
            {
                for (Map<String, Object> event : customerEvents)
                {
                    addScore(channelScores, normalizeChannel(event.get(CHANNEL_TYPE_KEY)), BigDecimal.ONE);
                    anonymousCount++;
                }
                continue;
            }
            addScore(channelScores, normalizeChannel(customerEvents.get(0).get(CHANNEL_TYPE_KEY)), BigDecimal.ONE);
            uniqueCustomerCount++;
        }

        return buildResult("first_touch", channelScores, uniqueCustomerCount, anonymousCount, events.size());
    }

    @Override
    public Map<String, Object> getLastTouchAttribution(Integer months)
    {
        List<Map<String, Object>> events = loadEvents(months);
        Map<String, List<Map<String, Object>>> grouped = groupByCustomer(events);

        Map<String, BigDecimal> channelScores = new LinkedHashMap<>();
        long uniqueCustomerCount = 0L;
        long anonymousCount = 0L;

        for (Map.Entry<String, List<Map<String, Object>>> entry : grouped.entrySet())
        {
            String customerKey = entry.getKey();
            List<Map<String, Object>> customerEvents = entry.getValue();
            if (isAnonymousCustomer(customerKey))
            {
                for (Map<String, Object> event : customerEvents)
                {
                    addScore(channelScores, normalizeChannel(event.get(CHANNEL_TYPE_KEY)), BigDecimal.ONE);
                    anonymousCount++;
                }
                continue;
            }
            addScore(channelScores, normalizeChannel(customerEvents.get(customerEvents.size() - 1).get(CHANNEL_TYPE_KEY)),
                BigDecimal.ONE);
            uniqueCustomerCount++;
        }

        return buildResult("last_touch", channelScores, uniqueCustomerCount, anonymousCount, events.size());
    }

    @Override
    public Map<String, Object> getMultiTouchAttribution(Integer months)
    {
        List<Map<String, Object>> events = loadEvents(months);
        Map<String, List<Map<String, Object>>> grouped = groupByCustomer(events);

        Map<String, BigDecimal> channelScores = new LinkedHashMap<>();
        long uniqueCustomerCount = 0L;
        long anonymousCount = 0L;

        for (Map.Entry<String, List<Map<String, Object>>> entry : grouped.entrySet())
        {
            String customerKey = entry.getKey();
            List<Map<String, Object>> customerEvents = entry.getValue();
            if (isAnonymousCustomer(customerKey))
            {
                for (Map<String, Object> event : customerEvents)
                {
                    addScore(channelScores, normalizeChannel(event.get(CHANNEL_TYPE_KEY)), BigDecimal.ONE);
                    anonymousCount++;
                }
                continue;
            }

            Set<String> uniqueChannels = new LinkedHashSet<>();
            for (Map<String, Object> event : customerEvents)
            {
                uniqueChannels.add(normalizeChannel(event.get(CHANNEL_TYPE_KEY)));
            }

            BigDecimal each = BigDecimal.ONE.divide(new BigDecimal(uniqueChannels.size()), 6, RoundingMode.HALF_UP);
            for (String channel : uniqueChannels)
            {
                addScore(channelScores, channel, each);
            }
            uniqueCustomerCount++;
        }

        return buildResult("multi_touch_linear", channelScores, uniqueCustomerCount, anonymousCount, events.size());
    }

    @Override
    public Map<String, Object> getChannelConversionDuration(Integer months)
    {
        List<Map<String, Object>> rows = loadChannelConversionDuration(months);
        Map<String, Object> data = new HashMap<>();
        data.put(MONTHS_KEY, normalizeMonths(months));
        data.put("totalChannels", rows.size());
        data.put(ITEMS_KEY, rows);
        return data;
    }

    @Override
    public Map<String, Object> getChannelDealContribution(Integer months)
    {
        List<Map<String, Object>> rows = loadChannelDealContribution(months);

        long totalDealCount = 0L;
        BigDecimal totalDealAmount = BigDecimal.ZERO;
        for (Map<String, Object> row : rows)
        {
            long dealCount = toLong(row.get(DEAL_COUNT_KEY));
            BigDecimal dealAmount = toDecimal(row.get(DEAL_AMOUNT_KEY));
            totalDealCount += dealCount;
            totalDealAmount = totalDealAmount.add(dealAmount);
            row.put(DEAL_COUNT_KEY, dealCount);
            row.put(DEAL_AMOUNT_KEY, dealAmount.setScale(2, RoundingMode.HALF_UP));
        }

        for (Map<String, Object> row : rows)
        {
            row.put("dealCountContributionRate", percent(toLong(row.get(DEAL_COUNT_KEY)), totalDealCount));
            row.put("dealAmountContributionRate", percent(toDecimal(row.get(DEAL_AMOUNT_KEY)), totalDealAmount));
        }

        Map<String, Object> data = new HashMap<>();
        data.put(MONTHS_KEY, normalizeMonths(months));
        data.put("totalDealCount", totalDealCount);
        data.put(TOTAL_DEAL_AMOUNT_KEY, totalDealAmount.setScale(2, RoundingMode.HALF_UP));
        data.put(ITEMS_KEY, rows);
        return data;
    }

    @Override
    public Map<String, Object> getStaffConversionEfficiency(Integer months)
    {
        List<Map<String, Object>> rows = loadStaffConversionEfficiency(months);

        long totalDealCount = 0L;
        for (Map<String, Object> row : rows)
        {
            long dealCount = toLong(row.get(DEAL_COUNT_KEY));
            totalDealCount += dealCount;
            row.put(DEAL_COUNT_KEY, dealCount);
            row.put(TOTAL_DEAL_AMOUNT_KEY, toDecimal(row.get(TOTAL_DEAL_AMOUNT_KEY)).setScale(2, RoundingMode.HALF_UP));
            if (row.get(OPERATOR_NAME_KEY) == null || String.valueOf(row.get(OPERATOR_NAME_KEY)).trim().isEmpty())
            {
                row.put(OPERATOR_NAME_KEY, "系统");
            }
        }

        for (Map<String, Object> row : rows)
        {
            row.put("dealContributionRate", percent(toLong(row.get(DEAL_COUNT_KEY)), totalDealCount));
        }

        Map<String, Object> data = new HashMap<>();
        data.put(MONTHS_KEY, normalizeMonths(months));
        data.put("totalDealCount", totalDealCount);
        data.put(ITEMS_KEY, rows);
        return data;
    }

    @Override
    public Map<String, Object> getReviewTemplate()
    {
        Date now = DateUtils.getNowDate();
        Date todayStart = startOfDay(now);

        Map<String, Object> weekly = buildReviewSection(WEEKLY_CODE, addDays(todayStart, -7), now,
            addDays(todayStart, -14), addDays(todayStart, -7));
        Map<String, Object> monthly = buildReviewSection(MONTHLY_CODE, addDays(todayStart, -30), now,
            addDays(todayStart, -60), addDays(todayStart, -30));

        Map<String, Object> data = new HashMap<>();
        data.put(WEEKLY_CODE, weekly);
        data.put(MONTHLY_CODE, monthly);
        return data;
    }

    private List<Map<String, Object>> loadEvents(Integer months)
    {
        Date endTime = DateUtils.getNowDate();
        Date startTime = addMonths(startOfDay(endTime), -normalizeMonths(months));
        List<Map<String, Object>> list = operationAttributionMapper.selectDealTouchEvents(startTime, endTime);
        return list == null ? new ArrayList<>() : list;
    }

    private List<Map<String, Object>> loadChannelConversionDuration(Integer months)
    {
        Date endTime = DateUtils.getNowDate();
        Date startTime = addMonths(startOfDay(endTime), -normalizeMonths(months));
        List<Map<String, Object>> list = operationAttributionMapper.selectChannelConversionDuration(startTime, endTime);
        return list == null ? new ArrayList<>() : list;
    }

    private List<Map<String, Object>> loadChannelDealContribution(Integer months)
    {
        Date endTime = DateUtils.getNowDate();
        Date startTime = addMonths(startOfDay(endTime), -normalizeMonths(months));
        List<Map<String, Object>> list = operationAttributionMapper.selectChannelDealContribution(startTime, endTime);
        return list == null ? new ArrayList<>() : list;
    }

    private List<Map<String, Object>> loadStaffConversionEfficiency(Integer months)
    {
        Date endTime = DateUtils.getNowDate();
        Date startTime = addMonths(startOfDay(endTime), -normalizeMonths(months));
        List<Map<String, Object>> list = operationAttributionMapper.selectStaffConversionEfficiency(startTime, endTime);
        return list == null ? new ArrayList<>() : list;
    }

    private List<Map<String, Object>> loadDailyDealStats(Date startTime, Date endTime)
    {
        List<Map<String, Object>> list = operationAttributionMapper.selectDailyDealStats(startTime, endTime);
        return list == null ? new ArrayList<>() : list;
    }

    private Map<String, Object> buildReviewSection(String periodCode, Date currentStart, Date currentEnd,
        Date previousStart, Date previousEnd)
    {
        List<Map<String, Object>> current = loadDailyDealStats(currentStart, currentEnd);
        List<Map<String, Object>> previous = loadDailyDealStats(previousStart, previousEnd);

        long currentDealCount = sumDealCount(current);
        long previousDealCount = sumDealCount(previous);
        BigDecimal currentDealAmount = sumDealAmount(current);
        BigDecimal previousDealAmount = sumDealAmount(previous);
        BigDecimal currentAvgHours = avgConvertHours(current);
        BigDecimal previousAvgHours = avgConvertHours(previous);

        BigDecimal dealCountRate = percentDiff(currentDealCount, previousDealCount);
        BigDecimal dealAmountRate = percentDiff(currentDealAmount, previousDealAmount);
        BigDecimal avgHoursRate = percentDiff(currentAvgHours, previousAvgHours);

        List<String> anomalies = new ArrayList<>();
        if (dealCountRate.compareTo(new BigDecimal("-20")) < 0)
        {
            anomalies.add("成交数量较上一周期下滑超过20%，需关注线索推进质量");
        }
        if (dealAmountRate.compareTo(new BigDecimal("-20")) < 0)
        {
            anomalies.add("成交金额较上一周期下滑超过20%，需复盘高价值客户转化链路");
        }
        if (avgHoursRate.compareTo(new BigDecimal("20")) > 0)
        {
            anomalies.add("平均转化时长上升超过20%，存在跟进节奏变慢风险");
        }
        if (anomalies.isEmpty())
        {
            anomalies.add("暂无显著异常波动");
        }

        List<String> suggestions = new ArrayList<>();
        if (currentDealCount < previousDealCount)
        {
            suggestions.add("建议下周优先跟进近14天高意向未成交线索，提升成交数");
        }
        if (currentDealAmount.compareTo(previousDealAmount) < 0)
        {
            suggestions.add("建议针对高客单渠道制定专属促转动作，恢复金额贡献");
        }
        if (currentAvgHours.compareTo(previousAvgHours) > 0)
        {
            suggestions.add("建议建立48小时内首轮触达机制，缩短平均转化时长");
        }
        if (suggestions.isEmpty())
        {
            suggestions.add("建议保持现有投放与跟进策略，并持续观察高转化渠道");
        }

        Map<String, Object> section = new HashMap<>();
        section.put("periodCode", periodCode);
        section.put(DEAL_COUNT_KEY, currentDealCount);
        section.put(DEAL_AMOUNT_KEY, currentDealAmount.setScale(2, RoundingMode.HALF_UP));
        section.put("avgConvertHours", currentAvgHours.setScale(2, RoundingMode.HALF_UP));
        section.put("dealCountMomRate", dealCountRate);
        section.put("dealAmountMomRate", dealAmountRate);
        section.put("avgConvertHoursMomRate", avgHoursRate);
        section.put("summary", buildSummaryText(periodCode, currentDealCount, currentDealAmount, currentAvgHours,
            dealCountRate, dealAmountRate));
        section.put("anomalies", anomalies);
        section.put("suggestions", suggestions);
        return section;
    }

    private String buildSummaryText(String periodCode, long dealCount, BigDecimal dealAmount, BigDecimal avgHours,
        BigDecimal countRate, BigDecimal amountRate)
    {
        String periodName = WEEKLY_CODE.equals(periodCode) ? "周" : "月";
        return String.format("本%s成交%s单，成交金额%s，平均转化时长%s小时；成交数环比%s%%，成交金额环比%s%%。", periodName,
            dealCount,
            dealAmount.setScale(2, RoundingMode.HALF_UP).toPlainString(),
            avgHours.setScale(2, RoundingMode.HALF_UP).toPlainString(),
            countRate.setScale(2, RoundingMode.HALF_UP).toPlainString(),
            amountRate.setScale(2, RoundingMode.HALF_UP).toPlainString());
    }

    private long sumDealCount(List<Map<String, Object>> rows)
    {
        long total = 0L;
        for (Map<String, Object> row : rows)
        {
            total += toLong(row.get(DEAL_COUNT_KEY));
        }
        return total;
    }

    private BigDecimal sumDealAmount(List<Map<String, Object>> rows)
    {
        BigDecimal total = BigDecimal.ZERO;
        for (Map<String, Object> row : rows)
        {
            total = total.add(toDecimal(row.get(DEAL_AMOUNT_KEY)));
        }
        return total;
    }

    private BigDecimal avgConvertHours(List<Map<String, Object>> rows)
    {
        if (rows == null || rows.isEmpty())
        {
            return BigDecimal.ZERO;
        }
        BigDecimal total = BigDecimal.ZERO;
        for (Map<String, Object> row : rows)
        {
            total = total.add(toDecimal(row.get("avgConvertHours")));
        }
        return total.divide(new BigDecimal(rows.size()), 4, RoundingMode.HALF_UP);
    }

    private Map<String, List<Map<String, Object>>> groupByCustomer(List<Map<String, Object>> events)
    {
        Map<String, List<Map<String, Object>>> grouped = new LinkedHashMap<>();
        for (Map<String, Object> event : events)
        {
            Object customerId = event.get(CUSTOMER_ID_KEY);
            String key = customerId == null ? "anonymous:" + event.get(INTERACTION_ID_KEY) : String.valueOf(customerId);
            grouped.computeIfAbsent(key, k -> new ArrayList<>()).add(event);
        }
        return grouped;
    }

    private Map<String, Object> buildResult(String modelCode, Map<String, BigDecimal> channelScores,
        long uniqueCustomerCount, long anonymousCount, long totalDealEventCount)
    {
        BigDecimal totalScore = BigDecimal.ZERO;
        for (BigDecimal score : channelScores.values())
        {
            totalScore = totalScore.add(score);
        }

        List<Map<String, Object>> channels = new ArrayList<>();
        for (Map.Entry<String, BigDecimal> entry : channelScores.entrySet())
        {
            BigDecimal score = entry.getValue().setScale(4, RoundingMode.HALF_UP);
            Map<String, Object> row = new HashMap<>();
            row.put(CHANNEL_TYPE_KEY, entry.getKey());
            row.put("attributionScore", score);
            row.put("contributionRate", percent(score, totalScore));
            channels.add(row);
        }

        Map<String, Object> data = new HashMap<>();
        data.put("modelCode", modelCode);
        data.put("uniqueCustomerCount", uniqueCustomerCount);
        data.put("anonymousDealEventCount", anonymousCount);
        data.put("totalDealEventCount", totalDealEventCount);
        data.put("channels", channels);
        return data;
    }

    private void addScore(Map<String, BigDecimal> scoreMap, String channelType, BigDecimal delta)
    {
        BigDecimal origin = scoreMap.get(channelType);
        scoreMap.put(channelType, origin == null ? delta : origin.add(delta));
    }

    private String normalizeChannel(Object channelType)
    {
        if (channelType == null)
        {
            return CHANNEL_UNKNOWN;
        }
        String value = String.valueOf(channelType).trim();
        return value.isEmpty() ? CHANNEL_UNKNOWN : value;
    }

    private boolean isAnonymousCustomer(String customerKey)
    {
        return customerKey != null && customerKey.startsWith("anonymous:");
    }

    private BigDecimal percent(BigDecimal numerator, BigDecimal denominator)
    {
        if (denominator == null || denominator.compareTo(BigDecimal.ZERO) <= 0)
        {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return numerator.multiply(new BigDecimal("100")).divide(denominator, 2, RoundingMode.HALF_UP);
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

    private BigDecimal percentDiff(Long current, Long previous)
    {
        if (previous == null || previous <= 0)
        {
            return current > 0 ? new BigDecimal("100.00") : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return new BigDecimal(current - previous)
            .multiply(new BigDecimal("100"))
            .divide(new BigDecimal(previous), 2, RoundingMode.HALF_UP);
    }

    private BigDecimal percentDiff(BigDecimal current, BigDecimal previous)
    {
        if (previous == null || previous.compareTo(BigDecimal.ZERO) <= 0)
        {
            return current.compareTo(BigDecimal.ZERO) > 0 ? new BigDecimal("100.00")
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return current.subtract(previous)
            .multiply(new BigDecimal("100"))
            .divide(previous, 2, RoundingMode.HALF_UP);
    }

    private Long toLong(Object value)
    {
        if (value == null)
        {
            return 0L;
        }
        if (value instanceof Number)
        {
            return ((Number) value).longValue();
        }
        String text = String.valueOf(value).trim();
        if (text.isEmpty())
        {
            return 0L;
        }
        try
        {
            return new BigDecimal(text).longValue();
        }
        catch (Exception ex)
        {
            return 0L;
        }
    }

    private BigDecimal toDecimal(Object value)
    {
        if (value == null)
        {
            return BigDecimal.ZERO;
        }
        if (value instanceof BigDecimal)
        {
            return (BigDecimal) value;
        }
        if (value instanceof Number)
        {
            return BigDecimal.valueOf(((Number) value).doubleValue());
        }
        String text = String.valueOf(value).trim();
        if (text.isEmpty())
        {
            return BigDecimal.ZERO;
        }
        try
        {
            return new BigDecimal(text);
        }
        catch (Exception ex)
        {
            return BigDecimal.ZERO;
        }
    }

    private int normalizeMonths(Integer months)
    {
        if (months == null || months <= 0)
        {
            return 6;
        }
        return Math.min(months, 24);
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

    private Date addMonths(Date date, int months)
    {
        Calendar cal = Calendar.getInstance();
        cal.setTime(date);
        cal.add(Calendar.MONTH, months);
        return cal.getTime();
    }

    private Date addDays(Date date, int days)
    {
        Calendar cal = Calendar.getInstance();
        cal.setTime(date);
        cal.add(Calendar.DAY_OF_MONTH, days);
        return cal.getTime();
    }
}
