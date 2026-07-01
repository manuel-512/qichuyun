package com.ruoyi.system.mapper;

import com.ruoyi.system.domain.UserDevice;
import java.util.List;
import org.apache.ibatis.annotations.Param;

/**
 * 用户设备Mapper接口
 *
 * @author ruoyi
 */
public interface UserDeviceMapper
{
    /**
     * 查询用户设备列表
     */
    public List<UserDevice> selectUserDeviceList(UserDevice userDevice);

    public UserDevice selectActiveByDeviceToken(@Param("deviceToken") String deviceToken);

    public UserDevice selectLatestActiveByUserId(@Param("userId") Long userId);

    /**
     * 新增或更新用户设备
     */
    public int insertOrUpdateUserDevice(UserDevice userDevice);

    /**
     * 根据用户ID查询激活的设备Token列表
     */
    public List<String> selectActiveTokensByUserId(Long userId);

    /**
     * 更新设备最后登录时间
     */
    public int updateLastLoginTime(Long userId, String deviceToken);
}
