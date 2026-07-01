package com.ruoyi.system.domain;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 招商日报 daily_sales_report
 */
public class SalesDailyReport extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long id;

    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date reportDate;

    private Long userId;
    private String userName;
    private Long deptId;
    private String deptName;
    private String status;
    private BigDecimal completionRate;
    private String customerSituation;
    private String summaryText;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date submitTime;

    private Long reviewBy;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date reviewTime;

    private String reviewComment;
    private List<SalesDailyMetric> metrics;

    /** 当前日期是否需要提交，调休/请假全天时为 false。 */
    private Boolean needSubmit;

    /** leave/dayoff/leave_half/dayoff_half/none */
    private String attendanceStatus;
    private String attendanceLabel;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Date getReportDate() { return reportDate; }
    public void setReportDate(Date reportDate) { this.reportDate = reportDate; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }

    public Long getDeptId() { return deptId; }
    public void setDeptId(Long deptId) { this.deptId = deptId; }

    public String getDeptName() { return deptName; }
    public void setDeptName(String deptName) { this.deptName = deptName; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public BigDecimal getCompletionRate() { return completionRate; }
    public void setCompletionRate(BigDecimal completionRate) { this.completionRate = completionRate; }

    public String getCustomerSituation() { return customerSituation; }
    public void setCustomerSituation(String customerSituation) { this.customerSituation = customerSituation; }

    public String getSummaryText() { return summaryText; }
    public void setSummaryText(String summaryText) { this.summaryText = summaryText; }

    public Date getSubmitTime() { return submitTime; }
    public void setSubmitTime(Date submitTime) { this.submitTime = submitTime; }

    public Long getReviewBy() { return reviewBy; }
    public void setReviewBy(Long reviewBy) { this.reviewBy = reviewBy; }

    public Date getReviewTime() { return reviewTime; }
    public void setReviewTime(Date reviewTime) { this.reviewTime = reviewTime; }

    public String getReviewComment() { return reviewComment; }
    public void setReviewComment(String reviewComment) { this.reviewComment = reviewComment; }

    public List<SalesDailyMetric> getMetrics() { return metrics; }
    public void setMetrics(List<SalesDailyMetric> metrics) { this.metrics = metrics; }

    public Boolean getNeedSubmit() { return needSubmit; }
    public void setNeedSubmit(Boolean needSubmit) { this.needSubmit = needSubmit; }

    public String getAttendanceStatus() { return attendanceStatus; }
    public void setAttendanceStatus(String attendanceStatus) { this.attendanceStatus = attendanceStatus; }

    public String getAttendanceLabel() { return attendanceLabel; }
    public void setAttendanceLabel(String attendanceLabel) { this.attendanceLabel = attendanceLabel; }
}
