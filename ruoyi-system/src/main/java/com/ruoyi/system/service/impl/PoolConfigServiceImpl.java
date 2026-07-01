package com.ruoyi.system.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.system.domain.PoolConfig;
import com.ruoyi.system.mapper.PoolConfigMapper;
import com.ruoyi.system.service.IPoolConfigService;

/**
 * 公海池规则配置Service实现
 *
 * @author 阿然
 */
@Service
public class PoolConfigServiceImpl implements IPoolConfigService {

    @Autowired
    private PoolConfigMapper poolConfigMapper;

    @Override
    public List<PoolConfig> selectPoolConfigList(PoolConfig poolConfig) {
        return poolConfigMapper.selectPoolConfigList(poolConfig);
    }

    @Override
    public String getConfigValue(String configKey) {
        PoolConfig config = poolConfigMapper.selectPoolConfigByKey(configKey);
        return config != null ? config.getConfigValue() : null;
    }

    @Override
    public int getConfigValueAsInt(String configKey, int defaultValue) {
        String value = getConfigValue(configKey);
        if (value != null) {
            try {
                return Integer.parseInt(value);
            } catch (NumberFormatException e) {
                return defaultValue;
            }
        }
        return defaultValue;
    }

    @Override
    public boolean isAutoPoolEnabled() {
        return "1".equals(getConfigValue("auto_pool_enabled"));
    }

    @Override
    public int updatePoolConfig(PoolConfig poolConfig) {
        return poolConfigMapper.updatePoolConfig(poolConfig);
    }

    @Override
    public int batchUpdatePoolConfig(List<PoolConfig> configList) {
        int count = 0;
        for (PoolConfig config : configList) {
            count += poolConfigMapper.updatePoolConfig(config);
        }
        return count;
    }
}
