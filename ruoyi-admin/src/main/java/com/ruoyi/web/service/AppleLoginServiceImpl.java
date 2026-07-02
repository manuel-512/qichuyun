package com.ruoyi.web.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.constant.CacheConstants;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.core.domain.model.TrustedDeviceCandidateBody;
import com.ruoyi.common.core.redis.RedisCache;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.framework.security.context.AuthenticationContextHolder;
import com.ruoyi.framework.web.service.SmsLoginService;
import com.ruoyi.framework.web.service.SysLoginService;
import com.ruoyi.framework.web.service.TokenService;
import com.ruoyi.framework.web.service.TrustedDeviceLoginGuard;
import com.ruoyi.framework.web.service.UserDetailsServiceImpl;
import com.ruoyi.system.config.AppleLoginProperties;
import com.ruoyi.system.domain.SysUserWechat;
import com.ruoyi.system.domain.TrustedDevice;
import com.ruoyi.system.mapper.SysUserMapper;
import com.ruoyi.system.mapper.SysUserWechatMapper;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwsHeader;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SigningKeyResolverAdapter;
import jakarta.annotation.Resource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigInteger;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.security.KeyFactory;
import java.security.spec.RSAPublicKeySpec;
import java.time.Duration;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * Sign in with Apple login service.
 */
@Service
public class AppleLoginServiceImpl implements IAppleLoginService
{
    private static final String APP_TYPE_APPLE = "APPLE";

    private static final String APPLE_KEYS_URL = "https://appleid.apple.com/auth/keys";

    private static final String APPLE_ISSUER = "https://appleid.apple.com";

    private static final int TICKET_EXPIRE_SECONDS = 300;

    @Autowired
    private AppleLoginProperties appleLoginProperties;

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
    public Map<String, Object> appLogin(String identityToken, String user, String email, String fullName, Boolean rememberMe,
                                        Boolean appClient, String trustedDeviceId,
                                        TrustedDeviceCandidateBody candidate)
    {
        ensureEnabled();
        Map<String, String> identity = verifyIdentity(identityToken, user, email, fullName);
        return loginOrRequireBind(identity, rememberMe, appClient, trustedDeviceId, candidate);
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
        Map<String, String> identity = takeTicket(ticket);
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
        Map<String, String> identity = takeTicket(ticket);
        bindIdentityToUser(identity, user.getUserId());

        Map<String, Object> result = createTokenForUser(user, Boolean.TRUE.equals(rememberMe), appClient, trustedDeviceId, candidate);
        result.put("bindRequired", false);
        return result;
    }

    @Transactional
    protected Map<String, Object> loginOrRequireBind(Map<String, String> identity, Boolean rememberMe,
                                                     Boolean appClient, String trustedDeviceId,
                                                     TrustedDeviceCandidateBody candidate)
    {
        SysUserWechat binding = userWechatMapper.selectByAppOpenid(identity.get("appid"), identity.get("openid"));
        if (binding == null)
        {
            String bindTicket = createTicket(identity);
            Map<String, Object> result = new HashMap<>();
            result.put("bindRequired", true);
            result.put("bindTicket", bindTicket);
            return result;
        }

        SysUser user = selectEnabledUser(binding.getUserId());
        userWechatMapper.updateLastLoginTime(binding.getId());

        Map<String, Object> result = createTokenForUser(user, Boolean.TRUE.equals(rememberMe), appClient, trustedDeviceId, candidate);
        result.put("bindRequired", false);
        return result;
    }

    private Map<String, String> verifyIdentity(String identityToken, String user, String email, String fullName)
    {
        if (StringUtils.isEmpty(identityToken))
        {
            throw new ServiceException("Apple identityToken不能为空");
        }
        if (StringUtils.isEmpty(appleLoginProperties.getBundleId()))
        {
            throw new ServiceException("Apple Bundle ID未配置");
        }

        try
        {
            Claims claims = Jwts.parserBuilder()
                    .requireIssuer(APPLE_ISSUER)
                    .requireAudience(appleLoginProperties.getBundleId())
                    .setSigningKeyResolver(new AppleSigningKeyResolver(loadAppleKeys()))
                    .build()
                    .parseClaimsJws(identityToken)
                    .getBody();

            String subject = claims.getSubject();
            if (StringUtils.isEmpty(subject))
            {
                throw new ServiceException("Apple登录身份无效");
            }
            if (StringUtils.isNotEmpty(user) && !subject.equals(user))
            {
                throw new ServiceException("Apple登录用户不匹配");
            }

            Map<String, String> identity = new HashMap<>();
            identity.put("appType", APP_TYPE_APPLE);
            identity.put("appid", appleLoginProperties.getBundleId());
            identity.put("openid", subject);
            identity.put("unionid", subject);
            identity.put("nickname", StringUtils.isNotEmpty(fullName) ? fullName : email);
            identity.put("avatar", "");
            return identity;
        }
        catch (ServiceException e)
        {
            throw e;
        }
        catch (Exception e)
        {
            throw new ServiceException("Apple登录验证失败");
        }
    }

    private List<JSONObject> loadAppleKeys() throws Exception
    {
        HttpRequest request = HttpRequest.newBuilder(URI.create(APPLE_KEYS_URL))
                .timeout(Duration.ofSeconds(10))
                .GET()
                .build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() < 200 || response.statusCode() >= 300)
        {
            throw new ServiceException("Apple服务暂不可用");
        }
        JSONObject body = JSON.parseObject(response.body());
        return body.getList("keys", JSONObject.class);
    }

    private Key buildPublicKey(JSONObject jwk) throws Exception
    {
        byte[] modulusBytes = Base64.getUrlDecoder().decode(jwk.getString("n"));
        byte[] exponentBytes = Base64.getUrlDecoder().decode(jwk.getString("e"));
        BigInteger modulus = new BigInteger(1, modulusBytes);
        BigInteger exponent = new BigInteger(1, exponentBytes);
        return KeyFactory.getInstance("RSA").generatePublic(new RSAPublicKeySpec(modulus, exponent));
    }

    private class AppleSigningKeyResolver extends SigningKeyResolverAdapter
    {
        private final List<JSONObject> keys;

        AppleSigningKeyResolver(List<JSONObject> keys)
        {
            this.keys = keys;
        }

        @Override
        public Key resolveSigningKey(JwsHeader header, Claims claims)
        {
            String kid = String.valueOf(header.getKeyId());
            String alg = String.valueOf(header.getAlgorithm());
            for (JSONObject key : keys)
            {
                if (kid.equals(key.getString("kid")) && alg.equals(key.getString("alg")))
                {
                    try
                    {
                        return buildPublicKey(key);
                    }
                    catch (Exception e)
                    {
                        throw new ServiceException("Apple公钥解析失败");
                    }
                }
            }
            throw new ServiceException("Apple公钥不匹配");
        }
    }

    private void bindIdentityToUser(Map<String, String> identity, Long userId)
    {
        String appType = identity.get("appType");
        String appid = identity.get("appid");
        String openid = identity.get("openid");
        if (StringUtils.isEmpty(appType) || StringUtils.isEmpty(appid) || StringUtils.isEmpty(openid))
        {
            throw new ServiceException("Apple身份票据无效");
        }

        SysUserWechat existedByOpenid = userWechatMapper.selectByAppOpenid(appid, openid);
        if (existedByOpenid != null && !existedByOpenid.getUserId().equals(userId))
        {
            throw new ServiceException("该Apple账号已绑定其他系统账号");
        }

        SysUserWechat existedByUser = userWechatMapper.selectByUserIdAndAppType(userId, appType);
        if (existedByUser != null && !existedByUser.getOpenid().equals(openid))
        {
            throw new ServiceException("当前系统账号已绑定Apple账号");
        }

        if (existedByOpenid != null)
        {
            existedByOpenid.setUnionid(identity.get("unionid"));
            existedByOpenid.setNickname(identity.get("nickname"));
            existedByOpenid.setAvatar(identity.get("avatar"));
            userWechatMapper.update(existedByOpenid);
            return;
        }

        SysUserWechat binding = new SysUserWechat();
        binding.setUserId(userId);
        binding.setAppType(appType);
        binding.setAppid(appid);
        binding.setOpenid(openid);
        binding.setUnionid(identity.get("unionid"));
        binding.setNickname(identity.get("nickname"));
        binding.setAvatar(identity.get("avatar"));
        userWechatMapper.insert(binding);
    }

    private SysUser selectEnabledUser(Long userId)
    {
        SysUser user = userMapper.selectUserById(userId);
        if (user == null)
        {
            throw new ServiceException("系统账号不存在");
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

    private String createTicket(Map<String, String> data)
    {
        String ticket = UUID.randomUUID().toString().replace("-", "");
        redisCache.setCacheObject(CacheConstants.APPLE_BIND_TICKET_KEY + ticket, data, TICKET_EXPIRE_SECONDS, TimeUnit.SECONDS);
        return ticket;
    }

    private Map<String, String> takeTicket(String ticket)
    {
        if (StringUtils.isEmpty(ticket))
        {
            throw new ServiceException("Apple登录票据不能为空");
        }
        String key = CacheConstants.APPLE_BIND_TICKET_KEY + ticket;
        Map<String, String> data = redisCache.getCacheObject(key);
        redisCache.deleteObject(key);
        if (data == null)
        {
            throw new ServiceException("Apple登录票据已过期，请重新授权");
        }
        return data;
    }

    private void ensureEnabled()
    {
        if (!Boolean.TRUE.equals(appleLoginProperties.getLoginEnabled()))
        {
            throw new ServiceException("Apple登录未启用");
        }
    }
}
