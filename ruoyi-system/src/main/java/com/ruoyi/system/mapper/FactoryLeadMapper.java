package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.FactoryLead;

/**
 * 厂房获客企业线索Mapper接口
 */
public interface FactoryLeadMapper
{
    public FactoryLead selectFactoryLeadById(Long id);

    public List<FactoryLead> selectFactoryLeadList(FactoryLead lead);

    public int insertFactoryLead(FactoryLead lead);

    public int updateFactoryLead(FactoryLead lead);

    public int deleteFactoryLeadByIds(Long[] ids);
}
