package com.ruoyi.system.domain.dto;

import java.util.List;

/**
 * 月报单日详情
 */
public class MonthlyReportDayDetailDTO
{
    private Long employeeId;
    private String employeeName;
    private String deptName;
    private String date;
    private List<MonthlyReportDaySegmentDTO> segments;
    private List<MonthlyReportAuditDTO> audits;

    public Long getEmployeeId()
    {
        return employeeId;
    }

    public void setEmployeeId(Long employeeId)
    {
        this.employeeId = employeeId;
    }

    public String getEmployeeName()
    {
        return employeeName;
    }

    public void setEmployeeName(String employeeName)
    {
        this.employeeName = employeeName;
    }

    public String getDeptName()
    {
        return deptName;
    }

    public void setDeptName(String deptName)
    {
        this.deptName = deptName;
    }

    public String getDate()
    {
        return date;
    }

    public void setDate(String date)
    {
        this.date = date;
    }

    public List<MonthlyReportDaySegmentDTO> getSegments()
    {
        return segments;
    }

    public void setSegments(List<MonthlyReportDaySegmentDTO> segments)
    {
        this.segments = segments;
    }

    public List<MonthlyReportAuditDTO> getAudits()
    {
        return audits;
    }

    public void setAudits(List<MonthlyReportAuditDTO> audits)
    {
        this.audits = audits;
    }
}
