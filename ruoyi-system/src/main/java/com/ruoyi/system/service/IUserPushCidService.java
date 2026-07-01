package com.ruoyi.system.service;

import com.ruoyi.system.domain.UserPushCid;

/**
 * 用户推送CID Service接口
 * 
 * @author ruoyi
 */
public interface IUserPushCidService
{
    /**
     * 保存或更新用户CID
     */
    int saveOrUpdateUserCid(Long userId, String cid, String platform);
    
    /**
     * 解除用户CID绑定
     */
    int unbindUserCid(Long userId);
    
    /**
     * 获取用户CID
     */
    UserPushCid getUserCid(Long userId);
}