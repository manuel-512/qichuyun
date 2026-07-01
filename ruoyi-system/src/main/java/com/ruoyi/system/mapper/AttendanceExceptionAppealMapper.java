package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.AttendanceExceptionAppeal;

/**
 * 考勤异常申诉Mapper接口
 * 
 * @author 伊甸
 * @date 2026-02-20
 */
public interface AttendanceExceptionAppealMapper 
{
    /**
     * 查询考勤异常申诉
     * 
     * @param id 考勤异常申诉主键
     * @return 考勤异常申诉
     */
    public AttendanceExceptionAppeal selectAttendanceExceptionAppealById(Long id);

    /**
     * 查询考勤异常申诉列表
     * 
     * @param attendanceExceptionAppeal 考勤异常申诉
     * @return 考勤异常申诉集合
     */
    public List<AttendanceExceptionAppeal> selectAttendanceExceptionAppealList(AttendanceExceptionAppeal attendanceExceptionAppeal);

    /**
     * 新增考勤异常申诉
     * 
     * @param attendanceExceptionAppeal 考勤异常申诉
     * @return 结果
     */
    public int insertAttendanceExceptionAppeal(AttendanceExceptionAppeal attendanceExceptionAppeal);

    /**
     * 修改考勤异常申诉
     * 
     * @param attendanceExceptionAppeal 考勤异常申诉
     * @return 结果
     */
    public int updateAttendanceExceptionAppeal(AttendanceExceptionAppeal attendanceExceptionAppeal);

    /**
     * 删除考勤异常申诉
     * 
     * @param id 考勤异常申诉主键
     * @return 结果
     */
    public int deleteAttendanceExceptionAppealById(Long id);

    /**
     * 批量删除考勤异常申诉
     * 
     * @param ids 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteAttendanceExceptionAppealByIds(Long[] ids);
}
