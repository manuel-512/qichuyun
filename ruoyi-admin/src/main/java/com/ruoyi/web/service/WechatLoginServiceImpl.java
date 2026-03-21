package com.ruoyi.web.service;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.common.constant.CacheConstants;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.core.redis.RedisCache;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.framework.web.service.TokenService;
import com.ruoyi.system.config.WechatProperties;
import com.ruoyi.system.domain.WechatLoginQrcode;
import com.ruoyi.system.mapper.SysUserMapper;
import com.ruoyi.system.mapper.WechatLoginQrcodeMapper;
import com.ruoyi.web.service.IWechatLoginService;

/**
 * 微信登录服务实现类
 * 
 * @author ruoyi
 */
@Service
public class WechatLoginServiceImpl implements IWechatLoginService
{
    @Autowired
    private WechatProperties wechatProperties;

    @Autowired
    private WechatLoginQrcodeMapper qrcodeMapper;

    @Autowired
    private SysUserMapper userMapper;

    @Autowired
    private RedisCache redisCache;

    @Autowired
    private TokenService tokenService;

    /** 扫码状态: 0-待扫描 */
    private static final String STATUS_PENDING = "0";
    /** 扫码状态: 1-已扫描 */
    private static final String STATUS_SCANNED = "1";
    /** 扫码状态: 2-已确认 */
    private static final String STATUS_CONFIRMED = "2";
    /** 扫码状态: 3-已过期 */
    private static final String STATUS_EXPIRED = "3";

    @Override
    public Map<String, String> generateQrCode()
    {
        // 生成唯一场景码
        String sceneCode = UUID.randomUUID().toString().replaceAll("-", "");
        
        // 计算过期时间
        Date expireTime = DateUtils.addSeconds(DateUtils.getNowDate(), wechatProperties.getQrcodeExpire());
        
        // 创建二维码记录
        WechatLoginQrcode qrcode = new WechatLoginQrcode();
        qrcode.setSceneCode(sceneCode);
        qrcode.setStatus(STATUS_PENDING);
        qrcode.setExpireTime(expireTime);
        
        qrcodeMapper.insert(qrcode);
        
        // 同时将状态存入Redis，便于快速查询
        String cacheKey = CacheConstants.WECHAT_LOGIN_KEY + sceneCode;
        Map<String, Object> cacheData = new HashMap<>();
        cacheData.put("status", STATUS_PENDING);
        cacheData.put("expireTime", expireTime.getTime());
        redisCache.setCacheObject(cacheKey, cacheData, wechatProperties.getQrcodeExpire(), TimeUnit.SECONDS);
        
        // 返回场景码和二维码信息
        Map<String, String> result = new HashMap<>();
        result.put("sceneCode", sceneCode);
        result.put("expireSeconds", String.valueOf(wechatProperties.getQrcodeExpire()));
        // 这里返回前端需要的参数，前端可以使用微信JS-SDK生成二维码
        result.put("appid", wechatProperties.getAppid());
        
        return result;
    }

    @Override
    public Map<String, Object> checkScanStatus(String sceneCode)
    {
        Map<String, Object> result = new HashMap<>();
        
        // 先从Redis获取
        String cacheKey = CacheConstants.WECHAT_LOGIN_KEY + sceneCode;
        Map<String, Object> cacheData = redisCache.getCacheObject(cacheKey);
        
        if (cacheData != null)
        {
            Long expireTime = (Long) cacheData.get("expireTime");
            if (expireTime != null && expireTime < System.currentTimeMillis())
            {
                result.put("status", STATUS_EXPIRED);
                result.put("msg", "二维码已过期");
                return result;
            }
            
            String status = (String) cacheData.get("status");
            result.put("status", status);
            
            if (STATUS_SCANNED.equals(status))
            {
                result.put("msg", "已扫描，等待确认");
            }
            else if (STATUS_CONFIRMED.equals(status))
            {
                result.put("msg", "已确认登录");
                result.put("token", cacheData.get("token"));
                // 确认登录后清除缓存
                redisCache.deleteObject(cacheKey);
            }
            else
            {
                result.put("msg", "等待扫描");
            }
            return result;
        }
        
        // Redis没有，从数据库查询
        WechatLoginQrcode qrcode = qrcodeMapper.selectBySceneCode(sceneCode);
        if (qrcode == null)
        {
            result.put("status", STATUS_EXPIRED);
            result.put("msg", "二维码不存在");
            return result;
        }
        
        if (qrcode.getExpireTime().before(new Date()))
        {
            result.put("status", STATUS_EXPIRED);
            result.put("msg", "二维码已过期");
            return result;
        }
        
        result.put("status", qrcode.getStatus());
        
        if (STATUS_CONFIRMED.equals(qrcode.getStatus()))
        {
            // 已确认登录，生成token并返回
            SysUser user = userMapper.selectUserById(qrcode.getUserId());
            if (user != null)
            {
                LoginUser loginUser = new LoginUser();
                loginUser.setUser(user);
                String token = String.valueOf(tokenService.createToken(loginUser, false).get(Constants.TOKEN));
                result.put("token", token);
            }
        }
        
        return result;
    }

    @Override
    public boolean handleScan(String sceneCode, String openid)
    {
        // 更新数据库状态
        int rows = qrcodeMapper.updateScanStatus(sceneCode, openid, STATUS_SCANNED);
        
        if (rows > 0)
        {
            // 更新Redis缓存
            String cacheKey = CacheConstants.WECHAT_LOGIN_KEY + sceneCode;
            Map<String, Object> cacheData = redisCache.getCacheObject(cacheKey);
            if (cacheData != null)
            {
                cacheData.put("status", STATUS_SCANNED);
                cacheData.put("openid", openid);
                redisCache.setCacheObject(cacheKey, cacheData, wechatProperties.getQrcodeExpire(), TimeUnit.SECONDS);
            }
            return true;
        }
        return false;
    }

    @Override
    public String handleConfirmLogin(String sceneCode, Long userId)
    {
        // 更新数据库状态
        qrcodeMapper.updateConfirmStatus(sceneCode, userId, STATUS_CONFIRMED);
        
        // 查询用户信息
        SysUser user = userMapper.selectUserById(userId);
        if (user == null)
        {
            return null;
        }
        
        // 生成登录token
        LoginUser loginUser = new LoginUser();
        loginUser.setUser(user);
        String token = String.valueOf(tokenService.createToken(loginUser, false).get(Constants.TOKEN));
        
        // 更新Redis缓存
        String cacheKey = CacheConstants.WECHAT_LOGIN_KEY + sceneCode;
        Map<String, Object> cacheData = redisCache.getCacheObject(cacheKey);
        if (cacheData != null)
        {
            cacheData.put("status", STATUS_CONFIRMED);
            cacheData.put("token", token);
            redisCache.setCacheObject(cacheKey, cacheData, 60, TimeUnit.SECONDS); // 确认后只保留60秒
        }
        
        return token;
    }

    @Override
    public SysUser selectUserByOpenid(String openid)
    {
        if (StringUtils.isEmpty(openid))
        {
            return null;
        }
        // 这里需要添加通过openid查询用户的方法到SysUserMapper
        // 暂时使用自定义查询
        return userMapper.selectUserByOpenid(openid);
    }

    @Override
    public boolean bindWechat(Long userId, String openid, String unionid, String nickname, String avatar)
    {
        SysUser user = new SysUser();
        user.setUserId(userId);
        user.setWechatOpenid(openid);
        user.setWechatUnionid(unionid);
        user.setWechatNickname(nickname);
        user.setWechatAvatar(avatar);
        user.setWechatBindStatus("1");
        user.setWechatBindTime(new Date());
        
        int rows = userMapper.updateUser(user);
        return rows > 0;
    }

    @Override
    public boolean unbindWechat(Long userId)
    {
        SysUser user = new SysUser();
        user.setUserId(userId);
        user.setWechatOpenid(null);
        user.setWechatUnionid(null);
        user.setWechatNickname(null);
        user.setWechatAvatar(null);
        user.setWechatBindStatus("0");
        user.setWechatBindTime(null);
        
        int rows = userMapper.updateUser(user);
        return rows > 0;
    }

    @Override
    public Map<String, Object> getBindStatus(Long userId)
    {
        Map<String, Object> result = new HashMap<>();
        SysUser user = userMapper.selectUserById(userId);
        
        if (user == null)
        {
            result.put("bindStatus", "0");
            result.put("bindStatusText", "未绑定");
            return result;
        }
        
        String bindStatus = user.getWechatBindStatus();
        if ("1".equals(bindStatus))
        {
            result.put("bindStatus", "1");
            result.put("bindStatusText", "已绑定");
            result.put("nickname", user.getWechatNickname());
            result.put("avatar", user.getWechatAvatar());
            result.put("bindTime", user.getWechatBindTime());
        }
        else
        {
            result.put("bindStatus", "0");
            result.put("bindStatusText", "未绑定");
        }
        
        return result;
    }

    @Override
    public String wechatLogin(String openid)
    {
        SysUser user = selectUserByOpenid(openid);
        if (user == null)
        {
            return null;
        }
        
        // 检查用户状态
        if ("1".equals(user.getStatus()))
        {
            throw new RuntimeException("对不起，您的账号：" + user.getUserName() + " 已停用");
        }
        
        // 创建登录用户对象
        LoginUser loginUser = new LoginUser();
        loginUser.setUser(user);
        
        // 生成token
        return String.valueOf(tokenService.createToken(loginUser, false).get(Constants.TOKEN));
    }

    @Override
    public Map<String, Object> getWechatConfig()
    {
        Map<String, Object> config = new HashMap<>();
        config.put("enabled", wechatProperties.getLoginEnabled());
        config.put("appid", wechatProperties.getAppid());
        config.put("qrcodeExpire", wechatProperties.getQrcodeExpire());
        return config;
    }
}
