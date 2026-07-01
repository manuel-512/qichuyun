package com.ruoyi.system.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.system.domain.SalesDailyMetric;
import com.ruoyi.system.domain.SalesDailyReport;
import com.ruoyi.system.mapper.SalesDailyReportMapper;
import com.ruoyi.system.service.ISalesDailyReportService;

/**
 * 招商日报业务实现
 */
@Service
public class SalesDailyReportServiceImpl implements ISalesDailyReportService
{
    private static final Long MARKETING_DEPT_ID = 102L;

    private static final String STATUS_DRAFT = "draft";
    private static final String STATUS_SUBMITTED = "submitted";
    private static final String STATUS_NOT_SUBMITTED = "not_submitted";
    private static final String STATUS_RETURNED = "returned";
    private static final String STATUS_LEAVE = "leave";
    private static final String STATUS_DAYOFF = "dayoff";

    private static final List<MetricDefinition> METRIC_DEFINITIONS = new ArrayList<>();

    static {
        METRIC_DEFINITIONS.add(new MetricDefinition("first_visit", "首访", 10));
        METRIC_DEFINITIONS.add(new MetricDefinition("second_visit", "二访", 20));
        METRIC_DEFINITIONS.add(new MetricDefinition("visit", "拜访", 30));
        METRIC_DEFINITIONS.add(new MetricDefinition("revisit", "回访", 40));
        METRIC_DEFINITIONS.add(new MetricDefinition("cold_visit", "陌拜", 50));
        METRIC_DEFINITIONS.add(new MetricDefinition("outbound_call", "电call", 60));
        METRIC_DEFINITIONS.add(new MetricDefinition("outbound_intention", "电call意向", 70));
        METRIC_DEFINITIONS.add(new MetricDefinition("inbound_call", "来电", 80));
        METRIC_DEFINITIONS.add(new MetricDefinition("inbound_intention", "来电意向", 90));
        METRIC_DEFINITIONS.add(new MetricDefinition("poster", "贴广告", 100));
        METRIC_DEFINITIONS.add(new MetricDefinition("online_promotion", "线上推广", 110));
    }

    @Autowired
    private SalesDailyReportMapper salesDailyReportMapper;

    @Override
    public SalesDailyReport getTodayReport(Date reportDate)
    {
        SysUser user = currentUser();
        ensureMarketingUser(user);

        Date targetDate = normalizeDate(reportDate != null ? reportDate : new Date());
        AbsenceState absence = findAbsenceState(user.getUserId(), targetDate);

        SalesDailyReport report = salesDailyReportMapper.selectReportByUserDate(user.getUserId(), targetDate);
        if (report == null) {
            report = new SalesDailyReport();
            report.setReportDate(targetDate);
            report.setUserId(user.getUserId());
            report.setUserName(displayName(user));
            report.setDeptId(user.getDeptId());
            report.setDeptName("招商部");
            report.setStatus(absence.needSubmit ? STATUS_DRAFT : absence.status);
            report.setMetrics(defaultMetrics());
        } else {
            report.setMetrics(loadMetricsOrDefault(report.getId()));
        }
        applyAbsence(report, absence);
        return report;
    }

    @Override
    @Transactional
    public SalesDailyReport saveReport(SalesDailyReport input)
    {
        SysUser user = currentUser();
        ensureMarketingUser(user);

        Date reportDate = normalizeDate(input != null && input.getReportDate() != null ? input.getReportDate() : new Date());
        AbsenceState absence = findAbsenceState(user.getUserId(), reportDate);
        if (!absence.needSubmit) {
            throw new ServiceException(absence.label + "状态下无需提交招商日报");
        }

        SalesDailyReport existing = salesDailyReportMapper.selectReportByUserDate(user.getUserId(), reportDate);

        SalesDailyReport report = existing != null ? existing : new SalesDailyReport();
        report.setReportDate(reportDate);
        report.setUserId(user.getUserId());
        report.setUserName(displayName(user));
        report.setDeptId(user.getDeptId());
        report.setDeptName("招商部");
        report.setCustomerSituation(input != null ? input.getCustomerSituation() : null);
        report.setMetrics(mergeMetrics(input != null ? input.getMetrics() : null));
        report.setCompletionRate(calculateCompletionRate(report.getMetrics()));
        report.setSummaryText(generateSummaryText(report));
        report.setStatus(resolveSavedStatus(existing));
        if (existing != null && STATUS_SUBMITTED.equals(existing.getStatus())) {
            report.setSubmitTime(existing.getSubmitTime());
        }
        report.setUpdateBy(SecurityUtils.getUsername());

        if (existing == null) {
            report.setCreateBy(SecurityUtils.getUsername());
            salesDailyReportMapper.insertReport(report);
        } else {
            salesDailyReportMapper.updateReport(report);
        }

        replaceMetrics(report);
        return selectReportById(report.getId());
    }

    private String resolveSavedStatus(SalesDailyReport existing)
    {
        if (existing == null) {
            return STATUS_DRAFT;
        }
        if (STATUS_SUBMITTED.equals(existing.getStatus())) {
            return STATUS_SUBMITTED;
        }
        if (STATUS_RETURNED.equals(existing.getStatus())) {
            return STATUS_RETURNED;
        }
        return STATUS_DRAFT;
    }

    @Override
    @Transactional
    public SalesDailyReport submitReport(SalesDailyReport input)
    {
        SalesDailyReport report = saveReport(input);
        report.setStatus(STATUS_SUBMITTED);
        report.setSubmitTime(new Date());
        report.setSummaryText(generateSummaryText(report));
        report.setCompletionRate(calculateCompletionRate(report.getMetrics()));
        report.setUpdateBy(SecurityUtils.getUsername());
        salesDailyReportMapper.updateReport(report);
        return selectReportById(report.getId());
    }

    @Override
    public SalesDailyReport selectReportById(Long id)
    {
        SalesDailyReport report = salesDailyReportMapper.selectReportById(id);
        if (report != null) {
            report.setMetrics(loadMetricsOrDefault(report.getId()));
            report.setNeedSubmit(true);
            report.setAttendanceStatus("none");
            report.setAttendanceLabel("");
        }
        return report;
    }

    @Override
    public Map<String, Object> getDashboard(Date reportDate)
    {
        Date targetDate = normalizeDate(reportDate != null ? reportDate : new Date());
        List<Map<String, Object>> users = salesDailyReportMapper.selectMarketingUsers();
        List<SalesDailyReport> reports = salesDailyReportMapper.selectReportsByDate(targetDate);
        Map<Long, SalesDailyReport> reportByUser = reports.stream()
            .filter(r -> r.getUserId() != null)
            .collect(Collectors.toMap(SalesDailyReport::getUserId, r -> r, (a, b) -> a));
        attachMetrics(reports);

        Map<Long, AbsenceState> absenceByUser = loadAbsenceMap(targetDate);
        List<Map<String, Object>> cards = new ArrayList<>();

        int shouldSubmitCount = 0;
        int submittedCount = 0;
        int notSubmittedCount = 0;
        int exemptCount = 0;
        BigDecimal completionTotal = BigDecimal.ZERO;
        int completionCount = 0;

        for (Map<String, Object> user : users) {
            Long userId = asLong(mapValue(user, "userId", "user_id", "USER_ID", "USERID"));
            SalesDailyReport report = reportByUser.get(userId);
            AbsenceState absence = absenceByUser.getOrDefault(userId, AbsenceState.none());
            Map<String, Object> card = buildCard(user, report, absence, targetDate);
            cards.add(card);

            boolean needSubmit = Boolean.TRUE.equals(card.get("needSubmit"));
            if (needSubmit) {
                shouldSubmitCount++;
                if (STATUS_SUBMITTED.equals(card.get("status"))) {
                    submittedCount++;
                    BigDecimal rate = asBigDecimal(card.get("completionRate"));
                    completionTotal = completionTotal.add(rate);
                    completionCount++;
                } else if (STATUS_NOT_SUBMITTED.equals(card.get("status")) || STATUS_DRAFT.equals(card.get("status")) || STATUS_RETURNED.equals(card.get("status"))) {
                    notSubmittedCount++;
                }
            } else {
                exemptCount++;
            }
        }

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("employeeCount", users.size());
        summary.put("shouldSubmitCount", shouldSubmitCount);
        summary.put("submittedCount", submittedCount);
        summary.put("notSubmittedCount", notSubmittedCount);
        summary.put("exemptCount", exemptCount);
        summary.put("submitRate", shouldSubmitCount == 0 ? BigDecimal.ZERO :
            BigDecimal.valueOf(submittedCount).multiply(BigDecimal.valueOf(100)).divide(BigDecimal.valueOf(shouldSubmitCount), 2, RoundingMode.HALF_UP));
        summary.put("avgCompletionRate", completionCount == 0 ? BigDecimal.ZERO :
            completionTotal.divide(BigDecimal.valueOf(completionCount), 2, RoundingMode.HALF_UP));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("date", new SimpleDateFormat("yyyy-MM-dd").format(targetDate));
        result.put("summary", summary);
        result.put("cards", cards);
        result.put("metrics", metricDefinitionsForView());
        return result;
    }

    @Override
    public String getWechatText(Long reportId, Date reportDate)
    {
        SalesDailyReport report = reportId != null ? selectReportById(reportId) : null;
        if (report == null) {
            SysUser user = currentUser();
            Date targetDate = normalizeDate(reportDate != null ? reportDate : new Date());
            report = salesDailyReportMapper.selectReportByUserDate(user.getUserId(), targetDate);
            if (report != null) {
                report.setMetrics(loadMetricsOrDefault(report.getId()));
            }
        }
        if (report == null) {
            throw new ServiceException("招商日报不存在");
        }
        return generateSummaryText(report);
    }

    private void replaceMetrics(SalesDailyReport report)
    {
        salesDailyReportMapper.deleteMetricsByReportId(report.getId());
        for (SalesDailyMetric metric : report.getMetrics()) {
            metric.setReportId(report.getId());
            salesDailyReportMapper.insertMetric(metric);
        }
    }

    private void attachMetrics(List<SalesDailyReport> reports)
    {
        List<Long> reportIds = reports.stream().map(SalesDailyReport::getId).filter(Objects::nonNull).collect(Collectors.toList());
        if (reportIds.isEmpty()) {
            return;
        }
        List<SalesDailyMetric> metrics = salesDailyReportMapper.selectMetricsByReportIds(reportIds);
        Map<Long, List<SalesDailyMetric>> metricByReport = metrics.stream().collect(Collectors.groupingBy(SalesDailyMetric::getReportId));
        for (SalesDailyReport report : reports) {
            report.setMetrics(metricByReport.getOrDefault(report.getId(), defaultMetrics()));
        }
    }

    private Map<String, Object> buildCard(Map<String, Object> user, SalesDailyReport report, AbsenceState absence, Date reportDate)
    {
        Long userId = asLong(mapValue(user, "userId", "user_id", "USER_ID", "USERID"));
        String userName = asString(mapValue(user, "userName", "user_name", "USER_NAME", "USERNAME"));
        String deptName = asString(mapValue(user, "deptName", "dept_name", "DEPT_NAME", "DEPTNAME"));
        boolean needSubmit = absence.needSubmit;

        String status;
        String statusLabel;
        if (!needSubmit) {
            status = absence.status;
            statusLabel = absence.label + "，无需提交";
        } else if (report == null) {
            status = STATUS_NOT_SUBMITTED;
            statusLabel = "未提交";
        } else {
            status = StringUtils.isNotEmpty(report.getStatus()) ? report.getStatus() : STATUS_DRAFT;
            statusLabel = statusLabel(status);
        }

        List<SalesDailyMetric> metrics = report != null ? loadMetricsOrDefaultFromReport(report) : defaultMetrics();
        BigDecimal completionRate = report != null && report.getCompletionRate() != null
            ? report.getCompletionRate()
            : calculateCompletionRate(metrics);

        Map<String, Object> card = new LinkedHashMap<>();
        card.put("userId", userId);
        card.put("userName", userName);
        card.put("deptId", asLong(mapValue(user, "deptId", "dept_id", "DEPT_ID", "DEPTID")));
        card.put("deptName", deptName);
        card.put("date", new SimpleDateFormat("yyyy-MM-dd").format(reportDate));
        card.put("reportId", report != null ? report.getId() : null);
        card.put("status", status);
        card.put("statusLabel", statusLabel);
        card.put("needSubmit", needSubmit);
        card.put("attendanceStatus", absence.status);
        card.put("attendanceLabel", absence.label);
        card.put("completionRate", completionRate);
        card.put("metrics", metrics);
        card.put("customerSituation", report != null ? report.getCustomerSituation() : "");
        card.put("summaryText", report != null ? report.getSummaryText() : "");
        card.put("submitTime", report != null ? report.getSubmitTime() : null);
        return card;
    }

    private List<SalesDailyMetric> loadMetricsOrDefaultFromReport(SalesDailyReport report)
    {
        if (report.getMetrics() != null && !report.getMetrics().isEmpty()) {
            return report.getMetrics();
        }
        return report.getId() == null ? defaultMetrics() : loadMetricsOrDefault(report.getId());
    }

    private List<SalesDailyMetric> loadMetricsOrDefault(Long reportId)
    {
        List<SalesDailyMetric> metrics = salesDailyReportMapper.selectMetricsByReportId(reportId);
        return metrics == null || metrics.isEmpty() ? defaultMetrics() : mergeMetrics(metrics);
    }

    private List<SalesDailyMetric> defaultMetrics()
    {
        List<SalesDailyMetric> metrics = new ArrayList<>();
        for (MetricDefinition definition : METRIC_DEFINITIONS) {
            SalesDailyMetric metric = new SalesDailyMetric();
            metric.setMetricCode(definition.code);
            metric.setMetricName(definition.name);
            metric.setActualValue(0);
            metric.setTargetValue(0);
            metric.setAutoValue(0);
            metric.setManualValue(0);
            metric.setSourceType("manual");
            metric.setSortOrder(definition.sortOrder);
            metrics.add(metric);
        }
        return metrics;
    }

    private List<SalesDailyMetric> mergeMetrics(List<SalesDailyMetric> input)
    {
        Map<String, SalesDailyMetric> inputMap = input == null ? Collections.emptyMap() :
            input.stream().filter(m -> StringUtils.isNotEmpty(m.getMetricCode()))
                .collect(Collectors.toMap(SalesDailyMetric::getMetricCode, m -> m, (a, b) -> a));
        List<SalesDailyMetric> merged = new ArrayList<>();
        for (MetricDefinition definition : METRIC_DEFINITIONS) {
            SalesDailyMetric source = inputMap.get(definition.code);
            if (source == null && "outbound_intention".equals(definition.code)) {
                source = inputMap.get("intention");
            }
            SalesDailyMetric metric = new SalesDailyMetric();
            metric.setMetricCode(definition.code);
            metric.setMetricName(definition.name);
            metric.setActualValue(nonNegative(source != null ? source.getActualValue() : 0));
            metric.setTargetValue(nonNegative(source != null ? source.getTargetValue() : 0));
            metric.setAutoValue(nonNegative(source != null ? source.getAutoValue() : 0));
            metric.setManualValue(nonNegative(source != null ? source.getManualValue() : metric.getActualValue()));
            metric.setSourceType(StringUtils.isNotEmpty(source != null ? source.getSourceType() : null) ? source.getSourceType() : "manual");
            metric.setSortOrder(definition.sortOrder);
            merged.add(metric);
        }
        return merged;
    }

    private BigDecimal calculateCompletionRate(List<SalesDailyMetric> metrics)
    {
        int actual = 0;
        int target = 0;
        for (SalesDailyMetric metric : metrics == null ? Collections.<SalesDailyMetric>emptyList() : metrics) {
            actual += nonNegative(metric.getActualValue());
            target += nonNegative(metric.getTargetValue());
        }
        if (target <= 0) {
            return BigDecimal.ZERO;
        }
        return BigDecimal.valueOf(actual).multiply(BigDecimal.valueOf(100))
            .divide(BigDecimal.valueOf(target), 2, RoundingMode.HALF_UP);
    }

    private String generateSummaryText(SalesDailyReport report)
    {
        Map<String, SalesDailyMetric> metrics = (report.getMetrics() == null ? defaultMetrics() : report.getMetrics())
            .stream().collect(Collectors.toMap(SalesDailyMetric::getMetricCode, m -> m, (a, b) -> a));
        StringBuilder text = new StringBuilder();
        text.append(formatChineseDate(report.getReportDate())).append("\n");
        text.append("一、数据：\n");
        text.append("1、首访：").append(metricText(metrics.get("first_visit"))).append("组，二访：").append(metricText(metrics.get("second_visit"))).append("组\n");
        text.append("2、拜访：").append(metricText(metrics.get("visit"))).append("组，回访：").append(metricText(metrics.get("revisit"))).append("组，陌拜：").append(metricText(metrics.get("cold_visit"))).append("组\n");
        text.append("3、电call：").append(metricText(metrics.get("outbound_call"))).append("组，意向：").append(metricText(metrics.get("outbound_intention"))).append("组\n");
        text.append("4、来电：").append(metricText(metrics.get("inbound_call"))).append("组，意向：").append(metricText(metrics.get("inbound_intention"))).append("组\n");
        text.append("5、贴广告：").append(metricText(metrics.get("poster"))).append("组，线上推广：").append(metricText(metrics.get("online_promotion"))).append("组\n");
        text.append("二、客情：\n");
        text.append(StringUtils.isNotEmpty(report.getCustomerSituation()) ? report.getCustomerSituation() : "无");
        return text.toString();
    }

    private String metricText(SalesDailyMetric metric)
    {
        if (metric == null) {
            return "0/0";
        }
        return nonNegative(metric.getActualValue()) + "/" + nonNegative(metric.getTargetValue());
    }

    private String formatChineseDate(Date date)
    {
        Calendar c = Calendar.getInstance();
        c.setTime(date != null ? date : new Date());
        return c.get(Calendar.YEAR) + "年" + (c.get(Calendar.MONTH) + 1) + "月" + c.get(Calendar.DAY_OF_MONTH) + "日";
    }

    private Map<Long, AbsenceState> loadAbsenceMap(Date reportDate)
    {
        Map<Long, AbsenceState> map = new HashMap<>();
        for (Map<String, Object> row : salesDailyReportMapper.selectApprovedLeavesByDate(reportDate)) {
            Long userId = asLong(mapValue(row, "userId", "user_id", "USER_ID", "USERID", "employeeId", "employee_id"));
            if (userId == null) {
                continue;
            }
            BigDecimal days = asBigDecimal(mapValue(row, "days", "DAYS"));
            map.put(userId, days.compareTo(BigDecimal.ONE) >= 0 ? AbsenceState.leave() : AbsenceState.leaveHalf());
        }
        for (Map<String, Object> row : salesDailyReportMapper.selectApprovedDayOffsByDate(reportDate)) {
            Long userId = asLong(mapValue(row, "userId", "user_id", "USER_ID", "USERID", "employeeId", "employee_id"));
            if (userId == null) {
                continue;
            }
            if (map.containsKey(userId) && !map.get(userId).needSubmit) {
                continue;
            }
            BigDecimal days = asBigDecimal(mapValue(row, "days", "DAYS"));
            map.put(userId, days.compareTo(BigDecimal.ONE) >= 0 ? AbsenceState.dayoff() : AbsenceState.dayoffHalf());
        }
        return map;
    }

    private AbsenceState findAbsenceState(Long userId, Date reportDate)
    {
        return loadAbsenceMap(reportDate).getOrDefault(userId, AbsenceState.none());
    }

    private void applyAbsence(SalesDailyReport report, AbsenceState absence)
    {
        report.setNeedSubmit(absence.needSubmit);
        report.setAttendanceStatus(absence.status);
        report.setAttendanceLabel(absence.label);
    }

    private SysUser currentUser()
    {
        return SecurityUtils.getLoginUser().getUser();
    }

    private void ensureMarketingUser(SysUser user)
    {
        if (user == null || user.getDeptId() == null || !MARKETING_DEPT_ID.equals(user.getDeptId())) {
            throw new ServiceException("仅招商部人员可以填报招商日报");
        }
    }

    private String displayName(SysUser user)
    {
        if (StringUtils.isNotEmpty(user.getRealName())) {
            return user.getRealName();
        }
        if (StringUtils.isNotEmpty(user.getNickName())) {
            return user.getNickName();
        }
        return user.getUserName();
    }

    private Date normalizeDate(Date date)
    {
        Calendar c = Calendar.getInstance();
        c.setTime(date != null ? date : new Date());
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTime();
    }

    private int nonNegative(Integer value)
    {
        return value == null || value < 0 ? 0 : value;
    }

    private Long asLong(Object value)
    {
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        if (value == null) {
            return null;
        }
        return Long.valueOf(String.valueOf(value));
    }

    private String asString(Object value)
    {
        return value == null ? "" : String.valueOf(value);
    }

    private Object mapValue(Map<String, Object> row, String... keys)
    {
        if (row == null || keys == null) {
            return null;
        }
        for (String key : keys) {
            if (row.containsKey(key)) {
                return row.get(key);
            }
        }
        for (Map.Entry<String, Object> entry : row.entrySet()) {
            for (String key : keys) {
                if (entry.getKey() != null && entry.getKey().equalsIgnoreCase(key)) {
                    return entry.getValue();
                }
            }
        }
        return null;
    }

    private BigDecimal asBigDecimal(Object value)
    {
        if (value instanceof BigDecimal) {
            return (BigDecimal) value;
        }
        if (value instanceof Number) {
            return BigDecimal.valueOf(((Number) value).doubleValue());
        }
        if (value == null) {
            return BigDecimal.ZERO;
        }
        try {
            return new BigDecimal(String.valueOf(value));
        } catch (Exception e) {
            return BigDecimal.ZERO;
        }
    }

    private String statusLabel(String status)
    {
        if (STATUS_SUBMITTED.equals(status)) {
            return "已提交";
        }
        if (STATUS_RETURNED.equals(status)) {
            return "已退回";
        }
        if (STATUS_DRAFT.equals(status)) {
            return "草稿";
        }
        return "未提交";
    }

    private List<Map<String, Object>> metricDefinitionsForView()
    {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (MetricDefinition definition : METRIC_DEFINITIONS) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("metricCode", definition.code);
            row.put("metricName", definition.name);
            row.put("sortOrder", definition.sortOrder);
            rows.add(row);
        }
        return rows;
    }

    private static class MetricDefinition
    {
        private final String code;
        private final String name;
        private final Integer sortOrder;

        private MetricDefinition(String code, String name, Integer sortOrder)
        {
            this.code = code;
            this.name = name;
            this.sortOrder = sortOrder;
        }
    }

    private static class AbsenceState
    {
        private final String status;
        private final String label;
        private final boolean needSubmit;

        private AbsenceState(String status, String label, boolean needSubmit)
        {
            this.status = status;
            this.label = label;
            this.needSubmit = needSubmit;
        }

        private static AbsenceState none() { return new AbsenceState("none", "", true); }
        private static AbsenceState leave() { return new AbsenceState(STATUS_LEAVE, "请假", false); }
        private static AbsenceState leaveHalf() { return new AbsenceState("leave_half", "半天请假", true); }
        private static AbsenceState dayoff() { return new AbsenceState(STATUS_DAYOFF, "调休", false); }
        private static AbsenceState dayoffHalf() { return new AbsenceState("dayoff_half", "半天调休", true); }
    }
}
