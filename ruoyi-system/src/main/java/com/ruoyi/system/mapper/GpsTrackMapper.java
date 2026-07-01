package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.GpsTrack;

/**
 * GPS轨迹Mapper接口
 *
 * @author 伊甸
 * @date 2026-02-27
 */
public interface GpsTrackMapper
{
    /**
     * 查询GPS轨迹
     */
    public GpsTrack selectGpsTrackById(Long id);

    /**
     * 查询GPS轨迹列表（关联员工信息）
     */
    public List<GpsTrack> selectGpsTrackList(GpsTrack gpsTrack);

    /**
     * 查询每个员工的最新一条GPS记录（实时定位用）
     */
    public List<GpsTrack> selectLatestLocationPerEmployee(GpsTrack gpsTrack);

    /**
     * 新增GPS轨迹
     */
    public int insertGpsTrack(GpsTrack gpsTrack);

    /**
     * 批量新增GPS轨迹
     */
    public int batchInsertGpsTrack(List<GpsTrack> list);

    /**
     * 删除GPS轨迹
     */
    public int deleteGpsTrackById(Long id);

    /**
     * 批量删除GPS轨迹
     */
    public int deleteGpsTrackByIds(Long[] ids);
}
