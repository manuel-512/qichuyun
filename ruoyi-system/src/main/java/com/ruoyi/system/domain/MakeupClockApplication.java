package com.ruoyi.system.domain;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 补卡申请对象 makeup_clock_application
 * 
 * @author 伊甸
 * @date 2026-02-20
 */
public class MakeupClockApplication extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;

    /** 员工ID（关联sys_user.user_id） */
    @Excel(name = "员工ID", readConverterExp = "关=联sys_user.user_id")
    private Long employeeId;

    /** 员工姓名（冗余字段） */
    @Excel(name = "员工姓名", readConverterExp = "冗=余字段")
    private String employeeName;

    /** 部门ID（关联sys_dept.dept_id） */
    @Excel(name = "部门ID", readConverterExp = "关=联sys_dept.dept_id")
    private Long deptId;

    /** 部门名称（冗余字段） */
    @Excel(name = "部门名称", readConverterExp = "冗=余字段")
    private String deptName;

    /** 补卡日期 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Excel(name = "补卡日期", width = 30, dateFormat = "yyyy-MM-dd")
    private Date makeupDate;

    /** 补卡时间 */
    @Excel(name = "补卡时间")
    private String makeupTime;

    /** 打卡类型（1上班/2下班） */
    @Excel(name = "打卡类型", readConverterExp = "1=上班/2下班")
    private Long clockType;

    /** 未打卡原因 */
    private String reason;

    /** 证明材料URL */
    private String attachmentUrl;

    /** 申请时间 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Excel(name = "申请时间", width = 30, dateFormat = "yyyy-MM-dd")
    private Date applyTime;

    /** 当月已补卡次数 */
    @Excel(name = "当月已补卡次数")
    private Long monthCount;

    /** 是否申请特批（0否/1是） */
    @Excel(name = "是否申请特批", readConverterExp = "0=否/1是")
    private Long isSpecialApproval;

    /** 特批原因（如：系统故障） */
    private String specialReason;

    /** 是否作为特批通过（0否/1是） */
    @Excel(name = "是否作为特批通过", readConverterExp = "0=否/1是")
    private Long isApprovedAsSpecial;

    /** 审批人ID */
    @Excel(name = "审批人ID")
    private Long approverId;

    /** 审批时间 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Excel(name = "审批时间", width = 30, dateFormat = "yyyy-MM-dd")
    private Date approveTime;

    /** 状态（0待审批/1已通过/2已拒绝） */
    @Excel(name = "状态", readConverterExp = "0=待审批/1已通过/2已拒绝")
    private Long status;

    /** 拒绝原因 */
    private String rejectReason;

    /** 审批人姓名（非数据库字段，通过关联查询获取） */
    private String approverName;

    public void setId(Long id) 
    {
        this.id = id;
    }

    public Long getId() 
    {
        return id;
    }

    public void setEmployeeId(Long employeeId) 
    {
        this.employeeId = employeeId;
    }

    public Long getEmployeeId() 
    {
        return employeeId;
    }

    public void setEmployeeName(String employeeName) 
    {
        this.employeeName = employeeName;
    }

    public String getEmployeeName() 
    {
        return employeeName;
    }

    public void setDeptId(Long deptId) 
    {
        this.deptId = deptId;
    }

    public Long getDeptId() 
    {
        return deptId;
    }

    public void setDeptName(String deptName) 
    {
        this.deptName = deptName;
    }

    public String getDeptName() 
    {
        return deptName;
    }

    public void setMakeupDate(Date makeupDate) 
    {
        this.makeupDate = makeupDate;
    }

    public Date getMakeupDate() 
    {
        return makeupDate;
    }

    public void setMakeupTime(String makeupTime)
    {
        this.makeupTime = makeupTime;
    }

    public String getMakeupTime()
    {
        return makeupTime;
    }

    public void setClockType(Long clockType) 
    {
        this.clockType = clockType;
    }

    public Long getClockType() 
    {
        return clockType;
    }

    public void setReason(String reason) 
    {
        this.reason = reason;
    }

    public String getReason() 
    {
        return reason;
    }

    public void setAttachmentUrl(String attachmentUrl) 
    {
        this.attachmentUrl = attachmentUrl;
    }

    public String getAttachmentUrl() 
    {
        return attachmentUrl;
    }

    public void setApplyTime(Date applyTime) 
    {
        this.applyTime = applyTime;
    }

    public Date getApplyTime() 
    {
        return applyTime;
    }

    public void setMonthCount(Long monthCount) 
    {
        this.monthCount = monthCount;
    }

    public Long getMonthCount() 
    {
        return monthCount;
    }

    public void setIsSpecialApproval(Long isSpecialApproval) 
    {
        this.isSpecialApproval = isSpecialApproval;
    }

    public Long getIsSpecialApproval() 
    {
        return isSpecialApproval;
    }

    public void setSpecialReason(String specialReason) 
    {
        this.specialReason = specialReason;
    }

    public String getSpecialReason() 
    {
        return specialReason;
    }

    public void setIsApprovedAsSpecial(Long isApprovedAsSpecial) 
    {
        this.isApprovedAsSpecial = isApprovedAsSpecial;
    }

    public Long getIsApprovedAsSpecial() 
    {
        return isApprovedAsSpecial;
    }

    public void setApproverId(Long approverId) 
    {
        this.approverId = approverId;
    }

    public Long getApproverId() 
    {
        return approverId;
    }

    public void setApproveTime(Date approveTime) 
    {
        this.approveTime = approveTime;
    }

    public Date getApproveTime() 
    {
        return approveTime;
    }

    public void setStatus(Long status) 
    {
        this.status = status;
    }

    public Long getStatus() 
    {
        return status;
    }

    public void setRejectReason(String rejectReason) 
    {
        this.rejectReason = rejectReason;
    }

    public String getRejectReason() 
    {
        return rejectReason;
    }

    public void setApproverName(String approverName)
    {
        this.approverName = approverName;
    }

    public String getApproverName()
    {
        return approverName;
    }

    @Override
    public String toString() {
        return new ToStringBuilder(this,ToStringStyle.MULTI_LINE_STYLE)
            .append("id", getId())
            .append("employeeId", getEmployeeId())
            .append("employeeName", getEmployeeName())
            .append("deptId", getDeptId())
            .append("deptName", getDeptName())
            .append("makeupDate", getMakeupDate())
            .append("makeupTime", getMakeupTime())
            .append("clockType", getClockType())
            .append("reason", getReason())
            .append("attachmentUrl", getAttachmentUrl())
            .append("applyTime", getApplyTime())
            .append("monthCount", getMonthCount())
            .append("isSpecialApproval", getIsSpecialApproval())
            .append("specialReason", getSpecialReason())
            .append("isApprovedAsSpecial", getIsApprovedAsSpecial())
            .append("approverId", getApproverId())
            .append("approveTime", getApproveTime())
            .append("status", getStatus())
            .append("rejectReason", getRejectReason())
            .append("approverName", getApproverName())
            .append("remark", getRemark())
            .append("createBy", getCreateBy())
            .append("createTime", getCreateTime())
            .append("updateBy", getUpdateBy())
            .append("updateTime", getUpdateTime())
            .toString();
    }
}
