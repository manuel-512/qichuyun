package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.FactoryPoiCache;

public interface FactoryPoiCacheMapper
{
    public List<FactoryPoiCache> selectFactoryPoiCacheByKeyword(String keyword);

    public int upsertFactoryPoiCache(FactoryPoiCache cache);
}
