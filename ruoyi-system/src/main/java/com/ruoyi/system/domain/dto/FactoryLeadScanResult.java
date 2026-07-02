package com.ruoyi.system.domain.dto;

import java.util.List;
import com.ruoyi.system.domain.FactoryLead;
import com.ruoyi.system.domain.FactoryLeadTask;

/**
 * 厂房获客筛选结果
 */
public class FactoryLeadScanResult
{
    private FactoryLeadTask task;
    private List<FactoryLead> rows;

    public FactoryLeadTask getTask() { return task; }
    public void setTask(FactoryLeadTask task) { this.task = task; }
    public List<FactoryLead> getRows() { return rows; }
    public void setRows(List<FactoryLead> rows) { this.rows = rows; }
}
