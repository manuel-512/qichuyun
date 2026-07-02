package com.ruoyi.system.domain;

import java.math.BigDecimal;
import com.ruoyi.common.core.domain.BaseEntity;

public class SalesControlBuilding extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    private Long buildingId;
    private Long projectId;
    private String buildingCode;
    private String buildingName;
    private Integer buildingType;
    private BigDecimal totalArea;
    private Integer floors;
    private Integer hasBasement;
    private Integer hasPowerRoom;
    private Integer splittable;
    private Integer layoutX;
    private Integer layoutY;
    private Integer layoutW;
    private Integer layoutH;
    private String sourceCell;
    private String description;

    public Long getBuildingId() { return buildingId; }
    public void setBuildingId(Long buildingId) { this.buildingId = buildingId; }
    public Long getProjectId() { return projectId; }
    public void setProjectId(Long projectId) { this.projectId = projectId; }
    public String getBuildingCode() { return buildingCode; }
    public void setBuildingCode(String buildingCode) { this.buildingCode = buildingCode; }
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
    public Integer getLayoutX() { return layoutX; }
    public void setLayoutX(Integer layoutX) { this.layoutX = layoutX; }
    public Integer getLayoutY() { return layoutY; }
    public void setLayoutY(Integer layoutY) { this.layoutY = layoutY; }
    public Integer getLayoutW() { return layoutW; }
    public void setLayoutW(Integer layoutW) { this.layoutW = layoutW; }
    public Integer getLayoutH() { return layoutH; }
    public void setLayoutH(Integer layoutH) { this.layoutH = layoutH; }
    public String getSourceCell() { return sourceCell; }
    public void setSourceCell(String sourceCell) { this.sourceCell = sourceCell; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
