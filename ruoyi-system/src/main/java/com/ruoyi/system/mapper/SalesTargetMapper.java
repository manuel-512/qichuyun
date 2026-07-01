package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.SalesTarget;

/**
 * 销售目标Mapper接口
 */
public interface SalesTargetMapper
{
    List<SalesTarget> selectSalesTargetList(SalesTarget salesTarget);

    SalesTarget selectSalesTargetById(Long targetId);

    int insertSalesTarget(SalesTarget salesTarget);

    int updateSalesTarget(SalesTarget salesTarget);

    int deleteSalesTargetById(Long targetId);
}
