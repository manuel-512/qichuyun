package com.ruoyi.system.mapper;

import java.math.BigDecimal;
import java.util.List;
import com.ruoyi.system.domain.LegalHolidayConfig;
import com.ruoyi.system.domain.LegalHolidayMonthlyQuota;
import org.apache.ibatis.annotations.Param;

/**
 * 法定节假日Mapper接口
 * 
 * @author ruoyi
 * @date 2026-02-19
 */
public interface LegalHolidayConfigMapper 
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
     * 删除法定节假日
     * 
     * @param id 法定节假日主键
     * @return 结果
     */
    public int deleteLegalHolidayConfigById(Long id);

    /**
     * 批量删除法定节假日
     *
     * @param ids 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteLegalHolidayConfigByIds(Long[] ids);

    /**
     * 重置自增ID
     */
    public void resetAutoIncrement();

    /**
     * 统计指定日期范围内的节假日天数
     */
    public int countHolidaysBetweenDates(@Param("startDate") java.util.Date startDate, @Param("endDate") java.util.Date endDate);

    public List<LegalHolidayMonthlyQuota> selectMonthlyQuotaByYear(@Param("year") Long year);

    public LegalHolidayMonthlyQuota selectMonthlyQuota(@Param("year") Long year, @Param("month") Integer month);

    public int insertMonthlyQuota(LegalHolidayMonthlyQuota quota);

    public int updateMonthlyQuota(LegalHolidayMonthlyQuota quota);

    public BigDecimal selectCompanyHolidayDays(@Param("year") Long year, @Param("month") Integer month);
}
