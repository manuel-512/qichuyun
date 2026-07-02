package com.ruoyi.system.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.AttendanceTrackSession;

public interface AttendanceTrackSessionMapper
{
    AttendanceTrackSession selectAttendanceTrackSessionById(Long id);

    AttendanceTrackSession selectOpenSessionByEmployeeAndDate(@Param("employeeId") Long employeeId,
                                                              @Param("trackDate") String trackDate);

    List<AttendanceTrackSession> selectAttendanceTrackSessionList(AttendanceTrackSession query);

    int insertAttendanceTrackSession(AttendanceTrackSession session);

    int updateAttendanceTrackSession(AttendanceTrackSession session);

    int updateHeartbeat(@Param("id") Long id, @Param("status") String status);

    int closeSession(@Param("id") Long id, @Param("status") String status, @Param("closeReason") String closeReason);

    int markInterruptedSessions(@Param("timeoutSeconds") int timeoutSeconds, @Param("interruptReason") String interruptReason);

    int updateProcessStatus(@Param("id") Long id,
                            @Param("processStatus") String processStatus,
                            @Param("processBy") Long processBy,
                            @Param("processRemark") String processRemark);
}
