package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.PoolConfig;

/**
 * 公海池规则配置Mapper接口
 *
 * @author 阿然
 */
public interface PoolConfigMapper {

    public List<PoolConfig> selectPoolConfigList(PoolConfig poolConfig);

    public PoolConfig selectPoolConfigByKey(String configKey);

    public int updatePoolConfig(PoolConfig poolConfig);

    public int insertPoolConfig(PoolConfig poolConfig);
}
