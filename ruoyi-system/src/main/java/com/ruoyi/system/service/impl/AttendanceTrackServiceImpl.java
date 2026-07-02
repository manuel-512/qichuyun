package com.ruoyi.system.service.impl;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.List;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.AttendanceUtils;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.system.domain.AttendanceRecord;
import com.ruoyi.system.domain.AttendanceTrackPoint;
import com.ruoyi.system.domain.AttendanceTrackSession;
import com.ruoyi.system.mapper.AttendanceRecordMapper;
import com.ruoyi.system.mapper.AttendanceTrackPointMapper;
import com.ruoyi.system.mapper.AttendanceTrackSessionMapper;
import com.ruoyi.system.service.IAttendanceConfigService;
import com.ruoyi.system.service.IAttendanceTrackService;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AttendanceTrackServiceImpl implements IAttendanceTrackService
{
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Autowired
    private AttendanceTrackSessionMapper sessionMapper;

    @Autowired
    private AttendanceTrackPointMapper pointMapper;

    @Autowired
    private AttendanceRecordMapper attendanceRecordMapper;

    @Autowired
    private IAttendanceConfigService attendanceConfigService;

    @Override
    @Transactional
    public AttendanceTrackSession startTodaySession(AttendanceTrackSession request)
    {
        Long employeeId = requireEmployeeId(request);
        LocalDate today = LocalDate.now();
        String day = today.format(DateTimeFormatter.ISO_LOCAL_DATE);
        AttendanceTrackSession existing = sessionMapper.selectOpenSessionByEmployeeAndDate(employeeId, day);
        if (existing != null) {
            refreshSessionState(existing);
            return existing;
        }

        Date now = DateUtils.getNowDate();
        AttendanceTrackSession session = new AttendanceTrackSession();
        session.setEmployeeId(employeeId);
        session.setEmployeeName(StringUtils.left(request.getEmployeeName(), 64));
        session.setDeptId(request.getDeptId());
        session.setDeptName(StringUtils.left(request.getDeptName(), 64));
        session.setTrackDate(Date.from(today.atStartOfDay(ZoneId.systemDefault()).toInstant()));
        session.setSource(StringUtils.defaultIfBlank(StringUtils.left(request.getSource(), 32), "dingtalk_h5"));
        session.setStartTime(now);
        session.setLastHeartbeatTime(now);
        session.setExpectedEndTime(Date.from(today.atTime(getWorkEndTime()).atZone(ZoneId.systemDefault()).toInstant()));
        session.setHeartbeatTimeoutSeconds(heartbeatTimeoutSeconds());
        session.setPointCount(0);
        session.setProcessStatus("none");

        String stopReason = resolveStopReason(employeeId, today);
        if (stopReason != null) {
            session.setStatus(AttendanceTrackSession.STATUS_EXEMPT);
            session.setEndTime(now);
            session.setCloseReason(stopReason);
            session.setStartReason("exempt");
        } else if (!isTrackingWindow(LocalTime.now())) {
            session.setStatus(AttendanceTrackSession.STATUS_PAUSED);
            session.setStartReason("outside_tracking_window");
        } else {
            session.setStatus(AttendanceTrackSession.STATUS_TRACKING);
            session.setStartReason(StringUtils.defaultIfBlank(StringUtils.left(request.getStartReason(), 100), "manual_start"));
        }
        sessionMapper.insertAttendanceTrackSession(session);
        return session;
    }

    @Override
    @Transactional
    public AttendanceTrackSession heartbeat(Long sessionId, Long employeeId, AttendanceTrackPoint point)
    {
        AttendanceTrackSession session = requireOwnedSession(sessionId, employeeId);
        if (AttendanceTrackSession.STATUS_CLOSED.equals(session.getStatus())
            || AttendanceTrackSession.STATUS_EXEMPT.equals(session.getStatus())) {
            return session;
        }

        LocalDate trackDate = toLocalDate(session.getTrackDate());
        String stopReason = resolveStopReason(employeeId, trackDate);
        if (stopReason != null) {
            sessionMapper.closeSession(sessionId, AttendanceTrackSession.STATUS_CLOSED, stopReason);
            return sessionMapper.selectAttendanceTrackSessionById(sessionId);
        }

        String status = isTrackingWindow(LocalTime.now())
            ? AttendanceTrackSession.STATUS_TRACKING : AttendanceTrackSession.STATUS_PAUSED;
        if (point != null && point.getGpsLat() != null && point.getGpsLng() != null
            && AttendanceTrackSession.STATUS_TRACKING.equals(status)) {
            normalizePoint(point, session);
            pointMapper.insertAttendanceTrackPoint(point);
        }
        sessionMapper.updateHeartbeat(sessionId, status);
        return sessionMapper.selectAttendanceTrackSessionById(sessionId);
    }

    @Override
    public AttendanceTrackSession closeSession(Long sessionId, Long employeeId, String closeReason)
    {
        requireOwnedSession(sessionId, employeeId);
        sessionMapper.closeSession(sessionId, AttendanceTrackSession.STATUS_CLOSED,
            StringUtils.left(StringUtils.defaultIfBlank(closeReason, "manual_close"), 100));
        return sessionMapper.selectAttendanceTrackSessionById(sessionId);
    }

    @Override
    public int markInterruptedSessions()
    {
        return sessionMapper.markInterruptedSessions(heartbeatTimeoutSeconds(), "heartbeat_timeout");
    }

    @Override
    public int markProcessed(Long id, Long operatorId, String processStatus, String remark)
    {
        return sessionMapper.updateProcessStatus(id, StringUtils.left(StringUtils.defaultIfBlank(processStatus, "processed"), 32),
            operatorId, StringUtils.left(StringUtils.trimToEmpty(remark), 500));
    }

    @Override
    public AttendanceTrackSession selectAttendanceTrackSessionById(Long id)
    {
        return sessionMapper.selectAttendanceTrackSessionById(id);
    }

    @Override
    public List<AttendanceTrackSession> selectAttendanceTrackSessionList(AttendanceTrackSession query)
    {
        return sessionMapper.selectAttendanceTrackSessionList(query);
    }

    @Override
    public List<AttendanceTrackPoint> selectAttendanceTrackPointList(AttendanceTrackPoint query)
    {
        return pointMapper.selectAttendanceTrackPointList(query);
    }

    private void refreshSessionState(AttendanceTrackSession session)
    {
        LocalDate trackDate = toLocalDate(session.getTrackDate());
        String stopReason = resolveStopReason(session.getEmployeeId(), trackDate);
        if (stopReason != null) {
            sessionMapper.closeSession(session.getId(), AttendanceTrackSession.STATUS_CLOSED, stopReason);
        }
    }

    private Long requireEmployeeId(AttendanceTrackSession request)
    {
        if (request == null || request.getEmployeeId() == null) {
            throw new ServiceException("轨迹会话缺少员工信息");
        }
        return request.getEmployeeId();
    }

    private AttendanceTrackSession requireOwnedSession(Long sessionId, Long employeeId)
    {
        if (sessionId == null || employeeId == null) {
            throw new ServiceException("轨迹会话参数不完整");
        }
        AttendanceTrackSession session = sessionMapper.selectAttendanceTrackSessionById(sessionId);
        if (session == null || !employeeId.equals(session.getEmployeeId())) {
            throw new ServiceException("轨迹会话不存在或无权操作");
        }
        return session;
    }

    private void normalizePoint(AttendanceTrackPoint point, AttendanceTrackSession session)
    {
        point.setSessionId(session.getId());
        point.setEmployeeId(session.getEmployeeId());
        if (point.getRecordTime() == null) {
            point.setRecordTime(DateUtils.getNowDate());
        }
        point.setAddress(StringUtils.left(point.getAddress(), 500));
        point.setProvider(StringUtils.left(point.getProvider(), 40));
        point.setNetworkType(StringUtils.left(point.getNetworkType(), 32));
        point.setAppPlatform(StringUtils.left(point.getAppPlatform(), 32));
        point.setAppVersion(StringUtils.left(point.getAppVersion(), 50));
        point.setClientIp(StringUtils.left(point.getClientIp(), 64));
        point.setAbnormalFlags(StringUtils.left(point.getAbnormalFlags(), 500));
        if (StringUtils.isBlank(point.getPayload())) {
            try {
                point.setPayload(StringUtils.left(OBJECT_MAPPER.writeValueAsString(point), 4000));
            } catch (Exception ignored) {
                point.setPayload(null);
            }
        } else {
            point.setPayload(StringUtils.left(point.getPayload(), 4000));
        }
    }

    private String resolveStopReason(Long employeeId, LocalDate date)
    {
        if (employeeId == null || date == null) {
            return null;
        }
        String day = date.format(DateTimeFormatter.ISO_LOCAL_DATE);
        AttendanceRecord query = new AttendanceRecord();
        query.setEmployeeId(employeeId);
        query.setBeginClockTime(day);
        query.setEndClockTime(day);
        List<AttendanceRecord> records = attendanceRecordMapper.selectAttendanceRecordList(query);
        if (records == null || records.isEmpty()) {
            return null;
        }
        for (AttendanceRecord record : records) {
            if (record == null) {
                continue;
            }
            if (Long.valueOf(2L).equals(record.getClockType()) && Long.valueOf(0L).equals(record.getStatus())) {
                return "checkout";
            }
            if (Long.valueOf(5L).equals(record.getStatus())) {
                return "leave";
            }
            if (Long.valueOf(6L).equals(record.getStatus())) {
                return "day_off";
            }
        }
        return null;
    }

    private boolean isTrackingWindow(LocalTime time)
    {
        LocalTime now = AttendanceUtils.toMinute(time == null ? LocalTime.now() : time);
        LocalTime workStart = getWorkStartTime();
        LocalTime morningEnd = getConfigTime("am_end_time", "11:30:00");
        LocalTime afternoonStart = getConfigTime("pm_start_time", "13:30:00");
        LocalTime workEnd = getWorkEndTime();
        return (!now.isBefore(workStart) && !now.isAfter(morningEnd))
            || (!now.isBefore(afternoonStart) && !now.isAfter(workEnd));
    }

    private LocalTime getWorkStartTime()
    {
        int month = LocalDate.now().getMonthValue();
        String key = month >= 5 && month <= 9 ? "summer_work_start_time" : "winter_work_start_time";
        return getConfigTime(key, "09:00:00");
    }

    private LocalTime getWorkEndTime()
    {
        return getConfigTime("work_end_time", "17:30:00");
    }

    private LocalTime getConfigTime(String key, String fallback)
    {
        String timeStr = attendanceConfigService.getConfigValueByKey(key);
        if (StringUtils.isBlank(timeStr)) {
            timeStr = fallback;
        } else {
            timeStr = timeStr.trim().replaceAll("^\"|\"$", "");
        }
        if (timeStr.length() == 5) {
            timeStr = timeStr + ":00";
        }
        return LocalTime.parse(timeStr);
    }

    private int heartbeatTimeoutSeconds()
    {
        String value = attendanceConfigService.getConfigValueByKey("track_heartbeat_timeout_seconds");
        try {
            return StringUtils.isBlank(value) ? 300 : Math.max(60, Integer.parseInt(value.trim().replace("\"", "")));
        } catch (Exception e) {
            return 300;
        }
    }

    private LocalDate toLocalDate(Date date)
    {
        if (date == null) {
            return LocalDate.now();
        }
        return date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }
}
