package com.ruoyi.system.service.impl;

import java.util.List;
import com.ruoyi.common.utils.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.system.mapper.AttendanceConfigMapper;
import com.ruoyi.system.domain.AttendanceConfig;
import com.ruoyi.system.service.IAttendanceConfigService;

/**
 * 考勤规则配置Service业务层处理
 * 
 * @author 伊甸
 * @date 2026-02-20
 */
@Service
public class AttendanceConfigServiceImpl implements IAttendanceConfigService 
{
    @Autowired
    private AttendanceConfigMapper attendanceConfigMapper;

    /**
     * 查询考勤规则配置
     * 
     * @param id 考勤规则配置主键
     * @return 考勤规则配置
     */
    @Override
    public AttendanceConfig selectAttendanceConfigById(Long id)
    {
        return attendanceConfigMapper.selectAttendanceConfigById(id);
    }

    /**
     * 查询考勤规则配置列表
     * 
     * @param attendanceConfig 考勤规则配置
     * @return 考勤规则配置
     */
    @Override
    public List<AttendanceConfig> selectAttendanceConfigList(AttendanceConfig attendanceConfig)
    {
        return attendanceConfigMapper.selectAttendanceConfigList(attendanceConfig);
    }

    /**
     * 新增考勤规则配置
     * 
     * @param attendanceConfig 考勤规则配置
     * @return 结果
     */
    @Override
    public int insertAttendanceConfig(AttendanceConfig attendanceConfig)
    {
        attendanceConfig.setCreateTime(DateUtils.getNowDate());
        return attendanceConfigMapper.insertAttendanceConfig(attendanceConfig);
    }

    /**
     * 修改考勤规则配置
     * 
     * @param attendanceConfig 考勤规则配置
     * @return 结果
     */
    @Override
    public int updateAttendanceConfig(AttendanceConfig attendanceConfig)
    {
        attendanceConfig.setUpdateTime(DateUtils.getNowDate());
        return attendanceConfigMapper.updateAttendanceConfig(attendanceConfig);
    }

    /**
     * 批量删除考勤规则配置
     * 
     * @param ids 需要删除的考勤规则配置主键
     * @return 结果
     */
    @Override
    public int deleteAttendanceConfigByIds(Long[] ids)
    {
        return attendanceConfigMapper.deleteAttendanceConfigByIds(ids);
    }

    /**
     * 删除考勤规则配置信息
     *
     * @param id 考勤规则配置主键
     * @return 结果
     */
    @Override
    public int deleteAttendanceConfigById(Long id)
    {
        return attendanceConfigMapper.deleteAttendanceConfigById(id);
    }

    /**
     * 根据配置键获取配置值
     *
     * @param configKey 配置键
     * @return 配置值
     */
    @Override
    public String getConfigValueByKey(String configKey)
    {
        return attendanceConfigMapper.selectConfigValueByKey(configKey);
    }

    /**
     * 根据配置键更新配置值
     *
     * @param configKey 配置键
     * @param configValue 配置值
     * @return 结果
     */
    @Override
    public int updateConfigByKey(String configKey, String configValue)
    {
        return attendanceConfigMapper.updateConfigByKey(configKey, configValue);
    }
}
