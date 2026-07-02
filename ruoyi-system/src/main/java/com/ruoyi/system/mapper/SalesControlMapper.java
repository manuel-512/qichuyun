package com.ruoyi.system.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.BuildingInfo;
import com.ruoyi.system.domain.BuildingUnit;
import com.ruoyi.system.domain.SalesControlBuilding;
import com.ruoyi.system.domain.SalesControlChangeLog;
import com.ruoyi.system.domain.SalesControlImportBatch;
import com.ruoyi.system.domain.SalesControlImportIssue;
import com.ruoyi.system.domain.SalesControlSpace;

public interface SalesControlMapper
{
    Long selectActiveProjectId();

    int insertDefaultProject(@Param("projectName") String projectName);

    int deleteBuildingsByProjectId(Long projectId);

    int deleteSpacesByProjectId(Long projectId);

    int insertBuilding(SalesControlBuilding building);

    int insertSpace(SalesControlSpace space);

    int updateBuilding(SalesControlBuilding building);

    int updateSpace(SalesControlSpace space);

    SalesControlBuilding selectBuildingById(@Param("buildingId") Long buildingId);

    SalesControlSpace selectSpaceById(@Param("spaceId") Long spaceId);

    SalesControlBuilding selectBuildingByCode(@Param("projectId") Long projectId, @Param("buildingCode") String buildingCode);

    SalesControlSpace selectSpaceByNaturalKey(@Param("projectId") Long projectId,
                                              @Param("buildingId") Long buildingId,
                                              @Param("unitName") String unitName);

    SalesControlSpace selectSpaceByRoomAliases(@Param("projectId") Long projectId,
                                               @Param("buildingId") Long buildingId,
                                               @Param("fullRoom") String fullRoom,
                                               @Param("shortRoom") String shortRoom);

    int insertImportBatch(SalesControlImportBatch batch);

    SalesControlImportBatch selectLatestCommittedImportBatchWithSnapshot(@Param("projectId") Long projectId);

    int insertImportIssue(SalesControlImportIssue issue);

    int insertChangeLog(SalesControlChangeLog changeLog);

    List<SalesControlChangeLog> selectChangeLogList(SalesControlChangeLog changeLog);

    List<SalesControlImportBatch> selectImportBatchList(SalesControlImportBatch batch);

    List<SalesControlBuilding> selectBuildingsByProjectId(Long projectId);

    List<SalesControlSpace> selectSpacesByProjectId(Long projectId);

    List<Map<String, Object>> selectStatusSummary(Long projectId);

    List<BuildingInfo> selectLegacyBuildings();

    List<BuildingUnit> selectLegacyUnitsByBuildingId(Long buildingId);
}
