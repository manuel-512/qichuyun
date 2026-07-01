package com.ruoyi.system.service.impl;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

/**
 * 缓存注解使用示例
 *
 * @author ruoyi
 */
@Service
public class CacheExampleServiceImpl
{
    /**
     * @Cacheable - 查询时使用,如果缓存存在则返回缓存,不存在则执行方法并缓存结果
     */
    @Cacheable(value = "user", key = "#userId")
    public String getUserById(Long userId)
    {
        // 模拟数据库查询
        return "User-" + userId;
    }

    /**
     * @CachePut - 更新时使用,执行方法并更新缓存
     */
    @CachePut(value = "user", key = "#userId")
    public String updateUser(Long userId, String userName)
    {
        // 模拟更新操作
        return userName;
    }

    /**
     * @CacheEvict - 删除时使用,执行方法并删除缓存
     */
    @CacheEvict(value = "user", key = "#userId")
    public void deleteUser(Long userId)
    {
        // 模拟删除操作
    }
}
