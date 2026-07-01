package com.ruoyi.system.service.impl;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.domain.DayOffRequest;
import com.ruoyi.system.domain.LeaveApplication;
import com.ruoyi.system.mapper.DayOffRequestMapper;
import com.ruoyi.system.mapper.LeaveApplicationMapper;
import com.ruoyi.system.service.IAttendanceParticipantService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * Keeps at least one attendance participant available in each department.
 */
@Service
public class DepartmentAttendanceGuard
{
    private static final int AM = 1;
    private static final int PM = 2;
    private static final Long ADMIN_DEPT_ID = 101L;
    private static final Long PROMO_DEPT_ID = 104L;
    private static final Long PROJECT_DEPT_ID = 200L;
    private static final List<Long> SHARED_ATTENDANCE_GUARD_DEPT_IDS =
        Collections.unmodifiableList(Arrays.asList(ADMIN_DEPT_ID, PROMO_DEPT_ID, PROJECT_DEPT_ID));

    @Autowired
    private IAttendanceParticipantService attendanceParticipantService;

    @Autowired
    private LeaveApplicationMapper leaveApplicationMapper;

    @Autowired
    private DayOffRequestMapper dayOffRequestMapper;

    public void validateLeaveAvailable(LeaveApplication leave, Long excludeLeaveId)
    {
        if (leave == null || leave.getDeptId() == null || leave.getEmployeeId() == null
            || leave.getStartTime() == null || leave.getEndTime() == null) {
            return;
        }
        validateAvailability(leave.getDeptId(), leave.getEmployeeId(),
            buildLeaveSegments(leave), excludeLeaveId, null);
    }

    public void validateDayOffAvailable(DayOffRequest request, Long excludeDayOffId)
    {
        if (request == null || request.getDeptId() == null || request.getEmployeeId() == null
            || request.getDayOffDate() == null) {
            return;
        }
        validateAvailability(request.getDeptId(), request.getEmployeeId(),
            buildDayOffSegments(request), null, excludeDayOffId);
    }

    private void validateAvailability(Long deptId, Long applicantId, Map<LocalDate, Set<Integer>> requestedSegments,
        Long excludeLeaveId, Long excludeDayOffId)
    {
        List<Long> guardDeptIds = getGuardDeptIds(deptId);
        Set<Long> participantIds = selectAttendanceParticipantIds(guardDeptIds);
        if (participantIds.isEmpty() || !participantIds.contains(applicantId)) {
            return;
        }

        List<LeaveApplication> approvedLeaves = selectApprovedLeaves(guardDeptIds, excludeLeaveId);
        List<DayOffRequest> approvedDayOffs = selectApprovedDayOffs(guardDeptIds, excludeDayOffId);

        for (Map.Entry<LocalDate, Set<Integer>> entry : requestedSegments.entrySet()) {
            LocalDate date = entry.getKey();
            for (Integer segment : entry.getValue()) {
                Set<Long> unavailable = new HashSet<>();
                collectLeaveUnavailable(approvedLeaves, date, segment, participantIds, unavailable);
                collectDayOffUnavailable(approvedDayOffs, date, segment, participantIds, unavailable);
                unavailable.add(applicantId);

                long available = participantIds.stream()
                    .filter(userId -> !unavailable.contains(userId))
                    .count();
                if (available < 1) {
                    throw new ServiceException("申请失败：" + guardScopeText(deptId) + "在 " + date + " " + segmentText(segment)
                        + " 至少需要保留1名正常出勤员工");
                }
            }
        }
    }

    private Set<Long> selectAttendanceParticipantIds(List<Long> deptIds)
    {
        Set<Long> participantIds = new HashSet<>();
        for (Long deptId : deptIds) {
            participantIds.addAll(attendanceParticipantService.selectAttendanceParticipantIds(deptId));
        }
        return participantIds;
    }

    private List<LeaveApplication> selectApprovedLeaves(List<Long> deptIds, Long excludeLeaveId)
    {
        List<LeaveApplication> list = new ArrayList<>();
        for (Long deptId : deptIds) {
            LeaveApplication query = new LeaveApplication();
            query.setDeptId(deptId);
            query.setStatus(1L);
            list.addAll(leaveApplicationMapper.selectLeaveApplicationList(query));
        }
        if (excludeLeaveId == null) {
            return list;
        }
        List<LeaveApplication> filtered = new ArrayList<>();
        for (LeaveApplication leave : list) {
            if (!excludeLeaveId.equals(leave.getId())) {
                filtered.add(leave);
            }
        }
        return filtered;
    }

    private List<DayOffRequest> selectApprovedDayOffs(List<Long> deptIds, Long excludeDayOffId)
    {
        List<DayOffRequest> list = new ArrayList<>();
        for (Long deptId : deptIds) {
            DayOffRequest query = new DayOffRequest();
            query.setDeptId(deptId);
            query.setStatus(1);
            list.addAll(dayOffRequestMapper.selectDayOffRequestList(query));
        }
        if (excludeDayOffId == null) {
            return list;
        }
        List<DayOffRequest> filtered = new ArrayList<>();
        for (DayOffRequest request : list) {
            if (!excludeDayOffId.equals(request.getId())) {
                filtered.add(request);
            }
        }
        return filtered;
    }

    private List<Long> getGuardDeptIds(Long deptId)
    {
        if (isSharedAttendanceGuardDept(deptId)) {
            return SHARED_ATTENDANCE_GUARD_DEPT_IDS;
        }
        return Collections.singletonList(deptId);
    }

    private boolean isSharedAttendanceGuardDept(Long deptId)
    {
        return SHARED_ATTENDANCE_GUARD_DEPT_IDS.contains(deptId);
    }

    private String guardScopeText(Long deptId)
    {
        if (isSharedAttendanceGuardDept(deptId)) {
            return "行政部、企宣部、项目部合计";
        }
        return "该部门";
    }

    private void collectLeaveUnavailable(List<LeaveApplication> leaves, LocalDate date, Integer segment, Set<Long> participants,
        Set<Long> unavailable)
    {
        for (LeaveApplication leave : leaves) {
            if (leave.getEmployeeId() == null || !participants.contains(leave.getEmployeeId())
                || leave.getStartTime() == null || leave.getEndTime() == null) {
                continue;
            }
            Set<Integer> segments = buildLeaveSegments(leave).get(date);
            if (segments != null && segments.contains(segment)) {
                unavailable.add(leave.getEmployeeId());
            }
        }
    }

    private void collectDayOffUnavailable(List<DayOffRequest> dayOffs, LocalDate date, Integer segment,
        Set<Long> participants, Set<Long> unavailable)
    {
        for (DayOffRequest request : dayOffs) {
            if (request.getEmployeeId() == null || !participants.contains(request.getEmployeeId())) {
                continue;
            }
            Set<Integer> segments = buildDayOffSegments(request).get(date);
            if (segments != null && segments.contains(segment)) {
                unavailable.add(request.getEmployeeId());
            }
        }
    }

    private Map<LocalDate, Set<Integer>> buildLeaveSegments(LeaveApplication leave)
    {
        Map<LocalDate, Set<Integer>> segments = new HashMap<>();
        if (leave == null || leave.getStartTime() == null || leave.getEndTime() == null) {
            return segments;
        }
        LocalDate start = toLocalDate(leave.getStartTime());
        LocalDate end = toLocalDate(leave.getEndTime());
        int sp = normalizePeriod(leave.getStartPeriod());
        int ep = normalizePeriod(leave.getEndPeriod());

        for (LocalDate date = start; !date.isAfter(end); date = date.plusDays(1)) {
            boolean isFirst = date.equals(start);
            boolean isLast = date.equals(end);
            if (isFirst && isLast) {
                addPeriodSegments(segments, date, sp);
                if (sp != ep) {
                    addPeriodSegments(segments, date, ep);
                }
            } else if (isFirst) {
                addPeriodSegments(segments, date, sp);
            } else if (isLast) {
                addPeriodSegments(segments, date, ep);
            } else {
                addSegment(segments, date, AM);
                addSegment(segments, date, PM);
            }
        }
        return segments;
    }

    private Map<LocalDate, Set<Integer>> buildDayOffSegments(DayOffRequest request)
    {
        Map<LocalDate, Set<Integer>> segments = new HashMap<>();
        if (request == null || request.getDayOffDate() == null) {
            return segments;
        }
        LocalDate start = toLocalDate(request.getDayOffDate());
        LocalDate end = toLocalDate(request.getDayOffEndDate() != null ? request.getDayOffEndDate() : request.getDayOffDate());
        int sp = request.getStartPeriod() != null ? request.getStartPeriod() : 3;
        int ep = request.getEndPeriod() != null ? request.getEndPeriod() : 3;

        for (LocalDate date = start; !date.isAfter(end); date = date.plusDays(1)) {
            boolean isFirst = date.equals(start);
            boolean isLast = date.equals(end);
            if (isFirst && isLast) {
                addPeriodSegments(segments, date, sp);
                if (sp != ep) {
                    addPeriodSegments(segments, date, ep);
                }
            } else if (isFirst) {
                addPeriodSegments(segments, date, sp);
            } else if (isLast) {
                addPeriodSegments(segments, date, ep);
            } else {
                addSegment(segments, date, AM);
                addSegment(segments, date, PM);
            }
        }
        return segments;
    }

    private int normalizePeriod(Integer period)
    {
        return Integer.valueOf(AM).equals(period) || Integer.valueOf(PM).equals(period) || Integer.valueOf(3).equals(period)
            ? period : 3;
    }

    private void addPeriodSegments(Map<LocalDate, Set<Integer>> segments, LocalDate date, int period)
    {
        if (period == AM) {
            addSegment(segments, date, AM);
        } else if (period == PM) {
            addSegment(segments, date, PM);
        } else {
            addSegment(segments, date, AM);
            addSegment(segments, date, PM);
        }
    }

    private void addSegment(Map<LocalDate, Set<Integer>> segments, LocalDate date, int segment)
    {
        segments.computeIfAbsent(date, key -> new HashSet<>()).add(segment);
    }

    private LocalDate toLocalDate(Date date)
    {
        return date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    private String segmentText(Integer segment)
    {
        if (Integer.valueOf(AM).equals(segment)) {
            return "上午";
        }
        if (Integer.valueOf(PM).equals(segment)) {
            return "下午";
        }
        return "当天";
    }
}
