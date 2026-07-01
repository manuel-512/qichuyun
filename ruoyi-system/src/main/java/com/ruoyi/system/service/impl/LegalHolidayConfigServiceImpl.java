package com.ruoyi.system.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import java.util.stream.Collectors;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.LocalDate;
import java.util.Date;
import java.text.SimpleDateFormat;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.exception.ServiceException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.ruoyi.system.mapper.LegalHolidayConfigMapper;
import com.ruoyi.system.domain.LegalHolidayConfig;
import com.ruoyi.system.domain.LegalHolidayMonthlyQuota;
import com.ruoyi.system.service.ILegalHolidayConfigService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 法定节假日Service业务层处理
 * 
 * @author ruoyi
 * @date 2026-02-19
 */
@Service
public class LegalHolidayConfigServiceImpl implements ILegalHolidayConfigService
{
    private static final Logger log = LoggerFactory.getLogger(LegalHolidayConfigServiceImpl.class);

    @Autowired
    private LegalHolidayConfigMapper legalHolidayConfigMapper;

    /**
     * 查询法定节假日
     * 
     * @param id 法定节假日主键
     * @return 法定节假日
     */
    @Override
    public LegalHolidayConfig selectLegalHolidayConfigById(Long id)
    {
        return legalHolidayConfigMapper.selectLegalHolidayConfigById(id);
    }

    /**
     * 查询法定节假日列表
     * 
     * @param legalHolidayConfig 法定节假日
     * @return 法定节假日
     */
    @Override
    public List<LegalHolidayConfig> selectLegalHolidayConfigList(LegalHolidayConfig legalHolidayConfig)
    {
        return legalHolidayConfigMapper.selectLegalHolidayConfigList(legalHolidayConfig);
    }

    /**
     * 新增法定节假日
     * 
     * @param legalHolidayConfig 法定节假日
     * @return 结果
     */
    @Override
    public int insertLegalHolidayConfig(LegalHolidayConfig legalHolidayConfig)
    {
        legalHolidayConfig.setCreateTime(DateUtils.getNowDate());
        return legalHolidayConfigMapper.insertLegalHolidayConfig(legalHolidayConfig);
    }

    /**
     * 修改法定节假日
     * 
     * @param legalHolidayConfig 法定节假日
     * @return 结果
     */
    @Override
    public int updateLegalHolidayConfig(LegalHolidayConfig legalHolidayConfig)
    {
        return legalHolidayConfigMapper.updateLegalHolidayConfig(legalHolidayConfig);
    }

    /**
     * 批量删除法定节假日
     * 
     * @param ids 需要删除的法定节假日主键
     * @return 结果
     */
    @Override
    public int deleteLegalHolidayConfigByIds(Long[] ids)
    {
        return legalHolidayConfigMapper.deleteLegalHolidayConfigByIds(ids);
    }

    /**
     * 删除法定节假日信息
     * 
     * @param id 法定节假日主键
     * @return 结果
     */
    @Override
    public int deleteLegalHolidayConfigById(Long id)
    {
        return legalHolidayConfigMapper.deleteLegalHolidayConfigById(id);
    }

    /**
     * 从天行API同步节假日
     *
     * @param year 年份
     * @return 同步数量
     */
    @Override
    public int syncHolidaysFromApi(int year)
    {
        log.info("开始从API同步{}年节假日数据", year);
        try {
            RestTemplate restTemplate = new RestTemplate();
            String url = "http://timor.tech/api/holiday/year/" + year;
            String response = restTemplate.getForObject(url, String.class);
            log.info("API返回数据: {}", response.substring(0, Math.min(500, response.length())));

            ObjectMapper mapper = new ObjectMapper();
            JsonNode root = mapper.readTree(response);
            JsonNode holidayNode = root.get("holiday");

            int count = 0;
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");

            for (JsonNode node : holidayNode) {
                String name = node.get("name").asText();
                String date = node.get("date").asText();
                boolean isHoliday = node.get("holiday").asBoolean();
                log.info("处理节假日: {} {} holiday={}", name, date, isHoliday);

                LegalHolidayConfig config = new LegalHolidayConfig();
                config.setHolidayName(name);
                config.setHolidayDate(sdf.parse(date));
                config.setHolidayType(isHoliday ? 2L : 3L);
                config.setYear((long) year);
                legalHolidayConfigMapper.insertLegalHolidayConfig(config);
                count++;
            }
            refreshMonthlyQuota(year);
            log.info("同步完成,共{}条", count);
            return count;
        } catch (Exception e) {
            log.error("同步失败", e);
            return 0;
        }
    }

    /**
     * 从YAML配置加载节假日
     *
     * @param year 年份
     * @return 加载数量
     */
    @Override
    public int loadHolidaysFromYaml(int year)
    {
        log.info("开始从YAML配置加载{}年节假日数据", year);
        // TODO: 实现YAML配置读取逻辑
        // 1. 读取YAML配置文件
        // 2. 解析节假日数据
        // 3. 批量保存到数据库
        return 0;
    }

    @Override
    public List<LegalHolidayMonthlyQuota> selectMonthlyQuotaByYear(int year)
    {
        refreshMonthlyQuota(year);
        List<LegalHolidayMonthlyQuota> list = legalHolidayConfigMapper.selectMonthlyQuotaByYear((long) year);
        Map<Integer, LegalHolidayMonthlyQuota> byMonth = list.stream()
            .collect(Collectors.toMap(LegalHolidayMonthlyQuota::getMonth, item -> item, (a, b) -> a));
        List<LegalHolidayMonthlyQuota> result = new ArrayList<>();
        for (int month = 1; month <= 12; month++) {
            LegalHolidayMonthlyQuota quota = byMonth.get(month);
            if (quota == null) {
                quota = buildDefaultMonthlyQuota(year, month);
            }
            result.add(quota);
        }
        return result;
    }

    @Override
    public int updateMonthlyQuota(LegalHolidayMonthlyQuota quota)
    {
        if (quota == null || quota.getYear() == null || quota.getMonth() == null) {
            throw new ServiceException("年份和月份不能为空");
        }
        if (quota.getMonth() < 1 || quota.getMonth() > 12) {
            throw new ServiceException("月份必须在1-12之间");
        }
        if (quota.getCompanyHolidayDays() == null || quota.getCompanyHolidayDays().compareTo(BigDecimal.ZERO) < 0) {
            throw new ServiceException("公司节假日额度不能小于0");
        }
        LegalHolidayMonthlyQuota existing = legalHolidayConfigMapper.selectMonthlyQuota(quota.getYear(), quota.getMonth());
        if (existing == null) {
            existing = buildDefaultMonthlyQuota(quota.getYear().intValue(), quota.getMonth());
            existing.setCompanyHolidayDays(quota.getCompanyHolidayDays().setScale(1, RoundingMode.DOWN));
            existing.setCustomized(isCustomized(existing.getNationalHolidayDays(), existing.getCompanyHolidayDays()));
            existing.setCreateTime(DateUtils.getNowDate());
            return legalHolidayConfigMapper.insertMonthlyQuota(existing);
        }
        existing.setCompanyHolidayDays(quota.getCompanyHolidayDays().setScale(1, RoundingMode.DOWN));
        existing.setCustomized(isCustomized(existing.getNationalHolidayDays(), existing.getCompanyHolidayDays()));
        existing.setUpdateTime(DateUtils.getNowDate());
        return legalHolidayConfigMapper.updateMonthlyQuota(existing);
    }

    private void refreshMonthlyQuota(int year)
    {
        for (int month = 1; month <= 12; month++) {
            LegalHolidayMonthlyQuota target = buildDefaultMonthlyQuota(year, month);
            LegalHolidayMonthlyQuota existing = legalHolidayConfigMapper.selectMonthlyQuota((long) year, month);
            if (existing == null) {
                target.setCreateTime(DateUtils.getNowDate());
                legalHolidayConfigMapper.insertMonthlyQuota(target);
                continue;
            }
            boolean keepCompanyQuota = existing.getCustomized() != null && existing.getCustomized() == 1;
            existing.setNationalHolidayDays(target.getNationalHolidayDays());
            if (!keepCompanyQuota) {
                existing.setCompanyHolidayDays(target.getNationalHolidayDays());
                existing.setCustomized(0);
            }
            existing.setUpdateTime(DateUtils.getNowDate());
            legalHolidayConfigMapper.updateMonthlyQuota(existing);
        }
    }

    private LegalHolidayMonthlyQuota buildDefaultMonthlyQuota(int year, int month)
    {
        BigDecimal nationalDays = BigDecimal.valueOf(countHolidayDays(year, month)).setScale(1, RoundingMode.DOWN);
        LegalHolidayMonthlyQuota quota = new LegalHolidayMonthlyQuota();
        quota.setYear((long) year);
        quota.setMonth(month);
        quota.setNationalHolidayDays(nationalDays);
        quota.setCompanyHolidayDays(nationalDays);
        quota.setCustomized(0);
        return quota;
    }

    private int countHolidayDays(int year, int month)
    {
        YearMonth ym = YearMonth.of(year, month);
        ZoneId zone = ZoneId.systemDefault();
        LocalDate start = ym.atDay(1);
        LocalDate end = ym.atEndOfMonth();
        Date startDate = Date.from(start.atStartOfDay(zone).toInstant());
        Date endDate = Date.from(end.atStartOfDay(zone).toInstant());
        return legalHolidayConfigMapper.countHolidaysBetweenDates(startDate, endDate);
    }

    private int isCustomized(BigDecimal nationalDays, BigDecimal companyDays)
    {
        BigDecimal national = nationalDays == null ? BigDecimal.ZERO : nationalDays;
        BigDecimal company = companyDays == null ? BigDecimal.ZERO : companyDays;
        return company.compareTo(national) == 0 ? 0 : 1;
    }

    /**
     * 重置自增ID
     */
    @Override
    public void resetAutoIncrement()
    {
        legalHolidayConfigMapper.resetAutoIncrement();
        log.info("已重置节假日表自增ID");
    }
}
