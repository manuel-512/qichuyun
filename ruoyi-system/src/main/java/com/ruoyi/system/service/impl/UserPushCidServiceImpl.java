package com.ruoyi.system.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.system.domain.UserPushCid;
import com.ruoyi.system.mapper.UserPushCidMapper;
import com.ruoyi.system.service.IUserPushCidService;

/**
 * 用户推送CID Service实现
 * 
 * @author ruoyi
 */
@Service
public class UserPushCidServiceImpl implements IUserPushCidService
{
    @Autowired
    private UserPushCidMapper userPushCidMapper;

    @Override
    public int saveOrUpdateUserCid(Long userId, String cid, String platform)
    {
        return userPushCidMapper.saveOrUpdateUserCid(userId, cid, platform);
    }

    @Override
    public int unbindUserCid(Long userId)
    {
        return userPushCidMapper.deleteUserPushCidByUserId(userId);
    }

    @Override
    public UserPushCid getUserCid(Long userId)
    {
        return userPushCidMapper.selectUserPushCidByUserId(userId);
    }
}