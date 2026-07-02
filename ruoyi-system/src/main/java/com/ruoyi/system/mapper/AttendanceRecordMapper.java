package com.ruoyi.system.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.AttendanceRecord;
import com.ruoyi.system.domain.dto.MakeupAbnormalSlotDTO;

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
     * 删除指定员工在某月的导入/系统标记记录
     *
     * @param employeeId 员工ID
     * @param beginDate 月初日期（yyyy-MM-dd）
     * @param endDate 月末后一天（yyyy-MM-dd）
     * @param remarkPrefix 备注前缀
     * @return 删除条数
     */
    public int deleteImportRecordsByEmployeeAndMonth(@Param("employeeId") Long employeeId,
                                                     @Param("beginDate") String beginDate,
                                                     @Param("endDate") String endDate,
                                                     @Param("remarkPrefix") String remarkPrefix);

    /**
     * 查询指定员工日期与打卡类型的考勤记录
     */
    public AttendanceRecord selectRecordByEmployeeDateAndClockType(@Param("employeeId") Long employeeId,
                                                                    @Param("clockType") Long clockType,
                                                                    @Param("recordDate") String recordDate);

    public AttendanceRecord selectByEmployeeAndRequestId(@Param("employeeId") Long employeeId,
                                                         @Param("clockRequestId") String clockRequestId);

    /**
     * 查询员工近N天内有考勤异常的日期（status=1迟到/2早退/4缺勤）
     *
     * @param employeeId 员工ID
     * @return 异常日期字符串列表（yyyy-MM-dd）
     */
    public List<String> selectAbnormalDates(Long employeeId);

    /**
     * 当月可补卡异常槽位（按日期+打卡类型，已存在待审批同槽位申请的排除）
     */
    public List<MakeupAbnormalSlotDTO> selectAbnormalMakeupSlots(Long employeeId);
}
