package com.ruoyi.system.domain;

import java.math.BigDecimal;
import java.util.List;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 楼栋信息对象 building_info
 */
public class BuildingInfo extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long buildingId;
    private String buildingName;
    private Integer buildingType;
    private BigDecimal totalArea;
    private Integer floors;
    private Integer hasBasement;
    private Integer hasPowerRoom;
    private Integer splittable;

    /** 子单元列表（看板用） */
    private List<BuildingUnit> units;

    public Long getBuildingId() { return buildingId; }
    public void setBuildingId(Long buildingId) { this.buildingId = buildingId; }
    public String getBuildingName() { return buildingName; }
    public void setBuildingName(String buildingName) { this.buildingName = buildingName; }
    public Integer getBuildingType() { return buildingType; }
    public void setBuildingType(Integer buildingType) { this.buildingType = buildingType; }
    public BigDecimal getTotalArea() { return totalArea; }
    public void setTotalArea(BigDecimal totalArea) { this.totalArea = totalArea; }
    public Integer getFloors() { return floors; }
    public void setFloors(Integer floors) { this.floors = floors; }
    public Integer getHasBasement() { return hasBasement; }
    public void setHasBasement(Integer hasBasement) { this.hasBasement = hasBasement; }
    public Integer getHasPowerRoom() { return hasPowerRoom; }
    public void setHasPowerRoom(Integer hasPowerRoom) { this.hasPowerRoom = hasPowerRoom; }
    public Integer getSplittable() { return splittable; }
    public void setSplittable(Integer splittable) { this.splittable = splittable; }
    public List<BuildingUnit> getUnits() { return units; }
    public void setUnits(List<BuildingUnit> units) { this.units = units; }
}
