package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.BuildingInfo;
import com.ruoyi.system.domain.BuildingUnit;

/**
 * 楼栋信息Mapper接口
 */
public interface BuildingInfoMapper
{
    public List<BuildingInfo> selectBuildingInfoList(BuildingInfo buildingInfo);

    public BuildingInfo selectBuildingInfoById(Long buildingId);

    public List<BuildingUnit> selectUnitsByBuildingId(Long buildingId);

    public int updateBuildingUnit(BuildingUnit buildingUnit);

    public int updateBuildingInfo(BuildingInfo buildingInfo);
}
