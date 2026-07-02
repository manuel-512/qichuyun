package com.ruoyi.system.domain;

import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 招商日报指标 daily_sales_metric
 */
public class SalesDailyMetric extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long id;
    private Long reportId;
    private String metricCode;
    private String metricName;
    private Integer actualValue;
    private Integer targetValue;
    private Integer autoValue;
    private Integer manualValue;
    private String sourceType;
    private Integer sortOrder;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getReportId() { return reportId; }
    public void setReportId(Long reportId) { this.reportId = reportId; }

    public String getMetricCode() { return metricCode; }
    public void setMetricCode(String metricCode) { this.metricCode = metricCode; }

    public String getMetricName() { return metricName; }
    public void setMetricName(String metricName) { this.metricName = metricName; }

    public Integer getActualValue() { return actualValue; }
    public void setActualValue(Integer actualValue) { this.actualValue = actualValue; }

    public Integer getTargetValue() { return targetValue; }
    public void setTargetValue(Integer targetValue) { this.targetValue = targetValue; }

    public Integer getAutoValue() { return autoValue; }
    public void setAutoValue(Integer autoValue) { this.autoValue = autoValue; }

    public Integer getManualValue() { return manualValue; }
    public void setManualValue(Integer manualValue) { this.manualValue = manualValue; }

    public String getSourceType() { return sourceType; }
    public void setSourceType(String sourceType) { this.sourceType = sourceType; }

    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
}
