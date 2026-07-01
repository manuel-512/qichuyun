package com.ruoyi.system.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.system.mapper.BuildingInfoMapper;
import com.ruoyi.system.domain.BuildingInfo;
import com.ruoyi.system.domain.BuildingUnit;
import com.ruoyi.system.service.IBuildingInfoService;

/**
 * 楼栋信息Service业务层处理
 */
@Service
public class BuildingInfoServiceImpl implements IBuildingInfoService
{
    @Autowired
    private BuildingInfoMapper buildingInfoMapper;

    @Override
    public List<BuildingInfo> selectBuildingInfoList(BuildingInfo buildingInfo)
    {
        return buildingInfoMapper.selectBuildingInfoList(buildingInfo);
    }

    @Override
    public BuildingInfo selectBuildingInfoById(Long buildingId)
    {
        BuildingInfo info = buildingInfoMapper.selectBuildingInfoById(buildingId);
        if (info != null)
        {
            info.setUnits(buildingInfoMapper.selectUnitsByBuildingId(buildingId));
        }
        return info;
    }

    @Override
    public Map<String, Object> getBoardData()
    {
        // 查询所有楼栋
        List<BuildingInfo> buildings = buildingInfoMapper.selectBuildingInfoList(new BuildingInfo());
        for (BuildingInfo b : buildings)
        {
            b.setUnits(buildingInfoMapper.selectUnitsByBuildingId(b.getBuildingId()));
        }

        // 统计（仅厂房）
        BigDecimal totalArea = BigDecimal.ZERO;
        int soldCount = 0, rentedCount = 0, emptyCount = 0, govCount = 0, reservedCount = 0, totalUnits = 0;
        for (BuildingInfo b : buildings)
        {
            if (b.getBuildingType() != null && b.getBuildingType() == 0 && b.getTotalArea() != null)
            {
                totalArea = totalArea.add(b.getTotalArea());
            }
            if (b.getUnits() != null)
            {
                for (BuildingUnit u : b.getUnits())
                {
                    totalUnits++;
                    if (u.getStatus() == null) continue;
                    switch (u.getStatus())
                    {
                        case 0: emptyCount++; break;
                        case 1: soldCount++; break;
                        case 2: rentedCount++; break;
                        case 3: govCount++; break;
                        case 4: reservedCount++; break;
                    }
                }
            }
        }

        Map<String, Object> summary = new HashMap<>();
        summary.put("totalBuildings", buildings.size());
        summary.put("totalArea", totalArea);
        summary.put("totalUnits", totalUnits);
        summary.put("soldCount", soldCount);
        summary.put("rentedCount", rentedCount);
        summary.put("emptyCount", emptyCount);
        summary.put("govCount", govCount);
        summary.put("reservedCount", reservedCount);
        if (totalUnits > 0)
        {
            summary.put("soldRate", BigDecimal.valueOf(soldCount * 100.0 / totalUnits).setScale(1, RoundingMode.HALF_UP));
            summary.put("emptyRate", BigDecimal.valueOf(emptyCount * 100.0 / totalUnits).setScale(1, RoundingMode.HALF_UP));
        }

        Map<String, Object> result = new HashMap<>();
        result.put("summary", summary);
        result.put("buildings", buildings);
        return result;
    }

    @Override
    public int updateBuildingUnit(BuildingUnit buildingUnit)
    {
        return buildingInfoMapper.updateBuildingUnit(buildingUnit);
    }

    @Override
    public int updateBuildingInfo(BuildingInfo buildingInfo)
    {
        return buildingInfoMapper.updateBuildingInfo(buildingInfo);
    }
}
