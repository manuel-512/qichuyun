package com.ruoyi.system.mapper;

import java.util.Date;
import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.WechatLoginQrcode;

/**
 * 微信扫码登录二维码临时状态 数据层
 * 
 * @author ruoyi
 */
public interface WechatLoginQrcodeMapper
{
    /**
     * 根据场景码查询记录
     * 
     * @param sceneCode 场景码
     * @return 记录信息
     */
    public WechatLoginQrcode selectBySceneCode(String sceneCode);

    /**
     * 插入记录
     * 
     * @param qrcode 二维码记录
     * @return 结果
     */
    public int insert(WechatLoginQrcode qrcode);

    /**
     * 更新状态
     * 
     * @param sceneCode 场景码
     * @param status 状态
     * @return 结果
     */
    public int updateStatus(@Param("sceneCode") String sceneCode, @Param("status") String status);

    /**
     * 更新扫描状态（包含openid）
     * 
     * @param sceneCode 场景码
     * @param openid 微信OpenID
     * @param status 状态
     * @return 结果
     */
    public int updateScanStatus(@Param("sceneCode") String sceneCode, @Param("openid") String openid, @Param("status") String status);

    /**
     * 更新确认登录状态（绑定用户ID）
     * 
     * @param sceneCode 场景码
     * @param userId 用户ID
     * @param status 状态
     * @return 结果
     */
    public int updateConfirmStatus(@Param("sceneCode") String sceneCode, @Param("userId") Long userId, @Param("status") String status);

    /**
     * 删除过期记录
     * 
     * @param expireTime 过期时间
     * @return 结果
     */
    public int deleteExpired(Date expireTime);

    /**
     * 清理所有已过期记录
     * 
     * @return 结果
     */
    public int cleanExpiredRecords();
}
