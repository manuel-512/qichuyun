package com.ruoyi.system.domain;

import java.math.BigDecimal;
import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 调休申请对象 day_off_request
 *
 * @author 伊甸
 * @date 2026-02-27
 */
public class DayOffRequest extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;

    /** 员工ID */
    @Excel(name = "员工ID")
    private Long employeeId;

    /** 员工姓名 */
    @Excel(name = "员工姓名")
    private String employeeName;

    /** 部门ID */
    private Long deptId;

    /** 部门名称 */
    @Excel(name = "部门名称")
    private String deptName;

    /** 调休日期 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Excel(name = "调休日期", width = 20, dateFormat = "yyyy-MM-dd")
    private Date dayOffDate;

    /** 调休结束日期 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Excel(name = "调休结束日期", width = 20, dateFormat = "yyyy-MM-dd")
    private Date dayOffEndDate;

    /** 调休天数(支持0.5步长) */
    @Excel(name = "调休天数")
    private BigDecimal dayOffDays;

    /** 调休类型（1全天/2半天） */
    @Excel(name = "调休类型", readConverterExp = "1=全天,2=半天")
    private Integer dayOffType;

    /** 额度类型（1普通调休/2法定带薪假期） */
    @Excel(name = "额度类型", readConverterExp = "1=普通调休,2=法定带薪假期")
    private Integer quotaType;

    /** 申请原因 */
    @Excel(name = "申请原因")
    private String reason;

    /** 审批状态（0待审批/1已通过/2已拒绝） */
    @Excel(name = "审批状态", readConverterExp = "0=待审批,1=已通过,2=已拒绝")
    private Integer status;

    /** 申请方式（1员工申请/2管理员安排） */
    @Excel(name = "申请方式", readConverterExp = "1=员工申请,2=管理员安排")
    private Integer applyType;

    /** 审批人ID */
    private Long approverId;

    /** 审批人姓名 */
    @Excel(name = "审批人")
    private String approverName;

    /** 审批时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date approveTime;

    /** 审批备注 */
    private String approveRemark;

    /** 开始时段（1=全天,2=下午） */
    private Integer startPeriod;

    /** 结束时段（1=全天,2=上午） */
    private Integer endPeriod;

    /** Whether this request should be handled by the general manager. */
    private Boolean needGeneralManagerApproval;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getEmployeeId() { return employeeId; }
    public void setEmployeeId(Long employeeId) { this.employeeId = employeeId; }

    public String getEmployeeName() { return employeeName; }
    public void setEmployeeName(String employeeName) { this.employeeName = employeeName; }

    public Long getDeptId() { return deptId; }
    public void setDeptId(Long deptId) { this.deptId = deptId; }

    public String getDeptName() { return deptName; }
    public void setDeptName(String deptName) { this.deptName = deptName; }

    public Date getDayOffDate() { return dayOffDate; }
    public void setDayOffDate(Date dayOffDate) { this.dayOffDate = dayOffDate; }

    public Date getDayOffEndDate() { return dayOffEndDate; }
    public void setDayOffEndDate(Date dayOffEndDate) { this.dayOffEndDate = dayOffEndDate; }

    public BigDecimal getDayOffDays() { return dayOffDays; }
    public void setDayOffDays(BigDecimal dayOffDays) { this.dayOffDays = dayOffDays; }

    public Integer getDayOffType() { return dayOffType; }
    public void setDayOffType(Integer dayOffType) { this.dayOffType = dayOffType; }

    public Integer getQuotaType() { return quotaType; }
    public void setQuotaType(Integer quotaType) { this.quotaType = quotaType; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }

    public Integer getApplyType() { return applyType; }
    public void setApplyType(Integer applyType) { this.applyType = applyType; }

    public Long getApproverId() { return approverId; }
    public void setApproverId(Long approverId) { this.approverId = approverId; }

    public String getApproverName() { return approverName; }
    public void setApproverName(String approverName) { this.approverName = approverName; }

    public Date getApproveTime() { return approveTime; }
    public void setApproveTime(Date approveTime) { this.approveTime = approveTime; }

    public String getApproveRemark() { return approveRemark; }
    public void setApproveRemark(String approveRemark) { this.approveRemark = approveRemark; }

    public Integer getStartPeriod() { return startPeriod; }
    public void setStartPeriod(Integer startPeriod) { this.startPeriod = startPeriod; }

    public Integer getEndPeriod() { return endPeriod; }
    public void setEndPeriod(Integer endPeriod) { this.endPeriod = endPeriod; }

    public Boolean getNeedGeneralManagerApproval() { return needGeneralManagerApproval; }
    public void setNeedGeneralManagerApproval(Boolean needGeneralManagerApproval) { this.needGeneralManagerApproval = needGeneralManagerApproval; }

    @Override
    public String toString() {
        return new ToStringBuilder(this, ToStringStyle.MULTI_LINE_STYLE)
            .append("id", getId())
            .append("employeeId", getEmployeeId())
            .append("employeeName", getEmployeeName())
            .append("deptId", getDeptId())
            .append("deptName", getDeptName())
            .append("dayOffDate", getDayOffDate())
            .append("dayOffType", getDayOffType())
            .append("quotaType", getQuotaType())
            .append("reason", getReason())
            .append("status", getStatus())
            .append("applyType", getApplyType())
            .append("approverId", getApproverId())
            .append("approverName", getApproverName())
            .append("approveTime", getApproveTime())
            .append("approveRemark", getApproveRemark())
            .append("needGeneralManagerApproval", getNeedGeneralManagerApproval())
            .append("createBy", getCreateBy())
            .append("createTime", getCreateTime())
            .append("updateBy", getUpdateBy())
            .append("updateTime", getUpdateTime())
            .append("remark", getRemark())
            .toString();
    }
}
