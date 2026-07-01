package com.ruoyi.system.service.impl;

import java.util.Date;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.system.mapper.UserLocationMapper;
import com.ruoyi.system.domain.UserLocation;
import com.ruoyi.system.service.IUserLocationService;

/**
 * 用户精准位置Service实现
 *
 * @author ruoyi
 * @date 2026-04-09
 */
@Service
public class UserLocationServiceImpl implements IUserLocationService
{
    @Autowired
    private UserLocationMapper userLocationMapper;

    /**
     * 查询用户位置
     *
     * @param userId 用户ID
     * @return 用户位置
     */
    @Override
    public UserLocation selectUserLocationByUserId(Long userId)
    {
        return userLocationMapper.selectUserLocationByUserId(userId);
    }

    /**
     * 上传用户位置（新增或更新）
     *
     * @param userLocation 用户位置
     * @return 结果
     */
    @Override
    public int uploadUserLocation(UserLocation userLocation)
    {
        UserLocation existing = userLocationMapper.selectUserLocationByUserId(userLocation.getUserId());
        userLocation.setUploadTime(new Date());

        if (existing != null)
        {
            return userLocationMapper.updateUserLocation(userLocation);
        }
        else
        {
            return userLocationMapper.insertUserLocation(userLocation);
        }
    }
}
