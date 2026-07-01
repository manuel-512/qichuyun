package com.ruoyi.system.service;

import com.ruoyi.system.domain.UserLocation;

/**
 * 用户精准位置Service接口
 *
 * @author ruoyi
 * @date 2026-04-09
 */
public interface IUserLocationService
{
    /**
     * 查询用户位置
     *
     * @param userId 用户ID
     * @return 用户位置
     */
    public UserLocation selectUserLocationByUserId(Long userId);

    /**
     * 上传用户位置（新增或更新）
     *
     * @param userLocation 用户位置
     * @return 结果
     */
    public int uploadUserLocation(UserLocation userLocation);
}
