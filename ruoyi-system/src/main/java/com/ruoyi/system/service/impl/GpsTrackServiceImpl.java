package com.ruoyi.system.service.impl;

import java.util.List;
import java.util.stream.Collectors;
import java.time.LocalTime;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import com.ruoyi.common.utils.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.system.mapper.GpsTrackMapper;
import com.ruoyi.system.domain.GpsTrack;
import com.ruoyi.system.service.IGpsTrackService;
import com.ruoyi.system.service.IAttendanceConfigService;

/**
 * GPS轨迹Service业务层处理
 *
 * @author 伊甸
 * @date 2026-02-27
 */
@Service
public class GpsTrackServiceImpl implements IGpsTrackService
{
    @Autowired
    private GpsTrackMapper gpsTrackMapper;

    @Autowired
    private IAttendanceConfigService attendanceConfigService;

    @Override
    public GpsTrack selectGpsTrackById(Long id)
    {
        return gpsTrackMapper.selectGpsTrackById(id);
    }

    @Override
    public List<GpsTrack> selectGpsTrackList(GpsTrack gpsTrack)
    {
        List<GpsTrack> list = gpsTrackMapper.selectGpsTrackList(gpsTrack);
        return filterWorkingHours(list);
    }

    /**
     * 过滤只保留工作时间段的GPS数据
     */
    private List<GpsTrack> filterWorkingHours(List<GpsTrack> list) {
        if (list == null || list.isEmpty()) return list;

        LocalTime workStart = getWorkStartTime();
        LocalTime workEnd = getWorkEndTime();
        LocalTime morningEnd = LocalTime.of(11, 30);
        LocalTime afternoonStart = LocalTime.of(13, 30);

        return list.stream().filter(track -> {
            if (track.getRecordTime() == null) return false;
            LocalTime time = track.getRecordTime().toInstant()
                .atZone(java.time.ZoneId.systemDefault()).toLocalTime();
            return (time.isAfter(workStart) && time.isBefore(morningEnd)) ||
                   (time.isAfter(afternoonStart) && time.isBefore(workEnd));
        }).collect(Collectors.toList());
    }

    private LocalTime getWorkStartTime() {
        int month = LocalDate.now().getMonthValue();
        boolean isSummer = month >= 5 && month <= 9;
        String configKey = isSummer ? "summer_work_start_time" : "winter_work_start_time";
        String timeStr = attendanceConfigService.getConfigValueByKey(configKey);
        if (timeStr != null) {
            timeStr = timeStr.replace("\"", "");
            return LocalTime.parse(timeStr);
        }
        return LocalTime.of(9, 0);
    }

    private LocalTime getWorkEndTime() {
        String timeStr = attendanceConfigService.getConfigValueByKey("work_end_time");
        if (timeStr != null) {
            timeStr = timeStr.replace("\"", "");
            return LocalTime.parse(timeStr);
        }
        return LocalTime.of(17, 30);
    }

    @Override
    public List<GpsTrack> selectLatestLocationPerEmployee(GpsTrack gpsTrack)
    {
        return gpsTrackMapper.selectLatestLocationPerEmployee(gpsTrack);
    }

    @Override
    public int insertGpsTrack(GpsTrack gpsTrack)
    {
        gpsTrack.setCreateTime(DateUtils.getNowDate());
        return gpsTrackMapper.insertGpsTrack(gpsTrack);
    }

    @Override
    public int batchInsertGpsTrack(List<GpsTrack> list)
    {
        return gpsTrackMapper.batchInsertGpsTrack(list);
    }

    @Override
    public int deleteGpsTrackByIds(Long[] ids)
    {
        return gpsTrackMapper.deleteGpsTrackByIds(ids);
    }
}
