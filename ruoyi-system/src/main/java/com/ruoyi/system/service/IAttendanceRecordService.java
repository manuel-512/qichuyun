package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.system.domain.AttendanceRecord;

/**
 * 考勤记录Service接口
 * 
 * @author 伊甸
 * @date 2026-02-20
 */
public interface IAttendanceRecordService 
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
     * 批量删除考勤记录
     * 
     * @param ids 需要删除的考勤记录主键集合
     * @return 结果
     */
    public int deleteAttendanceRecordByIds(Long[] ids);

    /**
     * 删除考勤记录信息
     *
     * @param id 考勤记录主键
     * @return 结果
     */
    public int deleteAttendanceRecordById(Long id);

    /**
     * 员工打卡
     *
     * @param attendanceRecord 打卡信息
     * @return 结果
     */
    public int clockIn(AttendanceRecord attendanceRecord);
}
