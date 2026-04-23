package com.ruoyi.system.service.impl;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;
import com.ruoyi.common.utils.AttendanceUtils;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.domain.CompanyLocation;
import com.ruoyi.system.domain.DayOffAdjustment;
import com.ruoyi.system.domain.LeaveApplication;
import com.ruoyi.system.mapper.AttendanceConfigMapper;
import com.ruoyi.system.mapper.CompanyLocationMapper;
import com.ruoyi.system.mapper.DayOffAdjustmentMapper;
import com.ruoyi.system.mapper.LeaveApplicationMapper;
import com.ruoyi.system.service.IAnnualLeaveQuotaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.system.mapper.AttendanceRecordMapper;
import com.ruoyi.system.domain.AttendanceRecord;
import com.ruoyi.system.service.IAttendanceRecordService;

/**
 * 鑰冨嫟璁板綍Service涓氬姟灞傚鐞?
 *
 * @author 浼婄敻
 * @date 2026-02-20
 */
@Service
public class AttendanceRecordServiceImpl implements IAttendanceRecordService {
    @Autowired
    private AttendanceRecordMapper attendanceRecordMapper;

    @Autowired
    private AttendanceConfigMapper attendanceConfigMapper;

    @Autowired
    private CompanyLocationMapper companyLocationMapper;

    @Autowired
    private DayOffAdjustmentMapper dayOffAdjustmentMapper;

    @Autowired
    private LeaveApplicationMapper leaveApplicationMapper;

    @Autowired
    private IAnnualLeaveQuotaService annualLeaveQuotaService;


    /**
     * 鏌ヨ鑰冨嫟璁板綍
     * 
     * @param id 鑰冨嫟璁板綍涓婚敭
     * @return 鑰冨嫟璁板綍
     */
    @Override
    public AttendanceRecord selectAttendanceRecordById(Long id) {
        return attendanceRecordMapper.selectAttendanceRecordById(id);
    }

    /**
     * 鏌ヨ鑰冨嫟璁板綍鍒楄〃
     * 
     * @param attendanceRecord 鑰冨嫟璁板綍
     * @return 鑰冨嫟璁板綍
     */
    @Override
    public List<AttendanceRecord> selectAttendanceRecordList(AttendanceRecord attendanceRecord) {
        return attendanceRecordMapper.selectAttendanceRecordList(attendanceRecord);
    }

    /**
     * 鏂板鑰冨嫟璁板綍
     * 
     * @param attendanceRecord 鑰冨嫟璁板綍
     * @return 缁撴灉
     */
    @Override
    public int insertAttendanceRecord(AttendanceRecord attendanceRecord) {
        attendanceRecord.setCreateTime(DateUtils.getNowDate());
        return attendanceRecordMapper.insertAttendanceRecord(attendanceRecord);
    }

    /**
     * 淇敼鑰冨嫟璁板綍
     * 
     * @param attendanceRecord 鑰冨嫟璁板綍
     * @return 缁撴灉
     */
    @Override
    public int updateAttendanceRecord(AttendanceRecord attendanceRecord) {
        attendanceRecord.setUpdateTime(DateUtils.getNowDate());
        return attendanceRecordMapper.updateAttendanceRecord(attendanceRecord);
    }

    /**
     * 鎵归噺鍒犻櫎鑰冨嫟璁板綍
     * 
     * @param ids 闇€瑕佸垹闄ょ殑鑰冨嫟璁板綍涓婚敭
     * @return 缁撴灉
     */
    @Override
    public int deleteAttendanceRecordByIds(Long[] ids) {
        return attendanceRecordMapper.deleteAttendanceRecordByIds(ids);
    }

    /**
     * 鍒犻櫎鑰冨嫟璁板綍淇℃伅
     *
     * @param id 鑰冨嫟璁板綍涓婚敭
     * @return 缁撴灉
     */
    @Override
    public int deleteAttendanceRecordById(Long id) {
        return attendanceRecordMapper.deleteAttendanceRecordById(id);
    }

    /**
     * 鍛樺伐鎵撳崱
     *
     * @param attendanceRecord 鎵撳崱淇℃伅
     * @return 缁撴灉
     */
    @Override
    public int clockIn(AttendanceRecord attendanceRecord) {
        // Use provided clock time in tests, otherwise use current time.
        Date now = attendanceRecord.getClockTime() != null ? attendanceRecord.getClockTime() : DateUtils.getNowDate();
        attendanceRecord.setClockTime(now);
        if (attendanceRecord.getCreateTime() == null) {
            attendanceRecord.setCreateTime(now);
        }

        LocalTime clockTime = now.toInstant().atZone(ZoneId.systemDefault()).toLocalTime();
        LocalDate clockDate = now.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();

        // 1. GPS validation when not field work.
        boolean isFieldWork = Long.valueOf(2L).equals(attendanceRecord.getAttendanceType())
                || Long.valueOf(1L).equals(attendanceRecord.getIsFieldWork());
        if (!isFieldWork && attendanceRecord.getGpsLat() != null && attendanceRecord.getGpsLng() != null) {
            CompanyLocation companyLocation = companyLocationMapper.selectActiveLocation();
            if (companyLocation != null) {
                double distance = calculateDistance(
                        attendanceRecord.getGpsLat().doubleValue(),
                        attendanceRecord.getGpsLng().doubleValue(),
                        companyLocation.getGpsLat().doubleValue(),
                        companyLocation.getGpsLng().doubleValue());
                if (distance > companyLocation.getCheckRadius()) {
                    throw new ServiceException("不在打卡范围内，请到公司附近打卡");
                }
            }
        }

        // 2. Read time configs.
        String workStartTime;
        int month = clockDate.getMonthValue();
        if (month >= 5 && month <= 9) {
            workStartTime = attendanceConfigMapper.selectConfigValueByKey("summer_work_start_time");
        } else {
            workStartTime = attendanceConfigMapper.selectConfigValueByKey("winter_work_start_time");
        }
        String workEndTime = attendanceConfigMapper.selectConfigValueByKey("work_end_time");
        String afternoonStartTime = attendanceConfigMapper.selectConfigValueByKey("pm_start_time");
        String afternoonCheckinStart = attendanceConfigMapper.selectConfigValueByKey("pm_checkin_earliest");
        String afternoonCheckinEnd = attendanceConfigMapper.selectConfigValueByKey("pm_checkin_latest");

        workStartTime = normalizeTime(workStartTime, "09:00:00");
        workEndTime = normalizeTime(workEndTime, "17:30:00");
        afternoonStartTime = normalizeTime(afternoonStartTime, "13:30:00");
        afternoonCheckinStart = normalizeTime(afternoonCheckinStart, "13:00:00");
        afternoonCheckinEnd = normalizeTime(afternoonCheckinEnd, "14:00:00");

        LocalTime startTime = LocalTime.parse(workStartTime);
        LocalTime endTime = LocalTime.parse(workEndTime);
        LocalTime afternoonStart = LocalTime.parse(afternoonStartTime);
        LocalTime afternoonCheckinStartTime = LocalTime.parse(afternoonCheckinStart);
        LocalTime afternoonCheckinEndTime = LocalTime.parse(afternoonCheckinEnd);

        LocalTime morningWindowStart = startTime.minusMinutes(30);
        LocalTime morningWindowEnd = startTime.plusMinutes(30);
        LocalTime eveningWindowStart = endTime.minusMinutes(30);
        LocalTime eveningWindowEnd = endTime.plusMinutes(30);

        Long clockType;
        boolean isAfternoonCheckIn = false;
        if (isWithin(clockTime, morningWindowStart, morningWindowEnd)) {
            clockType = 1L;
        } else if (isWithin(clockTime, afternoonCheckinStartTime, afternoonCheckinEndTime)) {
            clockType = 1L;
            isAfternoonCheckIn = true;
        } else if (isWithin(clockTime, eveningWindowStart, eveningWindowEnd)) {
            clockType = 2L;
        } else {
            throw new ServiceException("不在打卡时间范围内（上班 " + morningWindowStart + "-" + morningWindowEnd
                + "，下午上班 " + afternoonCheckinStartTime + "-" + afternoonCheckinEndTime
                + "，下班 " + eveningWindowStart + "-" + eveningWindowEnd + "），无法打卡");
        }

        String clockDateStr = DateUtils.parseDateToStr("yyyy-MM-dd", now);
        AttendanceRecord existing = attendanceRecordMapper.selectRecordByEmployeeDateAndClockType(
            attendanceRecord.getEmployeeId(), clockType, clockDateStr);
        boolean canOverrideMorningAbsenceWithAfternoonCheckIn = existing != null
            && Long.valueOf(1L).equals(clockType)
            && isAfternoonCheckIn
            && isAbsenceRecord(existing);
        if (existing != null && !isOffRecord(existing) && !canOverrideMorningAbsenceWithAfternoonCheckIn) {
            String clockTypeName = clockType == 1L ? "上班" : "下班";
            throw new ServiceException("今天已经" + clockTypeName + "打卡，请勿重复打卡");
        }
        attendanceRecord.setClockType(clockType);
        if (isAfternoonCheckIn) {
            attendanceRecord.setIsHalfDay(1);
        }

        if (attendanceRecord.getAttendanceType() == null) {
            attendanceRecord.setAttendanceType(isFieldWork ? 2L : 1L);
        }

        String lateGraceStr = attendanceConfigMapper.selectConfigValueByKey("late_grace_minutes");
        String earlyGraceStr = attendanceConfigMapper.selectConfigValueByKey("early_grace_minutes");

        int lateGrace = lateGraceStr != null ? Integer.parseInt(lateGraceStr) : 0;
        int earlyGrace = earlyGraceStr != null ? Integer.parseInt(earlyGraceStr) : 0;

        if (clockType == 1L) {
            String compareStart = isAfternoonCheckIn ? afternoonStartTime : workStartTime;
            if (AttendanceUtils.isLate(clockTime, compareStart, lateGrace)) {
                attendanceRecord.setStatus(1L);
            } else {
                attendanceRecord.setStatus(0L);
            }
        } else {
            if (AttendanceUtils.isEarlyLeave(clockTime, workEndTime, earlyGrace)) {
                attendanceRecord.setStatus(2L);
            } else {
                attendanceRecord.setStatus(0L);
            }
        }

        if (existing != null) {
            if (Long.valueOf(6L).equals(existing.getStatus())) {
                insertDayOffAdjustment(attendanceRecord.getEmployeeId(), clockDate, now);
            }
            if (Long.valueOf(5L).equals(existing.getStatus()) && Long.valueOf(3L).equals(existing.getAttendanceType())) {
                restoreAnnualLeaveIfNeeded(attendanceRecord.getEmployeeId(), clockDateStr);
            }
        }

        return attendanceRecordMapper.insertAttendanceRecord(attendanceRecord);
    }

    /**
     * 璁＄畻涓や釜GPS鍧愭爣涔嬮棿鐨勮窛绂伙紙鍗曚綅锛氱背锛?
     */
    private double calculateDistance(double lat1, double lng1, double lat2, double lng2) {
        double earthRadius = 6371000; // 鍦扮悆鍗婂緞锛堢背锛?
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                        Math.sin(dLng / 2) * Math.sin(dLng / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return earthRadius * c;
    }
    private boolean isOffRecord(AttendanceRecord record)
    {
        if (record == null) {
            return false;
        }
        Long status = record.getStatus();
        Long type = record.getAttendanceType();
        return Long.valueOf(5L).equals(status)
            || Long.valueOf(6L).equals(status)
            || (Long.valueOf(0L).equals(status) && Long.valueOf(3L).equals(type));
    }

    private boolean isAbsenceRecord(AttendanceRecord record)
    {
        return record != null && Long.valueOf(4L).equals(record.getStatus());
    }

    private void insertDayOffAdjustment(Long employeeId, LocalDate clockDate, Date now)
    {
        DayOffAdjustment adjustment = new DayOffAdjustment();
        adjustment.setEmployeeId(employeeId);
        adjustment.setAdjustDate(Date.from(clockDate.atStartOfDay(ZoneId.systemDefault()).toInstant()));
        adjustment.setAdjustDays(new BigDecimal("0.5"));
        adjustment.setReason("Clock-in override day off");
        adjustment.setCreateTime(now);
        dayOffAdjustmentMapper.insertDayOffAdjustment(adjustment);
    }

    private void restoreAnnualLeaveIfNeeded(Long employeeId, String clockDateStr)
    {
        List<LeaveApplication> leaves = leaveApplicationMapper
            .selectApprovedLeaveByEmployeeAndDate(employeeId, clockDateStr);
        for (LeaveApplication leave : leaves) {
            if (leave.getLeaveType() != null && leave.getLeaveType() == 3L) {
                int year = leave.getStartTime().toInstant().atZone(ZoneId.systemDefault()).toLocalDate().getYear();
                annualLeaveQuotaService.restoreQuota(employeeId, year, new BigDecimal("0.5"));
                break;
            }
        }
    }

    private boolean isWithin(LocalTime time, LocalTime start, LocalTime end)
    {
        return !time.isBefore(start) && !time.isAfter(end);
    }

    private String normalizeTime(String timeStr, String fallback)
    {
        if (timeStr == null || timeStr.trim().isEmpty()) {
            return fallback;
        }
        String normalized = timeStr.trim().replaceAll("^\"|\"$", "");
        if (normalized.length() == 5) {
            normalized = normalized + ":00";
        }
        return normalized;
    }
}






