package com.ruoyi.framework.web.service;

import java.security.SecureRandom;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import com.ruoyi.common.constant.CacheConstants;
import com.ruoyi.common.core.redis.RedisCache;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.common.utils.ip.IpUtils;

/**
 * 短信验证码缓存与校验
 */
@Component
public class SmsCodeService
{
    private static final Pattern PHONE_PATTERN = Pattern.compile("^1[3-9]\\d{9}$");

    private static final String LOGIN_SCENE = "login";

    private static final String REGISTER_SCENE = "register";

    private static final String PROFILE_PHONE_SCENE = "profilePhone";

    private static final int CODE_EXPIRE_MINUTES = 5;

    private static final int SEND_INTERVAL_SECONDS = 60;

    private static final int DAILY_PHONE_LIMIT = 20;

    private static final int DAILY_IP_LIMIT = 100;

    private static final SecureRandom RANDOM = new SecureRandom();

    @Autowired
    private RedisCache redisCache;

    @Autowired
    private AliyunSmsService aliyunSmsService;

    public void sendLoginCode(String phonenumber)
    {
        sendCode(LOGIN_SCENE, phonenumber);
    }

    public void sendRegisterCode(String phonenumber)
    {
        sendCode(REGISTER_SCENE, phonenumber);
    }

    public void sendProfilePhoneCode(String phonenumber)
    {
        sendCode(PROFILE_PHONE_SCENE, phonenumber);
    }

    public void validateLoginCode(String phonenumber, String smsCode)
    {
        validateCode(LOGIN_SCENE, phonenumber, smsCode);
    }

    public void validateRegisterCode(String phonenumber, String smsCode)
    {
        validateCode(REGISTER_SCENE, phonenumber, smsCode);
    }

    public void validateProfilePhoneCode(String phonenumber, String smsCode)
    {
        validateCode(PROFILE_PHONE_SCENE, phonenumber, smsCode);
    }

    public String normalizePhone(String phonenumber)
    {
        return StringUtils.trimToEmpty(phonenumber);
    }

    public void assertPhone(String phonenumber)
    {
        if (!PHONE_PATTERN.matcher(StringUtils.trimToEmpty(phonenumber)).matches())
        {
            throw new ServiceException("请输入正确的手机号码");
        }
    }

    private void sendCode(String scene, String phonenumber)
    {
        String phone = normalizePhone(phonenumber);
        assertPhone(phone);
        assertSendAllowed(scene, phone);

        String code = createCode();
        if (REGISTER_SCENE.equals(scene))
        {
            aliyunSmsService.sendRegisterCode(phone, code);
        }
        else
        {
            aliyunSmsService.sendLoginCode(phone, code);
        }

        redisCache.setCacheObject(codeKey(scene, phone), code, CODE_EXPIRE_MINUTES, TimeUnit.MINUTES);
        redisCache.setCacheObject(lockKey(scene, phone), "1", SEND_INTERVAL_SECONDS, TimeUnit.SECONDS);
        increaseCount(phoneCountKey(scene, phone));
        increaseCount(ipCountKey(scene, IpUtils.getIpAddr()));
    }

    private void validateCode(String scene, String phonenumber, String smsCode)
    {
        String phone = normalizePhone(phonenumber);
        assertPhone(phone);
        if (StringUtils.isEmpty(smsCode))
        {
            throw new ServiceException("请输入短信验证码");
        }
        String key = codeKey(scene, phone);
        String code = redisCache.getCacheObject(key);
        if (StringUtils.isEmpty(code))
        {
            throw new ServiceException("短信验证码已过期");
        }
        if (!code.equals(smsCode.trim()))
        {
            throw new ServiceException("短信验证码错误");
        }
        redisCache.deleteObject(key);
    }

    private void assertSendAllowed(String scene, String phonenumber)
    {
        String lockKey = lockKey(scene, phonenumber);
        if (Boolean.TRUE.equals(redisCache.hasKey(lockKey)))
        {
            throw new ServiceException("短信发送太频繁，请稍后再试");
        }
        assertLimit(phoneCountKey(scene, phonenumber), DAILY_PHONE_LIMIT, "该手机号今日发送次数已达上限");
        assertLimit(ipCountKey(scene, IpUtils.getIpAddr()), DAILY_IP_LIMIT, "当前网络环境发送次数已达上限");
    }

    private void assertLimit(String key, int limit, String message)
    {
        Integer count = redisCache.getCacheObject(key);
        if (count != null && count >= limit)
        {
            throw new ServiceException(message);
        }
    }

    private void increaseCount(String key)
    {
        Integer count = redisCache.getCacheObject(key);
        int next = count == null ? 1 : count + 1;
        redisCache.setCacheObject(key, next, 1, TimeUnit.DAYS);
    }

    private String createCode()
    {
        return String.valueOf(100000 + RANDOM.nextInt(900000));
    }

    private String codeKey(String scene, String phonenumber)
    {
        return CacheConstants.SMS_CODE_KEY + scene + ":" + phonenumber;
    }

    private String lockKey(String scene, String phonenumber)
    {
        return CacheConstants.SMS_SEND_LOCK_KEY + scene + ":" + phonenumber;
    }

    private String phoneCountKey(String scene, String phonenumber)
    {
        return CacheConstants.SMS_SEND_COUNT_KEY + scene + ":phone:" + phonenumber;
    }

    private String ipCountKey(String scene, String ip)
    {
        return CacheConstants.SMS_SEND_COUNT_KEY + scene + ":ip:" + ip;
    }
}
