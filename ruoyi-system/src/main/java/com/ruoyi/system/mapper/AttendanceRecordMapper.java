package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.AttendanceRecord;

/**
 * 考勤记录Mapper接口
 * 
 * @author 伊甸
 * @date 2026-02-20
 */
public interface AttendanceRecordMapper 
{
    /**
     * 查询考勤记录
     * 
     * @param id 考勤记录主键
     * @return 考勤记录
     */
    public AttendanceRecord selectAttendanceRecordById(Long id);

    /**
     * 查询考勤记录列表
     * 
     * @param attendanceRecord 考勤记录
     * @return 考勤记录集合
     */
    public List<AttendanceRecord> selectAttendanceRecordList(AttendanceRecord attendanceRecord);

    /**
     * 新增考勤记录
     * 
     * @param attendanceRecord 考勤记录
     * @return 结果
     */
    public int insertAttendanceRecord(AttendanceRecord attendanceRecord);

    /**
     * 修改考勤记录
     * 
     * @param attendanceRecord 考勤记录
     * @return 结果
     */
    public int updateAttendanceRecord(AttendanceRecord attendanceRecord);

    /**
     * 删除考勤记录
     * 
     * @param id 考勤记录主键
     * @return 结果
     */
    public int deleteAttendanceRecordById(Long id);

    /**
     * 批量删除考勤记录
     *
     * @param ids 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteAttendanceRecordByIds(Long[] ids);

    /**
     * 查询今天指定类型的打卡记录
     *
     * @param attendanceRecord 考勤记录
     * @return 考勤记录集合
     */
    public List<AttendanceRecord> selectTodayRecordsByType(AttendanceRecord attendanceRecord);

    /**
     * 查询今天的所有打卡记录
     *
     * @param attendanceRecord 考勤记录
     * @return 考勤记录集合
     */
    public List<AttendanceRecord> selectTodayRecords(AttendanceRecord attendanceRecord);

    /**
     * 批量插入考勤记录
     *
     * @param list 考勤记录列表
     * @return 插入条数
     */
    public int batchInsertAttendanceRecord(List<AttendanceRecord> list);

    /**
     * 查询员工近N天内有考勤异常的日期（status=1迟到/2早退/4缺勤）
     *
     * @param employeeId 员工ID
     * @return 异常日期字符串列表（yyyy-MM-dd）
     */
    public List<String> selectAbnormalDates(Long employeeId);
}
