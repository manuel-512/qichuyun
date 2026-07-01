package com.ruoyi.system.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.UserPushCid;

/**
 * 用户推送CID Mapper接口
 * 
 * @author ruoyi
 */
public interface UserPushCidMapper
{
    /**
     * 查询用户推送CID
     */
    UserPushCid selectUserPushCidByUserId(Long userId);

    /**
     * 查询用户推送CID列表
     */
    List<UserPushCid> selectUserPushCidList(UserPushCid userPushCid);

    /**
     * 新增用户推送CID
     */
    int insertUserPushCid(UserPushCid userPushCid);

    /**
     * 修改用户推送CID
     */
    int updateUserPushCid(UserPushCid userPushCid);

    /**
     * 删除用户推送CID
     */
    int deleteUserPushCidByUserId(Long userId);
    
    /**
     * 绑定或更新用户CID
     */
    int saveOrUpdateUserCid(@Param("userId") Long userId, @Param("cid") String cid, @Param("platform") String platform);
}