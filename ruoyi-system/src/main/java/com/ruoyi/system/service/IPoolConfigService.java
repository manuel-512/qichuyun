package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.system.domain.PoolConfig;

/**
 * 公海池规则配置Service接口
 *
 * @author 阿然
 */
public interface IPoolConfigService {

    public List<PoolConfig> selectPoolConfigList(PoolConfig poolConfig);

    public String getConfigValue(String configKey);

    public int getConfigValueAsInt(String configKey, int defaultValue);

    public boolean isAutoPoolEnabled();

    public int updatePoolConfig(PoolConfig poolConfig);

    public int batchUpdatePoolConfig(List<PoolConfig> configList);
}
