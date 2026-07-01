package com.ruoyi.system.domain;

import java.math.BigDecimal;
import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 请假申请对象 leave_application
 * 
 * @author 伊甸
 * @date 2026-02-20
 */
public class LeaveApplication extends BaseEntity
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

    /** 请假类型（1病假/2事假/3年假/4婚假/5产假） */
    @Excel(name = "请假类型", readConverterExp = "1=病假/2事假/3年假/4婚假/5产假")
    private Long leaveType;

    /** 请假开始时间 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Excel(name = "请假开始时间", width = 30, dateFormat = "yyyy-MM-dd")
    private Date startTime;

    /** 请假结束时间 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Excel(name = "请假结束时间", width = 30, dateFormat = "yyyy-MM-dd")
    private Date endTime;

    /** 请假天数 */
    @Excel(name = "请假天数")
    private BigDecimal leaveDays;

    /** 开始时段（1上午/2下午/3全天） */
    @Excel(name = "开始时段", readConverterExp = "1=上午/2=下午/3=全天")
    private Integer startPeriod;

    /** 结束时段（1上午/2下午/3全天） */
    @Excel(name = "结束时段", readConverterExp = "1=上午/2=下午/3=全天")
    private Integer endPeriod;

    /** 是否带薪(0=否,1=是) */
    @Excel(name = "是否带薪", readConverterExp = "0=否,1=是")
    private Long isPaid;

    /** 请假事由 */
    private String reason;

    /** 证明材料URL */
    private String attachmentUrl;

    /** 申请时间 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Excel(name = "申请时间", width = 30, dateFormat = "yyyy-MM-dd")
    private Date applyTime;

    /** 审批人ID */
    @Excel(name = "审批人ID")
    private Long approverId;

    /** 审批时间 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Excel(name = "审批时间", width = 30, dateFormat = "yyyy-MM-dd")
    private Date approveTime;

    /** 状态（0待审批/1已通过/2已拒绝/3已撤销） */
    @Excel(name = "状态", readConverterExp = "0=待审批/1已通过/2已拒绝/3已撤销")
    private Long status;

    /** 拒绝原因 */
    private String rejectReason;

    /** 审批阶段（0待审批/2审批完成） */
    @Excel(name = "审批阶段", readConverterExp = "0=待审批/2=审批完成")
    private Integer approvalLevel;

    /** 审批意见 */
    private String approvalComment;

    /** 审批人姓名（非数据库字段，通过关联查询获取） */
    private String approverName;

    /** 是否需要总经理特批（非数据库字段，前端确认用） */
    private Boolean needGeneralManagerApproval;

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

    public void setLeaveType(Long leaveType) 
    {
        this.leaveType = leaveType;
    }

    public Long getLeaveType() 
    {
        return leaveType;
    }

    public void setStartTime(Date startTime) 
    {
        this.startTime = startTime;
    }

    public Date getStartTime() 
    {
        return startTime;
    }

    public void setEndTime(Date endTime) 
    {
        this.endTime = endTime;
    }

    public Date getEndTime() 
    {
        return endTime;
    }

    public void setLeaveDays(BigDecimal leaveDays) 
    {
        this.leaveDays = leaveDays;
    }

    public BigDecimal getLeaveDays()
    {
        return leaveDays;
    }

    public void setStartPeriod(Integer startPeriod)
    {
        this.startPeriod = startPeriod;
    }

    public Integer getStartPeriod()
    {
        return startPeriod;
    }

    public void setEndPeriod(Integer endPeriod)
    {
        this.endPeriod = endPeriod;
    }

    public Integer getEndPeriod()
    {
        return endPeriod;
    }

    public void setIsPaid(Long isPaid)
    {
        this.isPaid = isPaid;
    }

    public Long getIsPaid()
    {
        return isPaid;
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

    public void setApprovalLevel(Integer approvalLevel)
    {
        this.approvalLevel = approvalLevel;
    }

    public Integer getApprovalLevel()
    {
        return approvalLevel;
    }

    public void setApprovalComment(String approvalComment)
    {
        this.approvalComment = approvalComment;
    }

    public String getApprovalComment()
    {
        return approvalComment;
    }

    public void setApproverName(String approverName)
    {
        this.approverName = approverName;
    }

    public String getApproverName()
    {
        return approverName;
    }

    public void setNeedGeneralManagerApproval(Boolean needGeneralManagerApproval)
    {
        this.needGeneralManagerApproval = needGeneralManagerApproval;
    }

    public Boolean getNeedGeneralManagerApproval()
    {
        return needGeneralManagerApproval;
    }

    @Override
    public String toString() {
        return new ToStringBuilder(this,ToStringStyle.MULTI_LINE_STYLE)
            .append("id", getId())
            .append("employeeId", getEmployeeId())
            .append("employeeName", getEmployeeName())
            .append("deptId", getDeptId())
            .append("deptName", getDeptName())
            .append("leaveType", getLeaveType())
            .append("startTime", getStartTime())
            .append("endTime", getEndTime())
            .append("leaveDays", getLeaveDays())
            .append("startPeriod", getStartPeriod())
            .append("endPeriod", getEndPeriod())
            .append("reason", getReason())
            .append("attachmentUrl", getAttachmentUrl())
            .append("applyTime", getApplyTime())
            .append("approverId", getApproverId())
            .append("approveTime", getApproveTime())
            .append("status", getStatus())
            .append("rejectReason", getRejectReason())
            .append("approvalLevel", getApprovalLevel())
            .append("approvalComment", getApprovalComment())
            .append("approverName", getApproverName())
            .append("remark", getRemark())
            .append("createBy", getCreateBy())
            .append("createTime", getCreateTime())
            .append("updateBy", getUpdateBy())
            .append("updateTime", getUpdateTime())
            .toString();
    }
}
