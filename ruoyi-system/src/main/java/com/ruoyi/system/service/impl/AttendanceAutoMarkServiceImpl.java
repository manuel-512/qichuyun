package com.ruoyi.system.service.impl;

import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.utils.AttendanceUtils;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.system.domain.AttendanceRecord;
import com.ruoyi.system.domain.DayOffRequest;
import com.ruoyi.system.mapper.AttendanceConfigMapper;
import com.ruoyi.system.mapper.AttendanceRecordMapper;
import com.ruoyi.system.mapper.DayOffRequestMapper;
import com.ruoyi.system.mapper.LeaveApplicationMapper;
import com.ruoyi.system.mapper.SysUserMapper;
import com.ruoyi.system.service.IAttendanceAutoMarkService;
import com.ruoyi.system.service.IAttendanceParticipantService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;

/**
 * 考勤自动标记Service实现
 *
 * 每日定时执行，自动标记缺勤(status=4)和请假(status=5)记录
 * 排除：周末、法定节假日、已禁用/删除用户
 */
@Service
public class AttendanceAutoMarkServiceImpl implements IAttendanceAutoMarkService {

    private static final Logger log = LoggerFactory.getLogger(AttendanceAutoMarkServiceImpl.class);

    @Autowired
    private SysUserMapper userMapper;

    @Autowired
    private AttendanceRecordMapper attendanceRecordMapper;

    @Autowired
    private LeaveApplicationMapper leaveApplicationMapper;

    @Autowired
    private DayOffRequestMapper dayOffRequestMapper;

    @Autowired
    private AttendanceConfigMapper attendanceConfigMapper;

    @Autowired
    private IAttendanceParticipantService attendanceParticipantService;

    @Override
    public void markAbsence() {
        Date today = DateUtils.getNowDate();
        String dateStr = DateUtils.parseDateToStr("yyyy-MM-dd", today);
        LocalDate localDate = today.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();

        // 查询所有正常状态的用户（排除已禁用和已删除）
        SysUser queryUser = new SysUser();
        queryUser.setStatus("0"); // 只查正常状态用户
        List<SysUser> users = userMapper.selectUserList(queryUser);

        int absentCount = 0;
        int leaveCount = 0;

        for (SysUser user : users) {
            // 跳过管理员（userId=1）和总经理（userId=2，无需打卡）
            if (shouldSkipAutoMark(user)) {
                continue;
            }

            // 4. 检查今天的打卡记录
            AttendanceRecord query = new AttendanceRecord();
            query.setEmployeeId(user.getUserId());
            query.setBeginClockTime(dateStr);
            query.setEndClockTime(dateStr);
            List<AttendanceRecord> records = attendanceRecordMapper.selectAttendanceRecordList(query);

            boolean hasClockIn = records.stream().anyMatch(r -> r.getClockType() == 1L);
            boolean hasClockOut = records.stream().anyMatch(r -> r.getClockType() == 2L);

            // 5. 检查是否有已审批通过的请假
            int approvedLeave = leaveApplicationMapper.countApprovedLeaveByEmployeeAndDate(
                    user.getUserId(), dateStr);

            if (approvedLeave > 0) {
                // 有请假记录，生成请假考勤记录(status=5)，已有打卡则跳过
                if (!hasClockIn) {
                    createLeaveRecord(user, 1L, today);
                }
                if (!hasClockOut) {
                    createLeaveRecord(user, 2L, today);
                }
                leaveCount++;
                continue;
            }

            // 6. 未打卡的标记为缺勤(status=4)
            boolean hasMorningDayOff = hasApprovedDayOffForClockType(user.getUserId(), today, 1L);
            boolean hasEveningDayOff = hasApprovedDayOffForClockType(user.getUserId(), today, 2L);
            if (hasMorningDayOff && !hasClockIn) {
                createDayOffRecord(user, 1L, today);
                leaveCount++;
            }
            if (hasEveningDayOff && !hasClockOut) {
                createDayOffRecord(user, 2L, today);
                leaveCount++;
            }

            if (!hasClockIn && !hasMorningDayOff) {
                createAbsenceRecord(user, 1L, today);
                absentCount++;
            }
            if (!hasClockOut && !hasEveningDayOff) {
                createAbsenceRecord(user, 2L, today);
                absentCount++;
            }
        }

        log.info("[考勤自动标记] {} 执行完成，标记缺勤{}条，标记请假{}人", dateStr, absentCount, leaveCount);
    }

    @Override
    public void markMorningAbsence() {
        Date today = DateUtils.getNowDate();
        String dateStr = DateUtils.parseDateToStr("yyyy-MM-dd", today);
        LocalDate localDate = today.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        LocalTime now = AttendanceUtils.toMinute(LocalTime.now());

        // 读取当前季节的上班时间
        int month = localDate.getMonthValue();
        String startTimeStr = (month >= 5 && month <= 9)
                ? attendanceConfigMapper.selectConfigValueByKey("summer_work_start_time")
                : attendanceConfigMapper.selectConfigValueByKey("winter_work_start_time");
        if (startTimeStr != null) {
            startTimeStr = startTimeStr.trim().replaceAll("^\"|\"$", "");
        }
        LocalTime startTime = LocalTime.parse(startTimeStr.length() == 5 ? startTimeStr + ":00" : startTimeStr);
        LocalTime deadline = startTime.plusMinutes(30);

        // 安全校验：当前时间必须已过截止时间
        if (!now.isAfter(deadline)) {
            log.info("[上班缺勤标记] 当前时间{}未过截止时间{}，跳过", now, deadline);
            return;
        }

        log.info("[上班缺勤标记] {} 开始执行，上班时间{}，截止时间{}", dateStr, startTime, deadline);
        doMarkAbsence(dateStr, today, 1L);
    }

    @Override
    public void markEveningAbsence() {
        Date today = DateUtils.getNowDate();
        String dateStr = DateUtils.parseDateToStr("yyyy-MM-dd", today);
        LocalTime now = AttendanceUtils.toMinute(LocalTime.now());

        // 读取下班时间
        String endTimeStr = attendanceConfigMapper.selectConfigValueByKey("work_end_time");
        if (endTimeStr != null) {
            endTimeStr = endTimeStr.trim().replaceAll("^\"|\"$", "");
        }
        LocalTime endTime = LocalTime.parse(endTimeStr.length() == 5 ? endTimeStr + ":00" : endTimeStr);
        LocalTime deadline = resolveEveningAbsenceDeadline(endTime);

        if (!now.isAfter(deadline)) {
            log.info("[下班缺勤标记] 当前时间{}未过截止时间{}，跳过", now, deadline);
            return;
        }

        log.info("[下班缺勤标记] {} 开始执行，下班时间{}，截止时间{}", dateStr, endTime, deadline);
        doMarkAbsence(dateStr, today, 2L);
    }

    /**
     * 按打卡类型标记缺勤/请假
     * @param dateStr 日期字符串
     * @param today   当天Date
     * @param clockType 1=上班 2=下班
     */
    private LocalTime resolveEveningAbsenceDeadline(LocalTime workEndTime) {
        String clockOutEndTimeStr = attendanceConfigMapper.selectConfigValueByKey("clock_out_end_time");
        if (clockOutEndTimeStr == null || clockOutEndTimeStr.trim().isEmpty()) {
            return workEndTime.plusMinutes(30);
        }
        clockOutEndTimeStr = clockOutEndTimeStr.trim().replaceAll("^\"|\"$", "");
        if (clockOutEndTimeStr.length() == 5) {
            clockOutEndTimeStr = clockOutEndTimeStr + ":00";
        }
        return LocalTime.parse(clockOutEndTimeStr);
    }

    private void doMarkAbsence(String dateStr, Date today, Long clockType) {
        SysUser queryUser = new SysUser();
        queryUser.setStatus("0");
        List<SysUser> users = userMapper.selectUserList(queryUser);

        int absentCount = 0;
        int leaveCount = 0;
        String typeName = clockType == 1L ? "上班" : "下班";

        for (SysUser user : users) {
            if (shouldSkipAutoMark(user)) {
                continue;
            }

            // 检查是否已有该类型的打卡记录
            AttendanceRecord query = new AttendanceRecord();
            query.setEmployeeId(user.getUserId());
            query.setClockType(clockType);
            List<AttendanceRecord> records = attendanceRecordMapper.selectTodayRecordsByType(query);

            // 检查请假
            int approvedLeave = leaveApplicationMapper.countApprovedLeaveByEmployeeAndDate(
                    user.getUserId(), dateStr);
            if (approvedLeave > 0) {
                if (records.isEmpty()) {
                    createLeaveRecord(user, clockType, today);
                }
                leaveCount++;
                continue;
            }

            // 检查调休：已有调休记录则跳过
            if (hasApprovedDayOffForClockType(user.getUserId(), today, clockType)) {
                if (records.isEmpty()) {
                    createDayOffRecord(user, clockType, today);
                }
                leaveCount++;
                continue;
            }

            if (records.isEmpty()) {
                createAbsenceRecord(user, clockType, today);
                absentCount++;
            }
        }

        log.info("[{}缺勤标记] {} 完成，缺勤{}条，请假{}人", typeName, dateStr, absentCount, leaveCount);
    }

    /**
     * 创建缺勤记录 status=4
     */
    private boolean hasApprovedDayOffForClockType(Long employeeId, Date date, Long clockType) {
        List<DayOffRequest> dayOffs = dayOffRequestMapper.selectApprovedDayOffByEmployeeAndRange(
            employeeId, date, date, null);
        if (dayOffs == null || dayOffs.isEmpty()) {
            return false;
        }
        LocalDate target = date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        for (DayOffRequest dayOff : dayOffs) {
            if (!Long.valueOf(1L).equals(dayOff.getStatus()) || dayOff.getDayOffDate() == null) {
                continue;
            }
            LocalDate start = dayOff.getDayOffDate().toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
            LocalDate end = (dayOff.getDayOffEndDate() != null ? dayOff.getDayOffEndDate() : dayOff.getDayOffDate())
                .toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
            if (target.isBefore(start) || target.isAfter(end)) {
                continue;
            }
            int sp = dayOff.getStartPeriod() != null ? dayOff.getStartPeriod() : 3;
            int ep = dayOff.getEndPeriod() != null ? dayOff.getEndPeriod() : sp;
            if (dayOffCoversClockType(target, start, end, sp, ep, clockType)) {
                return true;
            }
        }
        return false;
    }

    private boolean dayOffCoversClockType(LocalDate target, LocalDate start, LocalDate end,
        int sp, int ep, Long clockType) {
        boolean isFirst = target.equals(start);
        boolean isLast = target.equals(end);
        if (isFirst && isLast) {
            return periodCoversClockType(sp, clockType) || periodCoversClockType(ep, clockType);
        }
        if (isFirst) {
            return periodCoversClockType(sp, clockType);
        }
        if (isLast) {
            return periodCoversClockType(ep, clockType);
        }
        return true;
    }

    private boolean periodCoversClockType(int period, Long clockType) {
        return period == 3
            || (period == 1 && Long.valueOf(1L).equals(clockType))
            || (period == 2 && Long.valueOf(2L).equals(clockType));
    }

    private boolean shouldSkipAutoMark(SysUser user) {
        return user == null
            || Long.valueOf(1L).equals(user.getUserId())
            || !attendanceParticipantService.isAttendanceParticipant(user.getUserId());
    }

    private void createAbsenceRecord(SysUser user, Long clockType, Date clockTime) {
        AttendanceRecord record = new AttendanceRecord();
        record.setEmployeeId(user.getUserId());
        record.setEmployeeName(user.getNickName());
        if (user.getDept() != null) {
            record.setDeptId(user.getDept().getDeptId());
            record.setDeptName(user.getDept().getDeptName());
        }
        record.setClockType(clockType);
        record.setClockTime(clockTime);
        record.setAttendanceType(3L); // 系统自动标记
        record.setStatus(4L);         // 缺勤
        record.setIsFieldWork(0L);
        record.setCreateTime(new Date());
        attendanceRecordMapper.insertAttendanceRecord(record);
    }

    /**
     * 创建调休记录 status=6
     */
    private void createDayOffRecord(SysUser user, Long clockType, Date clockTime) {
        AttendanceRecord record = new AttendanceRecord();
        record.setEmployeeId(user.getUserId());
        record.setEmployeeName(user.getNickName());
        if (user.getDept() != null) {
            record.setDeptId(user.getDept().getDeptId());
            record.setDeptName(user.getDept().getDeptName());
        }
        record.setClockType(clockType);
        record.setClockTime(clockTime);
        record.setAttendanceType(3L);
        record.setStatus(6L);
        record.setIsFieldWork(0L);
        record.setCreateTime(new Date());
        attendanceRecordMapper.insertAttendanceRecord(record);
    }

    /**
     * 创建请假记录 status=5
     */
    private void createLeaveRecord(SysUser user, Long clockType, Date clockTime) {
        AttendanceRecord record = new AttendanceRecord();
        record.setEmployeeId(user.getUserId());
        record.setEmployeeName(user.getNickName());
        if (user.getDept() != null) {
            record.setDeptId(user.getDept().getDeptId());
            record.setDeptName(user.getDept().getDeptName());
        }
        record.setClockType(clockType);
        record.setClockTime(clockTime);
        record.setAttendanceType(3L); // 系统自动标记
        record.setStatus(5L);         // 请假
        record.setIsFieldWork(0L);
        record.setCreateTime(new Date());
        attendanceRecordMapper.insertAttendanceRecord(record);
    }
}

