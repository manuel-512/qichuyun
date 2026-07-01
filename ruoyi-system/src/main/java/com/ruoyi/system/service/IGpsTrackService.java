package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.system.domain.GpsTrack;

/**
 * GPS轨迹Service接口
 *
 * @author 伊甸
 * @date 2026-02-27
 */
public interface IGpsTrackService
{
    /**
     * 查询GPS轨迹
     */
    public GpsTrack selectGpsTrackById(Long id);

    /**
     * 查询GPS轨迹列表（用于轨迹回放）
     */
    public List<GpsTrack> selectGpsTrackList(GpsTrack gpsTrack);

    /**
     * 查询每个员工的最新位置（用于实时定位）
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
    public int deleteGpsTrackByIds(Long[] ids);
}
