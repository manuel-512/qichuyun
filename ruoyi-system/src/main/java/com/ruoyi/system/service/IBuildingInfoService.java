package com.ruoyi.system.service;

import java.util.List;
import java.util.Map;
import com.ruoyi.system.domain.BuildingInfo;
import com.ruoyi.system.domain.BuildingUnit;

/**
 * 楼栋信息Service接口
 */
public interface IBuildingInfoService
{
    public List<BuildingInfo> selectBuildingInfoList(BuildingInfo buildingInfo);

    public BuildingInfo selectBuildingInfoById(Long buildingId);

    public Map<String, Object> getBoardData();

    public int updateBuildingUnit(BuildingUnit buildingUnit);

    public int updateBuildingInfo(BuildingInfo buildingInfo);
}
