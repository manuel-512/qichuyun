package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.system.domain.AttendanceTrackPoint;
import com.ruoyi.system.domain.AttendanceTrackSession;

public interface IAttendanceTrackService
{
    AttendanceTrackSession startTodaySession(AttendanceTrackSession request);

    AttendanceTrackSession heartbeat(Long sessionId, Long employeeId, AttendanceTrackPoint point);

    AttendanceTrackSession closeSession(Long sessionId, Long employeeId, String closeReason);

    int markInterruptedSessions();

    int markProcessed(Long id, Long operatorId, String processStatus, String remark);

    AttendanceTrackSession selectAttendanceTrackSessionById(Long id);

    List<AttendanceTrackSession> selectAttendanceTrackSessionList(AttendanceTrackSession query);

    List<AttendanceTrackPoint> selectAttendanceTrackPointList(AttendanceTrackPoint query);
}
