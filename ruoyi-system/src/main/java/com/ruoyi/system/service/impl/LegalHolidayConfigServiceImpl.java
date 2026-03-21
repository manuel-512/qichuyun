package com.ruoyi.system.service.impl;

import java.util.List;
import java.util.ArrayList;
import java.util.Map;
import java.text.SimpleDateFormat;
import com.ruoyi.common.utils.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.ruoyi.system.mapper.LegalHolidayConfigMapper;
import com.ruoyi.system.domain.LegalHolidayConfig;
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
