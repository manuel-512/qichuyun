package com.ruoyi.system.mapper;

import com.ruoyi.system.domain.UserLocation;

/**
 * 用户精准位置Mapper接口
 *
 * @author ruoyi
 * @date 2026-04-09
 */
public interface UserLocationMapper
{
    /**
     * 查询用户位置
     *
     * @param userId 用户ID
     * @return 用户位置
     */
    public UserLocation selectUserLocationByUserId(Long userId);

    /**
     * 新增用户位置
     *
     * @param userLocation 用户位置
     * @return 结果
     */
    public int insertUserLocation(UserLocation userLocation);

    /**
     * 更新用户位置
     *
     * @param userLocation 用户位置
     * @return 结果
     */
    public int updateUserLocation(UserLocation userLocation);
}
