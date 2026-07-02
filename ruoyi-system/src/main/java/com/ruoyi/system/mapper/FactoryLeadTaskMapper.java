package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.FactoryLeadTask;

/**
 * 厂房获客任务Mapper接口
 */
public interface FactoryLeadTaskMapper
{
    public FactoryLeadTask selectFactoryLeadTaskById(Long id);

    public List<FactoryLeadTask> selectFactoryLeadTaskList(FactoryLeadTask task);

    public int insertFactoryLeadTask(FactoryLeadTask task);

    public int updateFactoryLeadTask(FactoryLeadTask task);
}
