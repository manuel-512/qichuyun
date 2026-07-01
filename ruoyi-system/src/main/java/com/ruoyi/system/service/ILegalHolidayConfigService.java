package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.system.domain.LegalHolidayConfig;
import com.ruoyi.system.domain.LegalHolidayMonthlyQuota;

/**
 * 法定节假日Service接口
 * 
 * @author ruoyi
 * @date 2026-02-19
 */
public interface ILegalHolidayConfigService 
{
    /**
     * 查询法定节假日
     * 
     * @param id 法定节假日主键
     * @return 法定节假日
     */
    public LegalHolidayConfig selectLegalHolidayConfigById(Long id);

    /**
     * 查询法定节假日列表
     * 
     * @param legalHolidayConfig 法定节假日
     * @return 法定节假日集合
     */
    public List<LegalHolidayConfig> selectLegalHolidayConfigList(LegalHolidayConfig legalHolidayConfig);

    /**
     * 新增法定节假日
     * 
     * @param legalHolidayConfig 法定节假日
     * @return 结果
     */
    public int insertLegalHolidayConfig(LegalHolidayConfig legalHolidayConfig);

    /**
     * 修改法定节假日
     * 
     * @param legalHolidayConfig 法定节假日
     * @return 结果
     */
    public int updateLegalHolidayConfig(LegalHolidayConfig legalHolidayConfig);

    /**
     * 批量删除法定节假日
     * 
     * @param ids 需要删除的法定节假日主键集合
     * @return 结果
     */
    public int deleteLegalHolidayConfigByIds(Long[] ids);

    /**
     * 删除法定节假日信息
     *
     * @param id 法定节假日主键
     * @return 结果
     */
    public int deleteLegalHolidayConfigById(Long id);

    /**
     * 从天行API同步节假日
     *
     * @param year 年份
     * @return 同步数量
     */
    public int syncHolidaysFromApi(int year);

    /**
     * 从YAML配置加载节假日
     *
     * @param year 年份
     * @return 加载数量
     */
    public int loadHolidaysFromYaml(int year);

    public List<LegalHolidayMonthlyQuota> selectMonthlyQuotaByYear(int year);

    public int updateMonthlyQuota(LegalHolidayMonthlyQuota quota);

    /**
     * 重置自增ID
     */
    public void resetAutoIncrement();
}
