package com.ruoyi.system.service;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.domain.AttendanceRecord;
import com.ruoyi.system.mapper.AttendanceConfigMapper;
import com.ruoyi.system.mapper.AttendanceRecordMapper;
import com.ruoyi.system.mapper.CompanyLocationMapper;
import com.ruoyi.system.service.impl.AttendanceRecordServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * 考勤打卡时间窗口自动化测试
 */
@ExtendWith(MockitoExtension.class)
class AttendanceClockWindowTest {

    @Mock
    private AttendanceRecordMapper attendanceRecordMapper;

    @Mock
    private AttendanceConfigMapper attendanceConfigMapper;

    @Mock
    private CompanyLocationMapper companyLocationMapper;

    @InjectMocks
    private AttendanceRecordServiceImpl attendanceRecordService;

    @BeforeEach
    void setUp() {
        // 使用lenient模式，允许不必要的stub
        lenient().when(attendanceConfigMapper.selectConfigValueByKey("winter_work_start_time"))
            .thenReturn("09:00:00");
        lenient().when(attendanceConfigMapper.selectConfigValueByKey("summer_work_start_time"))
            .thenReturn("09:00:00");
        lenient().when(attendanceConfigMapper.selectConfigValueByKey("work_end_time"))
            .thenReturn("17:30:00");
        lenient().when(attendanceConfigMapper.selectConfigValueByKey("late_grace_minutes"))
            .thenReturn("5");
        lenient().when(attendanceConfigMapper.selectConfigValueByKey("early_grace_minutes"))
            .thenReturn("5");

        // 模拟今日无重复打卡记录
        lenient().when(attendanceRecordMapper.selectTodayRecordsByType(any()))
            .thenReturn(new ArrayList<>());
    }

    /**
     * 测试上班打卡 - 窗口前（应拒绝）
     */
    @Test
    void testMorningClockBeforeWindow() {
        AttendanceRecord record = createRecord(1L, "08:20:00");

        ServiceException exception = assertThrows(ServiceException.class,
            () -> attendanceRecordService.clockIn(record));

        assertTrue(exception.getMessage().contains("不在上班打卡时间范围内"));
    }

    /**
     * 测试上班打卡 - 窗口内正常（应成功）
     */
    @Test
    void testMorningClockInWindow() {
        AttendanceRecord record = createRecord(1L, "08:45:00");
        when(attendanceRecordMapper.insertAttendanceRecord(any())).thenReturn(1);

        int result = attendanceRecordService.clockIn(record);

        assertEquals(1, result);
        verify(attendanceRecordMapper).insertAttendanceRecord(any());
    }

    /**
     * 测试上班打卡 - 窗口后（应拒绝）
     */
    @Test
    void testMorningClockAfterWindow() {
        AttendanceRecord record = createRecord(1L, "09:31:00");

        ServiceException exception = assertThrows(ServiceException.class,
            () -> attendanceRecordService.clockIn(record));

        assertTrue(exception.getMessage().contains("不在上班打卡时间范围内"));
    }

    /**
     * 测试下班打卡 - 窗口前（应拒绝）
     */
    @Test
    void testEveningClockBeforeWindow() {
        AttendanceRecord record = createRecord(1L, "16:50:00");

        ServiceException exception = assertThrows(ServiceException.class,
            () -> attendanceRecordService.clockIn(record));

        assertTrue(exception.getMessage().contains("不在下班打卡时间范围内"));
    }

    /**
     * 测试下班打卡 - 窗口内正常（应成功）
     */
    @Test
    void testEveningClockInWindow() {
        AttendanceRecord record = createRecord(1L, "17:45:00");
        when(attendanceRecordMapper.insertAttendanceRecord(any())).thenReturn(1);

        int result = attendanceRecordService.clockIn(record);

        assertEquals(1, result);
        verify(attendanceRecordMapper).insertAttendanceRecord(any());
    }

    /**
     * 测试下班打卡 - 窗口后（应拒绝）
     */
    @Test
    void testEveningClockAfterWindow() {
        AttendanceRecord record = createRecord(1L, "18:01:00");

        ServiceException exception = assertThrows(ServiceException.class,
            () -> attendanceRecordService.clockIn(record));

        assertTrue(exception.getMessage().contains("不在下班打卡时间范围内"));
    }

    /**
     * 创建测试用的打卡记录
     */
    private AttendanceRecord createRecord(Long employeeId, String timeStr) {
        AttendanceRecord record = new AttendanceRecord();
        record.setEmployeeId(employeeId);

        LocalTime time = LocalTime.parse(timeStr);
        LocalDate today = LocalDate.now();
        Date clockTime = Date.from(today.atTime(time).atZone(ZoneId.systemDefault()).toInstant());
        record.setClockTime(clockTime);

        return record;
    }
}
