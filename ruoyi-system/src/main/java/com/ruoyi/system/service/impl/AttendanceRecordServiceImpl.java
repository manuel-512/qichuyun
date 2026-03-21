package com.ruoyi.system.service.impl;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;
import com.ruoyi.common.utils.AttendanceUtils;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.domain.CompanyLocation;
import com.ruoyi.system.mapper.AttendanceConfigMapper;
import com.ruoyi.system.mapper.CompanyLocationMapper;
import com.ruoyi.system.mapper.LeaveApplicationMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.system.mapper.AttendanceRecordMapper;
import com.ruoyi.system.domain.AttendanceRecord;
import com.ruoyi.system.service.IAttendanceRecordService;

/**
 * 考勤记录Service业务层处理
 *
 * @author 伊甸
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
    private LeaveApplicationMapper leaveApplicationMapper;

    /**
     * 查询考勤记录
     * 
     * @param id 考勤记录主键
     * @return 考勤记录
     */
    @Override
    public AttendanceRecord selectAttendanceRecordById(Long id) {
        return attendanceRecordMapper.selectAttendanceRecordById(id);
    }

    /**
     * 查询考勤记录列表
     * 
     * @param attendanceRecord 考勤记录
     * @return 考勤记录
     */
    @Override
    public List<AttendanceRecord> selectAttendanceRecordList(AttendanceRecord attendanceRecord) {
        return attendanceRecordMapper.selectAttendanceRecordList(attendanceRecord);
    }

    /**
     * 新增考勤记录
     * 
     * @param attendanceRecord 考勤记录
     * @return 结果
     */
    @Override
    public int insertAttendanceRecord(AttendanceRecord attendanceRecord) {
        attendanceRecord.setCreateTime(DateUtils.getNowDate());
        return attendanceRecordMapper.insertAttendanceRecord(attendanceRecord);
    }

    /**
     * 修改考勤记录
     * 
     * @param attendanceRecord 考勤记录
     * @return 结果
     */
    @Override
    public int updateAttendanceRecord(AttendanceRecord attendanceRecord) {
        attendanceRecord.setUpdateTime(DateUtils.getNowDate());
        return attendanceRecordMapper.updateAttendanceRecord(attendanceRecord);
    }

    /**
     * 批量删除考勤记录
     * 
     * @param ids 需要删除的考勤记录主键
     * @return 结果
     */
    @Override
    public int deleteAttendanceRecordByIds(Long[] ids) {
        return attendanceRecordMapper.deleteAttendanceRecordByIds(ids);
    }

    /**
     * 删除考勤记录信息
     *
     * @param id 考勤记录主键
     * @return 结果
     */
    @Override
    public int deleteAttendanceRecordById(Long id) {
        return attendanceRecordMapper.deleteAttendanceRecordById(id);
    }

    /**
     * 员工打卡
     *
     * @param attendanceRecord 打卡信息
     * @return 结果
     */
    @Override
    public int clockIn(AttendanceRecord attendanceRecord) {
        // 如果没有传入打卡时间，使用当前时间（生产环境）
        // 如果传入了打卡时间，使用传入的时间（测试环境）
        Date now = attendanceRecord.getClockTime() != null ? attendanceRecord.getClockTime() : DateUtils.getNowDate();
        attendanceRecord.setClockTime(now);
        if (attendanceRecord.getCreateTime() == null) {
            attendanceRecord.setCreateTime(now);
        }

        LocalTime clockTime = now.toInstant().atZone(ZoneId.systemDefault()).toLocalTime();
        LocalDate clockDate = now.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();

        // 1. 检查GPS定位（如果提供了GPS坐标，且不是外勤打卡）
        boolean isFieldWork = attendanceRecord.getAttendanceType() != null
                && attendanceRecord.getAttendanceType() == 2L;
        if (!isFieldWork && attendanceRecord.getGpsLat() != null && attendanceRecord.getGpsLng() != null) {
            // 查询公司位置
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

        // 2. 读取上下班时间配置
        String workStartTime;
        int month = clockDate.getMonthValue();
        if (month >= 5 && month <= 9) {
            workStartTime = attendanceConfigMapper.selectConfigValueByKey("summer_work_start_time");
        } else {
            workStartTime = attendanceConfigMapper.selectConfigValueByKey("winter_work_start_time");
        }
        String workEndTime = attendanceConfigMapper.selectConfigValueByKey("work_end_time");

        // 处理时间格式：去除双引号，添加秒数
        if (workStartTime != null) {
            workStartTime = workStartTime.trim().replaceAll("^\"|\"$", "");
            if (workStartTime.length() == 5) {
                workStartTime = workStartTime + ":00";
            }
        }
        if (workEndTime != null) {
            workEndTime = workEndTime.trim().replaceAll("^\"|\"$", "");
            if (workEndTime.length() == 5) {
                workEndTime = workEndTime + ":00";
            }
        }

        // 3. 根据当前时间判断打卡类型
        LocalTime startTime = LocalTime.parse(workStartTime);
        LocalTime endTime = LocalTime.parse(workEndTime);
        LocalTime middleTime = startTime
                .plusMinutes(startTime.until(endTime, java.time.temporal.ChronoUnit.MINUTES) / 2);

        Long clockType = clockTime.isBefore(middleTime) ? 1L : 2L;

        // 3.1 检查是否在打卡时间窗口内（前后30分钟）
        LocalTime windowStart, windowEnd;
        String windowType;
        if (clockType == 1L) {
            // 上班打卡窗口：上班时间前后30分钟
            windowStart = startTime.minusMinutes(30);
            windowEnd = startTime.plusMinutes(30);
            windowType = "上班";
        } else {
            // 下班打卡窗口：下班时间前后30分钟
            windowStart = endTime.minusMinutes(30);
            windowEnd = endTime.plusMinutes(30);
            windowType = "下班";
        }

        if (clockTime.isBefore(windowStart) || clockTime.isAfter(windowEnd)) {
            throw new ServiceException("不在" + windowType + "打卡时间范围内（" +
                    windowStart + "-" + windowEnd + "），无法打卡");
        }

        // 3.2 检查当天是否有已审批通过的请假或调休
        String clockDateStr = DateUtils.parseDateToStr("yyyy-MM-dd", now);
        int leaveCount = leaveApplicationMapper.countApprovedLeaveByEmployeeAndDate(
                attendanceRecord.getEmployeeId(), clockDateStr);
        if (leaveCount > 0) {
            throw new ServiceException("您今天有已批准的请假或调休，无需打卡");
        }

        // 4. 检查今天是否已经打过相同类型的卡
        AttendanceRecord queryRecord = new AttendanceRecord();
        queryRecord.setEmployeeId(attendanceRecord.getEmployeeId());
        queryRecord.setClockType(clockType);
        List<AttendanceRecord> todayRecords = attendanceRecordMapper.selectTodayRecordsByType(queryRecord);
        if (!todayRecords.isEmpty()) {
            String clockTypeName = clockType == 1L ? "上班" : "下班";
            throw new ServiceException("今天已经" + clockTypeName + "打卡，请勿重复打卡");
        }
        attendanceRecord.setClockType(clockType);

        // 如果前端没有指定考勤类型，默认为普通打卡
        if (attendanceRecord.getAttendanceType() == null) {
            attendanceRecord.setAttendanceType(1L);
        }

        // 判断是否法定节假日
        int holidayCount = leaveApplicationMapper.isLegalHoliday(clockDateStr);
        if (holidayCount > 0) {
            attendanceRecord.setStatus(0L); // 法定节假日打卡视为正常
            return attendanceRecordMapper.insertAttendanceRecord(attendanceRecord);
        }

        // 读取迟到早退宽限时间配置
        String lateGraceStr = attendanceConfigMapper.selectConfigValueByKey("late_grace_minutes");
        String earlyGraceStr = attendanceConfigMapper.selectConfigValueByKey("early_grace_minutes");

        int lateGrace = lateGraceStr != null ? Integer.parseInt(lateGraceStr) : 0;
        int earlyGrace = earlyGraceStr != null ? Integer.parseInt(earlyGraceStr) : 0;

        // 判断考勤状态
        if (clockType == 1L) {
            // 上班打卡
            if (AttendanceUtils.isLate(clockTime, workStartTime, lateGrace)) {
                attendanceRecord.setStatus(1L); // 迟到
            } else {
                attendanceRecord.setStatus(0L); // 正常
            }
        } else {
            // 下班打卡
            if (AttendanceUtils.isEarlyLeave(clockTime, workEndTime, earlyGrace)) {
                attendanceRecord.setStatus(2L); // 早退
            } else {
                attendanceRecord.setStatus(0L); // 正常
            }
        }

        return attendanceRecordMapper.insertAttendanceRecord(attendanceRecord);
    }

    /**
     * 计算两个GPS坐标之间的距离（单位：米）
     */
    private double calculateDistance(double lat1, double lng1, double lat2, double lng2) {
        double earthRadius = 6371000; // 地球半径（米）
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                        Math.sin(dLng / 2) * Math.sin(dLng / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return earthRadius * c;
    }
}
