package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.AttendanceTrackPoint;

public interface AttendanceTrackPointMapper
{
    AttendanceTrackPoint selectAttendanceTrackPointById(Long id);

    List<AttendanceTrackPoint> selectAttendanceTrackPointList(AttendanceTrackPoint query);

    int insertAttendanceTrackPoint(AttendanceTrackPoint point);
}
