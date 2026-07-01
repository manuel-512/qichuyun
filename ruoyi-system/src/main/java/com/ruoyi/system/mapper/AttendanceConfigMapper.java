package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.AttendanceConfig;

/**
 * 考勤规则配置Mapper接口
 * 
 * @author 伊甸
 * @date 2026-02-20
 */
public interface AttendanceConfigMapper 
{
    /**
     * 查询考勤规则配置
     * 
     * @param id 考勤规则配置主键
     * @return 考勤规则配置
     */
    public AttendanceConfig selectAttendanceConfigById(Long id);

    /**
     * 查询考勤规则配置列表
     * 
     * @param attendanceConfig 考勤规则配置
     * @return 考勤规则配置集合
     */
    public List<AttendanceConfig> selectAttendanceConfigList(AttendanceConfig attendanceConfig);

    /**
     * 新增考勤规则配置
     * 
     * @param attendanceConfig 考勤规则配置
     * @return 结果
     */
    public int insertAttendanceConfig(AttendanceConfig attendanceConfig);

    /**
     * 修改考勤规则配置
     * 
     * @param attendanceConfig 考勤规则配置
     * @return 结果
     */
    public int updateAttendanceConfig(AttendanceConfig attendanceConfig);

    /**
     * 删除考勤规则配置
     * 
     * @param id 考勤规则配置主键
     * @return 结果
     */
    public int deleteAttendanceConfigById(Long id);

    /**
     * 批量删除考勤规则配置
     *
     * @param ids 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteAttendanceConfigByIds(Long[] ids);

    /**
     * 根据配置键查询配置值
     *
     * @param configKey 配置键
     * @return 配置值
     */
    public String selectConfigValueByKey(String configKey);

    /**
     * 根据配置键更新配置值
     *
     * @param configKey 配置键
     * @param configValue 配置值
     * @return 结果
     */
    public int updateConfigByKey(String configKey, String configValue);
}
