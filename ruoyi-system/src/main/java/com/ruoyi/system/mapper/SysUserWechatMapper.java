package com.ruoyi.system.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.SysUserWechat;

/**
 * 用户微信开放平台绑定 数据层
 */
public interface SysUserWechatMapper
{
    public SysUserWechat selectByAppOpenid(@Param("appid") String appid, @Param("openid") String openid);

    public SysUserWechat selectByUserIdAndAppType(@Param("userId") Long userId, @Param("appType") String appType);

    public SysUserWechat selectFirstByUnionid(String unionid);

    public List<SysUserWechat> selectByUserId(Long userId);

    public String selectLatestAvatarByUserId(@Param("userId") Long userId);

    public int insert(SysUserWechat userWechat);

    public int update(SysUserWechat userWechat);

    public int updateLastLoginTime(Long id);

    public int deleteByUserIdAndAppType(@Param("userId") Long userId, @Param("appType") String appType);

    public int deleteByUserId(Long userId);
}
