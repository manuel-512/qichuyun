package com.ruoyi.system.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.ArrayList;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.domain.AttendanceRecord;
import com.ruoyi.system.mapper.AttendanceConfigMapper;
import com.ruoyi.system.mapper.AttendanceRecordMapper;
import com.ruoyi.system.mapper.CompanyLocationMapper;
import com.ruoyi.system.mapper.LeaveApplicationMapper;
import com.ruoyi.system.service.impl.AttendanceRecordServiceImpl;

public class AttendanceRecordServiceImplTest {

    @InjectMocks
    private AttendanceRecordServiceImpl attendanceRecordService;

    @Mock
    private AttendanceRecordMapper attendanceRecordMapper;

    @Mock
    private AttendanceConfigMapper attendanceConfigMapper;

    @Mock
    private CompanyLocationMapper companyLocationMapper;

    @Mock
    private LeaveApplicationMapper leaveApplicationMapper;

    @BeforeEach
    public void setup() {
        MockitoAnnotations.openMocks(this);
        // 共用配制 Mock
        when(attendanceConfigMapper.selectConfigValueByKey("winter_work_start_time")).thenReturn("09:00:00");
        when(attendanceConfigMapper.selectConfigValueByKey("summer_work_start_time")).thenReturn("09:00:00");
        when(attendanceConfigMapper.selectConfigValueByKey("work_end_time")).thenReturn("17:30:00");
        when(attendanceConfigMapper.selectConfigValueByKey("late_grace_minutes")).thenReturn("5");
        when(attendanceConfigMapper.selectConfigValueByKey("early_grace_minutes")).thenReturn("5");
    }

    private Date createDateAtTime(int hour, int minute) {
        LocalDateTime ldt = LocalDateTime.now().withHour(hour).withMinute(minute).withSecond(0).withNano(0);
        return Date.from(ldt.atZone(ZoneId.systemDefault()).toInstant());
    }

    @Test
    public void testClockIn_MorningNormal() {
        AttendanceRecord record = new AttendanceRecord();
        record.setEmployeeId(1L);
        record.setClockTime(createDateAtTime(8, 45)); // 8:45， 正常上班

        when(leaveApplicationMapper.countApprovedLeaveByEmployeeAndDate(anyLong(), anyString())).thenReturn(0);
        when(attendanceRecordMapper.selectTodayRecordsByType(any())).thenReturn(new ArrayList<>());
        when(leaveApplicationMapper.isLegalHoliday(anyString())).thenReturn(0);
        when(attendanceRecordMapper.insertAttendanceRecord(any())).thenReturn(1);

        int result = attendanceRecordService.clockIn(record);
        assertEquals(1, result);
        assertEquals(1L, record.getClockType()); // 1 上班
        assertEquals(0L, record.getStatus()); // 0 正常
    }

    @Test
    public void testClockIn_MorningLate() {
        AttendanceRecord record = new AttendanceRecord();
        record.setEmployeeId(1L);
        record.setClockTime(createDateAtTime(9, 10)); // 9:10， 迟到

        when(leaveApplicationMapper.countApprovedLeaveByEmployeeAndDate(anyLong(), anyString())).thenReturn(0);
        when(attendanceRecordMapper.selectTodayRecordsByType(any())).thenReturn(new ArrayList<>());
        when(leaveApplicationMapper.isLegalHoliday(anyString())).thenReturn(0);
        when(attendanceRecordMapper.insertAttendanceRecord(any())).thenReturn(1);

        int result = attendanceRecordService.clockIn(record);
        assertEquals(1, result);
        assertEquals(1L, record.getClockType()); // 1 上班
        assertEquals(1L, record.getStatus()); // 1 迟到
    }

    @Test
    public void testClockIn_ConflictWithLeave() {
        AttendanceRecord record = new AttendanceRecord();
        record.setEmployeeId(1L);
        record.setClockTime(createDateAtTime(8, 45));

        // 模拟今天请了假
        when(leaveApplicationMapper.countApprovedLeaveByEmployeeAndDate(anyLong(), anyString())).thenReturn(1);

        ServiceException ex = assertThrows(ServiceException.class, () -> {
            attendanceRecordService.clockIn(record);
        });
        assertEquals("您今天有已批准的请假或调休，无需打卡", ex.getMessage());
    }

    @Test
    public void testClockIn_DuplicateMorningClock() {
        AttendanceRecord record = new AttendanceRecord();
        record.setEmployeeId(1L);
        record.setClockTime(createDateAtTime(8, 55)); // 8:55 上班

        when(leaveApplicationMapper.countApprovedLeaveByEmployeeAndDate(anyLong(), anyString())).thenReturn(0);
        
        // 模拟已存在一条上班记录
        ArrayList<AttendanceRecord> exists = new ArrayList<>();
        exists.add(new AttendanceRecord());
        when(attendanceRecordMapper.selectTodayRecordsByType(any())).thenReturn(exists);

        ServiceException ex = assertThrows(ServiceException.class, () -> {
            attendanceRecordService.clockIn(record);
        });
        assertEquals("今天已经上班打卡，请勿重复打卡", ex.getMessage());
    }

    @Test
    public void testClockIn_EveningEarlyLeave() {
        AttendanceRecord record = new AttendanceRecord();
        record.setEmployeeId(1L);
        record.setClockTime(createDateAtTime(17, 10)); // 17:10 下班

        when(leaveApplicationMapper.countApprovedLeaveByEmployeeAndDate(anyLong(), anyString())).thenReturn(0);
        when(attendanceRecordMapper.selectTodayRecordsByType(any())).thenReturn(new ArrayList<>());
        when(leaveApplicationMapper.isLegalHoliday(anyString())).thenReturn(0);
        when(attendanceRecordMapper.insertAttendanceRecord(any())).thenReturn(1);

        int result = attendanceRecordService.clockIn(record);
        assertEquals(1, result);
        assertEquals(2L, record.getClockType()); // 2 下班
        assertEquals(2L, record.getStatus()); // 2 早退
    }
}
