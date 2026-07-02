package com.ruoyi.framework.web.service;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import jakarta.annotation.Resource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.common.constant.CacheConstants;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.core.domain.model.TrustedDeviceCandidateBody;
import com.ruoyi.common.core.redis.RedisCache;
import com.ruoyi.common.enums.UserStatus;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.MessageUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.common.utils.ip.IpUtils;
import com.ruoyi.framework.manager.AsyncManager;
import com.ruoyi.framework.manager.factory.AsyncFactory;
import com.ruoyi.framework.security.context.AuthenticationContextHolder;
import com.ruoyi.system.domain.TrustedDevice;
import com.ruoyi.system.mapper.SysUserMapper;
import com.ruoyi.system.service.ISysUserService;

/**
 * 短信登录服务
 */
@Component
public class SmsLoginService
{
    private static final int BIND_TICKET_EXPIRE_SECONDS = 300;

    @Autowired
    private SmsCodeService smsCodeService;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private SysPermissionService permissionService;

    @Autowired
    private ISysUserService userService;

    @Autowired
    private SysUserMapper userMapper;

    @Autowired
    private TrustedDeviceLoginGuard trustedDeviceLoginGuard;

    @Autowired
    private RedisCache redisCache;

    @Resource
    private AuthenticationManager authenticationManager;

    public void sendLoginCode(String phonenumber)
    {
        String phone = smsCodeService.normalizePhone(phonenumber);
        SysUser user = selectOptionalLoginUserByPhone(phone);
        if (user != null)
        {
            checkUserStatus(user);
        }
        smsCodeService.sendLoginCode(phone);
    }

    public Map<String, Object> login(String phonenumber, String smsCode, Boolean rememberMe)
    {
        return login(phonenumber, smsCode, rememberMe, false, null);
    }

    public Map<String, Object> login(String phonenumber, String smsCode, Boolean rememberMe,
                                     Boolean appClient, String trustedDeviceId)
    {
        return login(phonenumber, smsCode, rememberMe, appClient, trustedDeviceId, null);
    }

    public Map<String, Object> login(String phonenumber, String smsCode, Boolean rememberMe,
                                     Boolean appClient, String trustedDeviceId, TrustedDeviceCandidateBody candidate)
    {
        String phone = smsCodeService.normalizePhone(phonenumber);
        smsCodeService.validateLoginCode(phone, smsCode);

        SysUser user = selectOptionalLoginUserByPhone(phone);
        if (user == null)
        {
            Map<String, String> ticketData = new HashMap<>();
            ticketData.put("phonenumber", phone);

            Map<String, Object> result = new HashMap<>();
            result.put("bindRequired", true);
            result.put("bindTicket", createBindTicket(ticketData));
            result.put("phonenumber", phone);
            return result;
        }

        checkUserStatus(user);
        TrustedDevice loginDevice = trustedDeviceLoginGuard.checkAppLoginDevice(user.getUserId(), appClient, trustedDeviceId, candidate);

        AsyncManager.me().execute(AsyncFactory.recordLogininfor(user.getUserName(), Constants.LOGIN_SUCCESS,
                MessageUtils.message("user.login.success")));
        userService.updateLoginInfo(user.getUserId(), IpUtils.getIpAddr(), DateUtils.getNowDate());

        LoginUser loginUser = new LoginUser(user.getUserId(), user.getDeptId(), user,
                permissionService.getMenuPermission(user));
        Map<String, Object> tokenResult = tokenService.createToken(loginUser, Boolean.TRUE.equals(rememberMe));
        tokenResult.put("trustedDeviceId", loginDevice == null ? null : loginDevice.getDeviceId());
        tokenResult.put("trustedDeviceStatus", loginDevice == null ? null : loginDevice.getStatus());
        tokenResult.put("trustedDeviceRecovered", loginDevice != null && loginDevice.getRecoverFromDeviceId() != null);
        tokenResult.put("trustedPrimaryBindRequired",
                trustedDeviceLoginGuard.requiresPrimaryBindAfterLogin(user.getUserId(), appClient));
        return tokenResult;
    }

    @Transactional
    public Map<String, Object> bindFirstLogin(String ticket, String username, String password, Boolean rememberMe)
    {
        return bindFirstLogin(ticket, username, password, rememberMe, false, null, null);
    }

    @Transactional
    public Map<String, Object> bindFirstLogin(String ticket, String username, String password, Boolean rememberMe,
                                             Boolean appClient, String trustedDeviceId,
                                             TrustedDeviceCandidateBody candidate)
    {
        Map<String, String> ticketData = getBindTicket(ticket);
        String phone = smsCodeService.normalizePhone(ticketData.get("phonenumber"));
        smsCodeService.assertPhone(phone);

        if (userMapper.countUserByPhonenumber(phone) > 0)
        {
            throw new ServiceException("该手机号已绑定员工账号，请直接使用短信登录");
        }

        LoginUser loginUser = authenticate(username, password);
        TrustedDevice loginDevice = trustedDeviceLoginGuard.checkAppLoginDevice(loginUser.getUserId(), appClient, trustedDeviceId, candidate);
        SysUser user = userMapper.selectUserById(loginUser.getUserId());
        checkUserStatus(user);
        if (StringUtils.isNotEmpty(user.getPhonenumber()))
        {
            throw new ServiceException("该员工账号已绑定手机号，请使用已绑定手机号登录");
        }

        SysUser update = new SysUser();
        update.setUserId(user.getUserId());
        update.setPhonenumber(phone);
        if (userMapper.updateUser(update) <= 0)
        {
            throw new ServiceException("手机号绑定失败，请稍后再试");
        }
        deleteBindTicket(ticket);

        user.setPhonenumber(phone);
        loginUser.setUser(user);

        AsyncManager.me().execute(AsyncFactory.recordLogininfor(user.getUserName(), Constants.LOGIN_SUCCESS,
                MessageUtils.message("user.login.success")));
        userService.updateLoginInfo(user.getUserId(), IpUtils.getIpAddr(), DateUtils.getNowDate());

        Map<String, Object> tokenResult = tokenService.createToken(loginUser, Boolean.TRUE.equals(rememberMe));
        tokenResult.put("trustedDeviceId", loginDevice == null ? null : loginDevice.getDeviceId());
        tokenResult.put("trustedDeviceStatus", loginDevice == null ? null : loginDevice.getStatus());
        tokenResult.put("trustedDeviceRecovered", loginDevice != null && loginDevice.getRecoverFromDeviceId() != null);
        tokenResult.put("trustedPrimaryBindRequired",
                trustedDeviceLoginGuard.requiresPrimaryBindAfterLogin(user.getUserId(), appClient));
        tokenResult.put("bindRequired", false);
        return tokenResult;
    }

    public SysUser verifyLoginUserBySmsCode(String phonenumber, String smsCode)
    {
        String phone = smsCodeService.normalizePhone(phonenumber);
        smsCodeService.validateLoginCode(phone, smsCode);

        SysUser user = selectLoginUserByPhone(phone);
        checkUserStatus(user);
        return user;
    }

    private SysUser selectOptionalLoginUserByPhone(String phonenumber)
    {
        smsCodeService.assertPhone(phonenumber);
        int count = userMapper.countUserByPhonenumber(phonenumber);
        if (count > 1)
        {
            throw new ServiceException("手机号绑定了多个员工账号，请联系管理员处理");
        }
        return userMapper.selectUserByPhonenumber(phonenumber);
    }

    private SysUser selectLoginUserByPhone(String phonenumber)
    {
        SysUser user = selectOptionalLoginUserByPhone(phonenumber);
        if (StringUtils.isNull(user))
        {
            throw new ServiceException("手机号未绑定员工账号");
        }
        return user;
    }

    private LoginUser authenticate(String username, String password)
    {
        if (StringUtils.isEmpty(username) || StringUtils.isEmpty(password))
        {
            throw new ServiceException("请输入员工账号和密码");
        }

        Authentication authentication;
        try
        {
            UsernamePasswordAuthenticationToken authenticationToken = new UsernamePasswordAuthenticationToken(username, password);
            AuthenticationContextHolder.setContext(authenticationToken);
            authentication = authenticationManager.authenticate(authenticationToken);
        }
        catch (BadCredentialsException e)
        {
            throw new ServiceException("员工账号或密码错误");
        }
        catch (Exception e)
        {
            throw new ServiceException(e.getMessage());
        }
        finally
        {
            AuthenticationContextHolder.clearContext();
        }
        return (LoginUser) authentication.getPrincipal();
    }

    private String createBindTicket(Map<String, String> data)
    {
        String ticket = UUID.randomUUID().toString().replace("-", "");
        redisCache.setCacheObject(CacheConstants.SMS_BIND_TICKET_KEY + ticket, data,
                BIND_TICKET_EXPIRE_SECONDS, TimeUnit.SECONDS);
        return ticket;
    }

    private Map<String, String> getBindTicket(String ticket)
    {
        if (StringUtils.isEmpty(ticket))
        {
            throw new ServiceException("绑定票据不能为空，请重新短信验证");
        }
        String key = CacheConstants.SMS_BIND_TICKET_KEY + ticket;
        Map<String, String> data = redisCache.getCacheObject(key);
        if (data == null || StringUtils.isEmpty(data.get("phonenumber")))
        {
            throw new ServiceException("绑定票据已过期，请重新短信验证");
        }
        return data;
    }

    private void deleteBindTicket(String ticket)
    {
        redisCache.deleteObject(CacheConstants.SMS_BIND_TICKET_KEY + ticket);
    }

    private void checkUserStatus(SysUser user)
    {
        if (StringUtils.isNull(user))
        {
            throw new ServiceException("员工账号不存在");
        }
        if (UserStatus.DELETED.getCode().equals(user.getDelFlag()))
        {
            throw new ServiceException("员工账号已被删除，请联系管理员");
        }
        if (UserStatus.DISABLE.getCode().equals(user.getStatus()))
        {
            throw new ServiceException("员工账号已停用，请联系管理员");
        }
    }
}
