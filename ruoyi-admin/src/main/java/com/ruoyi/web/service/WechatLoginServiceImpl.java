package com.ruoyi.web.service;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import jakarta.annotation.Resource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.constant.CacheConstants;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.core.domain.model.TrustedDeviceCandidateBody;
import com.ruoyi.common.core.redis.RedisCache;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.common.utils.uuid.IdUtils;
import com.ruoyi.framework.security.context.AuthenticationContextHolder;
import com.ruoyi.framework.web.service.SmsLoginService;
import com.ruoyi.framework.web.service.SysLoginService;
import com.ruoyi.framework.web.service.TokenService;
import com.ruoyi.framework.web.service.TrustedDeviceLoginGuard;
import com.ruoyi.framework.web.service.UserDetailsServiceImpl;
import com.ruoyi.system.config.WechatProperties;
import com.ruoyi.system.domain.SysUserWechat;
import com.ruoyi.system.domain.TrustedDevice;
import com.ruoyi.system.mapper.SysUserMapper;
import com.ruoyi.system.mapper.SysUserWechatMapper;

/**
 * 微信开放平台登录服务实现类
 */
@Service
public class WechatLoginServiceImpl implements IWechatLoginService
{
    public static final String APP_TYPE_WEB = "WEB";

    public static final String APP_TYPE_APP = "APP";

    private static final int STATE_EXPIRE_SECONDS = 300;

    private static final int TICKET_EXPIRE_SECONDS = 300;

    private static final String WECHAT_TOKEN_URL = "https://api.weixin.qq.com/sns/oauth2/access_token";

    private static final String WECHAT_USERINFO_URL = "https://api.weixin.qq.com/sns/userinfo";

    @Autowired
    private WechatProperties wechatProperties;

    @Autowired
    private RedisCache redisCache;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private SysUserMapper userMapper;

    @Autowired
    private SysUserWechatMapper userWechatMapper;

    @Autowired
    private UserDetailsServiceImpl userDetailsService;

    @Autowired
    private SysLoginService loginService;

    @Autowired
    private SmsLoginService smsLoginService;

    @Autowired
    private TrustedDeviceLoginGuard trustedDeviceLoginGuard;

    @Resource
    private AuthenticationManager authenticationManager;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(8))
            .build();

    @Override
    public String buildWebLoginUrl(String mode, String redirect)
    {
        ensureEnabled();
        if (StringUtils.isEmpty(wechatProperties.getWebAppId()) || StringUtils.isEmpty(wechatProperties.getWebRedirectUri()))
        {
            throw new ServiceException("微信网站应用配置未完成");
        }

        String state = IdUtils.fastUUID();
        Map<String, String> stateData = new HashMap<>();
        stateData.put("mode", valueOrDefault(mode, "login"));
        stateData.put("redirect", valueOrDefault(redirect, "/"));
        redisCache.setCacheObject(CacheConstants.WECHAT_OAUTH_STATE_KEY + state, stateData,
                STATE_EXPIRE_SECONDS, TimeUnit.SECONDS);

        return "https://open.weixin.qq.com/connect/qrconnect"
                + "?appid=" + encode(wechatProperties.getWebAppId())
                + "&redirect_uri=" + encode(wechatProperties.getWebRedirectUri())
                + "&response_type=code"
                + "&scope=snsapi_login"
                + "&state=" + encode(state)
                + "#wechat_redirect";
    }

    @Override
    public String handleWebCallback(String code, String state)
    {
        if (StringUtils.isEmpty(code) || StringUtils.isEmpty(state))
        {
            return buildFrontendRedirect(null, null, null, "微信回调参数缺失");
        }

        String stateKey = CacheConstants.WECHAT_OAUTH_STATE_KEY + state;
        Map<String, String> stateData = redisCache.getCacheObject(stateKey);
        redisCache.deleteObject(stateKey);
        if (stateData == null)
        {
            return buildFrontendRedirect(null, null, null, "微信登录状态已过期，请重新扫码");
        }

        try
        {
            Map<String, String> identity = exchangeCode(APP_TYPE_WEB, code);
            identity.put("mode", valueOrDefault(stateData.get("mode"), "login"));
            identity.put("redirect", valueOrDefault(stateData.get("redirect"), "/"));
            String ticket = createTicket(CacheConstants.WECHAT_LOGIN_TICKET_KEY, identity);
            return buildFrontendRedirect(ticket, identity.get("mode"), identity.get("redirect"), null);
        }
        catch (ServiceException e)
        {
            return buildFrontendRedirect(null, stateData.get("mode"), stateData.get("redirect"), e.getMessage());
        }
    }

    @Override
    public Map<String, Object> appLogin(String code, Boolean rememberMe, Boolean appClient, String trustedDeviceId,
                                        TrustedDeviceCandidateBody candidate)
    {
        ensureEnabled();
        Map<String, String> identity = exchangeCode(APP_TYPE_APP, code);
        return loginOrRequireBind(identity, rememberMe, appClient, trustedDeviceId, candidate);
    }

    @Override
    @Transactional
    public void bindCurrentAppUser(String code, Long userId)
    {
        ensureEnabled();
        Map<String, String> identity = exchangeCode(APP_TYPE_APP, code);
        bindIdentityToUser(identity, userId);
    }

    @Override
    public Map<String, Object> consumeLoginTicket(String ticket, Boolean rememberMe)
    {
        Map<String, String> identity = takeTicket(CacheConstants.WECHAT_LOGIN_TICKET_KEY, ticket);
        return loginOrRequireBind(identity, rememberMe, false, null, null);
    }

    @Override
    @Transactional
    public Map<String, Object> bindByTicket(String ticket, String username, String password, Boolean rememberMe,
                                            Boolean appClient, String trustedDeviceId,
                                            TrustedDeviceCandidateBody candidate)
    {
        if (StringUtils.isEmpty(username) || StringUtils.isEmpty(password))
        {
            throw new ServiceException("请输入系统账号和密码");
        }

        LoginUser loginUser = authenticate(username, password);
        TrustedDevice loginDevice = trustedDeviceLoginGuard.checkAppLoginDevice(loginUser.getUserId(), appClient, trustedDeviceId, candidate);
        Map<String, String> identity = takeTicket(CacheConstants.WECHAT_BIND_TICKET_KEY, ticket);
        bindIdentityToUser(identity, loginUser.getUserId());
        loginService.recordLoginInfo(loginUser.getUserId());

        Map<String, Object> result = tokenService.createToken(loginUser, Boolean.TRUE.equals(rememberMe));
        loginService.appendTrustedDeviceResult(result, loginDevice);
        loginService.appendTrustedPrimaryBindResult(result, loginUser.getUserId(), appClient);
        result.put("bindRequired", false);
        return result;
    }

    @Override
    @Transactional
    public Map<String, Object> bindBySmsTicket(String ticket, String phonenumber, String smsCode, Boolean rememberMe,
                                               Boolean appClient, String trustedDeviceId,
                                               TrustedDeviceCandidateBody candidate)
    {
        if (StringUtils.isEmpty(phonenumber) || StringUtils.isEmpty(smsCode))
        {
            throw new ServiceException("请输入手机号和短信验证码");
        }

        SysUser user = smsLoginService.verifyLoginUserBySmsCode(phonenumber, smsCode);
        Map<String, String> identity = takeTicket(CacheConstants.WECHAT_BIND_TICKET_KEY, ticket);
        bindIdentityToUser(identity, user.getUserId());

        Map<String, Object> result = createTokenForUser(user, Boolean.TRUE.equals(rememberMe), appClient, trustedDeviceId, candidate);
        result.put("bindRequired", false);
        return result;
    }

    @Override
    @Transactional
    public void bindCurrentUser(String ticket, Long userId)
    {
        Map<String, String> identity = takeTicket(CacheConstants.WECHAT_LOGIN_TICKET_KEY, ticket);
        bindIdentityToUser(identity, userId);
    }

    @Override
    @Transactional
    public boolean unbindWechat(Long userId, String appType)
    {
        if (StringUtils.isEmpty(appType))
        {
            return userWechatMapper.deleteByUserId(userId) > 0;
        }
        return userWechatMapper.deleteByUserIdAndAppType(userId, appType) > 0;
    }

    @Override
    public Map<String, Object> getBindStatus(Long userId)
    {
        Map<String, Object> result = new HashMap<>();
        List<SysUserWechat> bindings = userWechatMapper.selectByUserId(userId);
        result.put("bindStatus", bindings.isEmpty() ? "0" : "1");
        result.put("bindStatusText", bindings.isEmpty() ? "未绑定" : "已绑定");
        result.put("bindings", bindings);
        SysUserWechat webBinding = userWechatMapper.selectByUserIdAndAppType(userId, APP_TYPE_WEB);
        SysUserWechat appBinding = userWechatMapper.selectByUserIdAndAppType(userId, APP_TYPE_APP);
        result.put("webBound", webBinding != null);
        result.put("appBound", appBinding != null);
        SysUserWechat displayBinding = webBinding != null ? webBinding : appBinding;
        if (displayBinding == null && !bindings.isEmpty())
        {
            displayBinding = bindings.get(0);
        }
        if (displayBinding != null)
        {
            result.put("nickname", displayBinding.getNickname());
            result.put("avatar", displayBinding.getAvatar());
            result.put("bindTime", displayBinding.getBindTime());
        }
        return result;
    }

    @Override
    public Map<String, Object> getWechatConfig()
    {
        Map<String, Object> config = new HashMap<>();
        config.put("enabled", wechatProperties.getLoginEnabled());
        config.put("webEnabled", StringUtils.isNotEmpty(wechatProperties.getWebAppId()));
        config.put("appEnabled", StringUtils.isNotEmpty(wechatProperties.getMobileAppId()));
        config.put("qrcodeExpire", wechatProperties.getQrcodeExpire());
        return config;
    }

    @Transactional
    protected Map<String, Object> loginOrRequireBind(Map<String, String> identity, Boolean rememberMe,
                                                     Boolean appClient, String trustedDeviceId,
                                                     TrustedDeviceCandidateBody candidate)
    {
        SysUser user = resolveBoundUser(identity);
        if (user == null)
        {
            String bindTicket = createTicket(CacheConstants.WECHAT_BIND_TICKET_KEY, identity);
            Map<String, Object> result = new HashMap<>();
            result.put("bindRequired", true);
            result.put("bindTicket", bindTicket);
            return result;
        }

        SysUserWechat binding = userWechatMapper.selectByAppOpenid(identity.get("appid"), identity.get("openid"));
        if (binding != null)
        {
            userWechatMapper.updateLastLoginTime(binding.getId());
        }

        Map<String, Object> result = createTokenForUser(user, Boolean.TRUE.equals(rememberMe), appClient, trustedDeviceId, candidate);
        result.put("bindRequired", false);
        return result;
    }

    private SysUser resolveBoundUser(Map<String, String> identity)
    {
        SysUserWechat binding = userWechatMapper.selectByAppOpenid(identity.get("appid"), identity.get("openid"));
        if (binding != null)
        {
            return selectEnabledUser(binding.getUserId());
        }

        String unionid = identity.get("unionid");
        if (StringUtils.isEmpty(unionid))
        {
            return null;
        }

        SysUserWechat unionBinding = userWechatMapper.selectFirstByUnionid(unionid);
        if (unionBinding == null)
        {
            return null;
        }

        SysUser user = selectEnabledUser(unionBinding.getUserId());
        if (user != null)
        {
            bindIdentityToUser(identity, user.getUserId());
        }
        return user;
    }

    private SysUser selectEnabledUser(Long userId)
    {
        SysUser user = userMapper.selectUserById(userId);
        if (user == null)
        {
            return null;
        }
        if ("1".equals(user.getStatus()))
        {
            throw new ServiceException("账号已停用，请联系管理员");
        }
        return user;
    }

    private Map<String, Object> createTokenForUser(SysUser user, boolean rememberMe)
    {
        return createTokenForUser(user, rememberMe, false, null, null);
    }

    private Map<String, Object> createTokenForUser(SysUser user, boolean rememberMe,
                                                   Boolean appClient, String trustedDeviceId,
                                                   TrustedDeviceCandidateBody candidate)
    {
        LoginUser loginUser = (LoginUser) userDetailsService.createLoginUser(user);
        TrustedDevice loginDevice = trustedDeviceLoginGuard.checkAppLoginDevice(loginUser.getUserId(), appClient, trustedDeviceId, candidate);
        loginService.recordLoginInfo(loginUser.getUserId());
        Map<String, Object> result = tokenService.createToken(loginUser, rememberMe);
        loginService.appendTrustedDeviceResult(result, loginDevice);
        loginService.appendTrustedPrimaryBindResult(result, loginUser.getUserId(), appClient);
        return result;
    }

    private LoginUser authenticate(String username, String password)
    {
        Authentication authentication;
        try
        {
            UsernamePasswordAuthenticationToken authenticationToken = new UsernamePasswordAuthenticationToken(username, password);
            AuthenticationContextHolder.setContext(authenticationToken);
            authentication = authenticationManager.authenticate(authenticationToken);
        }
        catch (BadCredentialsException e)
        {
            throw new ServiceException("账号或密码错误");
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

    private void bindIdentityToUser(Map<String, String> identity, Long userId)
    {
        String appType = identity.get("appType");
        String appid = identity.get("appid");
        String openid = identity.get("openid");
        if (StringUtils.isEmpty(appType) || StringUtils.isEmpty(appid) || StringUtils.isEmpty(openid))
        {
            throw new ServiceException("微信身份票据无效");
        }

        SysUserWechat existedByOpenid = userWechatMapper.selectByAppOpenid(appid, openid);
        if (existedByOpenid != null && !existedByOpenid.getUserId().equals(userId))
        {
            throw new ServiceException("该微信账号已绑定其他系统账号");
        }

        SysUserWechat existedByUser = userWechatMapper.selectByUserIdAndAppType(userId, appType);
        if (existedByUser != null && !existedByUser.getOpenid().equals(openid))
        {
            throw new ServiceException("当前系统账号已绑定该端微信，请先解绑");
        }

        if (existedByOpenid != null)
        {
            existedByOpenid.setUnionid(identity.get("unionid"));
            existedByOpenid.setNickname(identity.get("nickname"));
            existedByOpenid.setAvatar(identity.get("avatar"));
            userWechatMapper.update(existedByOpenid);
            return;
        }

        SysUserWechat userWechat = new SysUserWechat();
        userWechat.setUserId(userId);
        userWechat.setAppType(appType);
        userWechat.setAppid(appid);
        userWechat.setOpenid(openid);
        userWechat.setUnionid(identity.get("unionid"));
        userWechat.setNickname(identity.get("nickname"));
        userWechat.setAvatar(identity.get("avatar"));
        userWechatMapper.insert(userWechat);
    }

    private Map<String, String> exchangeCode(String appType, String code)
    {
        if (StringUtils.isEmpty(code))
        {
            throw new ServiceException("微信授权code不能为空");
        }

        String appid = APP_TYPE_APP.equals(appType) ? wechatProperties.getMobileAppId() : wechatProperties.getWebAppId();
        String secret = APP_TYPE_APP.equals(appType) ? wechatProperties.getMobileAppSecret() : wechatProperties.getWebAppSecret();
        if (StringUtils.isEmpty(appid) || StringUtils.isEmpty(secret))
        {
            throw new ServiceException("微信" + (APP_TYPE_APP.equals(appType) ? "移动应用" : "网站应用") + "配置未完成");
        }

        String tokenUrl = WECHAT_TOKEN_URL
                + "?appid=" + encode(appid)
                + "&secret=" + encode(secret)
                + "&code=" + encode(code)
                + "&grant_type=authorization_code";
        JSONObject tokenJson = requestJson(tokenUrl);
        if (tokenJson.containsKey("errcode"))
        {
            throw new ServiceException("微信授权失败：" + tokenJson.getString("errmsg"));
        }

        Map<String, String> identity = new HashMap<>();
        identity.put("appType", appType);
        identity.put("appid", appid);
        identity.put("openid", tokenJson.getString("openid"));
        identity.put("unionid", tokenJson.getString("unionid"));

        enrichUserInfo(identity, tokenJson.getString("access_token"));
        return identity;
    }

    private void enrichUserInfo(Map<String, String> identity, String accessToken)
    {
        if (StringUtils.isEmpty(accessToken) || StringUtils.isEmpty(identity.get("openid")))
        {
            return;
        }
        try
        {
            String userInfoUrl = WECHAT_USERINFO_URL
                    + "?access_token=" + encode(accessToken)
                    + "&openid=" + encode(identity.get("openid"))
                    + "&lang=zh_CN";
            JSONObject userInfo = requestJson(userInfoUrl);
            if (!userInfo.containsKey("errcode"))
            {
                identity.put("nickname", userInfo.getString("nickname"));
                identity.put("avatar", userInfo.getString("headimgurl"));
                if (StringUtils.isEmpty(identity.get("unionid")))
                {
                    identity.put("unionid", userInfo.getString("unionid"));
                }
            }
        }
        catch (Exception ignored)
        {
            // 昵称头像不是登录必需信息，失败时不阻断登录。
        }
    }

    private JSONObject requestJson(String url)
    {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(10))
                .GET()
                .build();
        try
        {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() < 200 || response.statusCode() >= 300)
            {
                throw new ServiceException("微信服务暂不可用");
            }
            return JSON.parseObject(response.body());
        }
        catch (IOException e)
        {
            throw new ServiceException("连接微信服务失败");
        }
        catch (InterruptedException e)
        {
            Thread.currentThread().interrupt();
            throw new ServiceException("微信授权请求被中断");
        }
    }

    private String createTicket(String keyPrefix, Map<String, String> data)
    {
        String ticket = UUID.randomUUID().toString().replace("-", "");
        redisCache.setCacheObject(keyPrefix + ticket, data, TICKET_EXPIRE_SECONDS, TimeUnit.SECONDS);
        return ticket;
    }

    private Map<String, String> takeTicket(String keyPrefix, String ticket)
    {
        if (StringUtils.isEmpty(ticket))
        {
            throw new ServiceException("微信登录票据不能为空");
        }
        String key = keyPrefix + ticket;
        Map<String, String> data = redisCache.getCacheObject(key);
        redisCache.deleteObject(key);
        if (data == null)
        {
            throw new ServiceException("微信登录票据已过期，请重新授权");
        }
        return data;
    }

    private String buildFrontendRedirect(String ticket, String mode, String redirect, String error)
    {
        String callbackUri = wechatProperties.getWebFrontendCallbackUri();
        if (StringUtils.isEmpty(callbackUri))
        {
            callbackUri = "/";
        }

        StringBuilder url = new StringBuilder(callbackUri);
        url.append(callbackUri.contains("?") ? "&" : "?");
        if (StringUtils.isNotEmpty(error))
        {
            url.append("error=").append(encode(error));
        }
        else
        {
            url.append("ticket=").append(encode(ticket));
        }
        url.append("&mode=").append(encode(valueOrDefault(mode, "login")));
        url.append("&redirect=").append(encode(valueOrDefault(redirect, "/")));
        return url.toString();
    }

    private void ensureEnabled()
    {
        if (!Boolean.TRUE.equals(wechatProperties.getLoginEnabled()))
        {
            throw new ServiceException("微信登录未启用");
        }
    }

    private String encode(String value)
    {
        return URLEncoder.encode(valueOrDefault(value, ""), StandardCharsets.UTF_8);
    }

    private String valueOrDefault(String value, String defaultValue)
    {
        return StringUtils.isEmpty(value) ? defaultValue : value;
    }
}
