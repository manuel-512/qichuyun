package com.ruoyi.system.domain.dto;

import java.util.List;

/**
 * 月报编辑请求
 */
public class MonthlyReportEditRequest
{
    private Long employeeId;
    private String date;
    private List<MonthlyReportSegmentEditDTO> segments;

    public Long getEmployeeId()
    {
        return employeeId;
    }

    public void setEmployeeId(Long employeeId)
    {
        this.employeeId = employeeId;
    }

    public String getDate()
    {
        return date;
    }

    public void setDate(String date)
    {
        this.date = date;
    }

    public List<MonthlyReportSegmentEditDTO> getSegments()
    {
        return segments;
    }

    public void setSegments(List<MonthlyReportSegmentEditDTO> segments)
    {
        this.segments = segments;
    }
}
