package com.ruoyi.system.domain;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 考勤异常申诉对象 attendance_exception_appeal
 * 
 * @author 伊甸
 * @date 2026-02-20
 */
public class AttendanceExceptionAppeal extends BaseEntity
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

    /** 考勤记录ID（关联attendance_record.id） */
    @Excel(name = "考勤记录ID", readConverterExp = "关=联attendance_record.id")
    private Long attendanceRecordId;

    /** 申诉日期 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Excel(name = "申诉日期", width = 30, dateFormat = "yyyy-MM-dd")
    private Date appealDate;

    /** 异常类型（1迟到/2早退/3缺卡/4其他） */
    @Excel(name = "异常类型", readConverterExp = "1=迟到/2早退/3缺卡/4其他")
    private Long exceptionType;

    /** 申诉原因 */
    private String appealReason;

    /** 证明材料URL */
    private String proofFile;

    /** 审批人ID */
    @Excel(name = "审批人ID")
    private Long approverId;

    /** 审批意见 */
    private String approvalOpinion;

    /** 审批时间 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    @Excel(name = "审批时间", width = 30, dateFormat = "yyyy-MM-dd")
    private Date approvalTime;

    /** 审批状态（0待审批/1已通过/2已驳回/3已撤销） */
    @Excel(name = "审批状态", readConverterExp = "0=待审批/1已通过/2已驳回/3已撤销")
    private Long approvalStatus;

    /** 是否已处理（0否/1是，审批通过后更新考勤记录） */
    @Excel(name = "是否已处理", readConverterExp = "0=否/1是，审批通过后更新考勤记录")
    private Long isProcessed;

    /** 原始考勤状态（用于记录申诉前的状态） */
    private Long originalStatus;

    /** 新考勤状态（申诉通过后的状态） */
    private Long newStatus;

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

    public void setAttendanceRecordId(Long attendanceRecordId) 
    {
        this.attendanceRecordId = attendanceRecordId;
    }

    public Long getAttendanceRecordId() 
    {
        return attendanceRecordId;
    }

    public void setAppealDate(Date appealDate) 
    {
        this.appealDate = appealDate;
    }

    public Date getAppealDate() 
    {
        return appealDate;
    }

    public void setExceptionType(Long exceptionType) 
    {
        this.exceptionType = exceptionType;
    }

    public Long getExceptionType() 
    {
        return exceptionType;
    }

    public void setAppealReason(String appealReason) 
    {
        this.appealReason = appealReason;
    }

    public String getAppealReason() 
    {
        return appealReason;
    }

    public void setProofFile(String proofFile) 
    {
        this.proofFile = proofFile;
    }

    public String getProofFile() 
    {
        return proofFile;
    }

    public void setApproverId(Long approverId) 
    {
        this.approverId = approverId;
    }

    public Long getApproverId() 
    {
        return approverId;
    }

    public void setApprovalOpinion(String approvalOpinion) 
    {
        this.approvalOpinion = approvalOpinion;
    }

    public String getApprovalOpinion() 
    {
        return approvalOpinion;
    }

    public void setApprovalTime(Date approvalTime) 
    {
        this.approvalTime = approvalTime;
    }

    public Date getApprovalTime() 
    {
        return approvalTime;
    }

    public void setApprovalStatus(Long approvalStatus) 
    {
        this.approvalStatus = approvalStatus;
    }

    public Long getApprovalStatus() 
    {
        return approvalStatus;
    }

    public void setIsProcessed(Long isProcessed) 
    {
        this.isProcessed = isProcessed;
    }

    public Long getIsProcessed() 
    {
        return isProcessed;
    }

    public void setOriginalStatus(Long originalStatus) 
    {
        this.originalStatus = originalStatus;
    }

    public Long getOriginalStatus() 
    {
        return originalStatus;
    }

    public void setNewStatus(Long newStatus) 
    {
        this.newStatus = newStatus;
    }

    public Long getNewStatus() 
    {
        return newStatus;
    }

    @Override
    public String toString() {
        return new ToStringBuilder(this,ToStringStyle.MULTI_LINE_STYLE)
            .append("id", getId())
            .append("employeeId", getEmployeeId())
            .append("employeeName", getEmployeeName())
            .append("deptId", getDeptId())
            .append("deptName", getDeptName())
            .append("attendanceRecordId", getAttendanceRecordId())
            .append("appealDate", getAppealDate())
            .append("exceptionType", getExceptionType())
            .append("appealReason", getAppealReason())
            .append("proofFile", getProofFile())
            .append("approverId", getApproverId())
            .append("approvalOpinion", getApprovalOpinion())
            .append("approvalTime", getApprovalTime())
            .append("approvalStatus", getApprovalStatus())
            .append("isProcessed", getIsProcessed())
            .append("originalStatus", getOriginalStatus())
            .append("newStatus", getNewStatus())
            .append("remark", getRemark())
            .append("createBy", getCreateBy())
            .append("createTime", getCreateTime())
            .append("updateBy", getUpdateBy())
            .append("updateTime", getUpdateTime())
            .toString();
    }
}
