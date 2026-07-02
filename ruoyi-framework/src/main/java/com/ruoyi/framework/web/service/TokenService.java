package com.ruoyi.framework.web.service;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import com.ruoyi.common.constant.CacheConstants;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.core.redis.RedisCache;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.ServletUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.common.utils.http.UserAgentUtils;
import com.ruoyi.common.utils.ip.AddressUtils;
import com.ruoyi.common.utils.ip.IpUtils;
import com.ruoyi.common.utils.uuid.IdUtils;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import java.security.Key;

/**
 * token验证处理
 * 
 * @author ruoyi
 */
@Component
public class TokenService
{
    private static final Logger log = LoggerFactory.getLogger(TokenService.class);

    // 令牌自定义标识
    @Value("${token.header}")
    private String header;

    // 令牌秘钥
    @Value("${token.secret}")
    private String secret;

    // 令牌有效期（默认30分钟）
    @Value("${token.expireTime}")
    private int expireTime;

    // 刷新令牌有效期（默认7天）
    @Value("${token.refreshExpireTime:10080}")
    private int refreshExpireTime;

    // 记住我刷新令牌有效期（默认30天）
    @Value("${token.rememberMeRefreshExpireTime:43200}")
    private int rememberMeRefreshExpireTime;

    protected static final long MILLIS_SECOND = 1000;

    protected static final long MILLIS_MINUTE = 60 * MILLIS_SECOND;

    private static final Long MILLIS_MINUTE_TWENTY = 20 * 60 * 1000L;

    @Autowired
    private RedisCache redisCache;

    @Autowired
    private TrustedDeviceLoginGuard trustedDeviceLoginGuard;

    /**
     * 获取用户身份信息
     * 
     * @return 用户信息
     */
    public LoginUser getLoginUser(HttpServletRequest request)
    {
        // 获取请求携带的令牌
        String token = getToken(request);
        if (StringUtils.isNotEmpty(token))
        {
            try
            {
                Claims claims = parseToken(token);
                // 解析对应的权限以及用户信息
                String uuid = (String) claims.get(Constants.LOGIN_USER_KEY);
                String userKey = getTokenKey(uuid);
                LoginUser user = redisCache.getCacheObject(userKey);
                return user;
            }
            catch (Exception e)
            {
                log.error("获取用户信息异常'{}'", e.getMessage());
            }
        }
        return null;
    }

    /**
     * 设置用户身份信息
     */
    public void setLoginUser(LoginUser loginUser)
    {
        if (StringUtils.isNotNull(loginUser) && StringUtils.isNotEmpty(loginUser.getToken()))
        {
            refreshToken(loginUser);
            refreshRefreshToken(loginUser);
        }
    }

    /**
     * 删除用户身份信息
     */
    public void delLoginUser(String token)
    {
        if (StringUtils.isNotEmpty(token))
        {
            String userKey = getTokenKey(token);
            redisCache.deleteObject(userKey);
        }
    }

    /**
     * 删除用户身份信息
     */
    public void delLoginUser(LoginUser loginUser)
    {
        if (StringUtils.isNull(loginUser))
        {
            return;
        }
        delLoginUser(loginUser.getToken());
        delRefreshToken(loginUser.getRefreshToken());
    }

    /**
     * 删除刷新令牌
     */
    public void delRefreshToken(String refreshToken)
    {
        if (StringUtils.isNotEmpty(refreshToken))
        {
            redisCache.deleteObject(getRefreshTokenKey(refreshToken));
        }
    }

    /**
     * 创建令牌
     * 
     * @param loginUser 用户信息
     * @return 令牌
     */
    public Map<String, Object> createToken(LoginUser loginUser, boolean rememberMe)
    {
        String token = IdUtils.fastUUID();
        String refreshToken = IdUtils.fastUUID();
        loginUser.setToken(token);
        loginUser.setRefreshToken(refreshToken);
        loginUser.setRememberMe(rememberMe);
        setUserAgent(loginUser);
        refreshToken(loginUser);
        refreshRefreshToken(loginUser);

        Map<String, Object> claims = new HashMap<>();
        claims.put(Constants.LOGIN_USER_KEY, token);
        claims.put(Constants.JWT_USERNAME, loginUser.getUsername());
        Map<String, Object> tokenResult = new HashMap<>();
        tokenResult.put(Constants.TOKEN, createToken(claims));
        tokenResult.put(Constants.REFRESH_TOKEN, refreshToken);
        tokenResult.put(Constants.REMEMBER_ME, rememberMe);
        return tokenResult;
    }

    /**
     * 刷新访问令牌
     *
     * @param refreshToken 刷新令牌
     * @return 新令牌
     */
    public Map<String, Object> refreshTokenPair(String refreshToken)
    {
        return refreshTokenPair(refreshToken, false, null);
    }

    public Map<String, Object> refreshTokenPair(String refreshToken, Boolean appClient, String trustedDeviceId)
    {
        if (StringUtils.isEmpty(refreshToken))
        {
            throw new ServiceException("刷新令牌不能为空");
        }
        String refreshTokenKey = getRefreshTokenKey(refreshToken);
        LoginUser loginUser = redisCache.getCacheObject(refreshTokenKey);
        if (StringUtils.isNull(loginUser))
        {
            throw new ServiceException("登录状态已失效，请重新登录");
        }
        trustedDeviceLoginGuard.checkAppRefreshDevice(loginUser.getUserId(), appClient, trustedDeviceId);

        String oldAccessToken = loginUser.getToken();
        String newAccessToken = IdUtils.fastUUID();
        String newRefreshToken = IdUtils.fastUUID();
        loginUser.setToken(newAccessToken);
        loginUser.setRefreshToken(newRefreshToken);
        setUserAgent(loginUser);
        refreshToken(loginUser);
        refreshRefreshToken(loginUser);

        delRefreshToken(refreshToken);
        if (StringUtils.isNotEmpty(oldAccessToken))
        {
            delLoginUser(oldAccessToken);
        }

        Map<String, Object> claims = new HashMap<>();
        claims.put(Constants.LOGIN_USER_KEY, newAccessToken);
        claims.put(Constants.JWT_USERNAME, loginUser.getUsername());

        Map<String, Object> tokenResult = new HashMap<>();
        tokenResult.put(Constants.TOKEN, createToken(claims));
        tokenResult.put(Constants.REFRESH_TOKEN, newRefreshToken);
        tokenResult.put(Constants.REMEMBER_ME, Boolean.TRUE.equals(loginUser.getRememberMe()));
        tokenResult.put("trustedPrimaryBindRequired",
                trustedDeviceLoginGuard.requiresPrimaryBindAfterLogin(loginUser.getUserId(), appClient));
        return tokenResult;
    }

    /**
     * 验证令牌有效期，相差不足20分钟，自动刷新缓存
     * 
     * @param loginUser 登录信息
     * @return 令牌
     */
    public void verifyToken(LoginUser loginUser)
    {
        long expireTime = loginUser.getExpireTime();
        long currentTime = System.currentTimeMillis();
        if (expireTime - currentTime <= MILLIS_MINUTE_TWENTY)
        {
            refreshToken(loginUser);
        }
    }

    /**
     * 刷新令牌有效期
     * 
     * @param loginUser 登录信息
     */
    public void refreshToken(LoginUser loginUser)
    {
        loginUser.setLoginTime(System.currentTimeMillis());
        loginUser.setExpireTime(loginUser.getLoginTime() + expireTime * MILLIS_MINUTE);
        // 根据uuid将loginUser缓存
        String userKey = getTokenKey(loginUser.getToken());
        redisCache.setCacheObject(userKey, loginUser, expireTime, TimeUnit.MINUTES);
    }

    /**
     * 刷新刷新令牌有效期
     *
     * @param loginUser 登录信息
     */
    public void refreshRefreshToken(LoginUser loginUser)
    {
        if (StringUtils.isNull(loginUser) || StringUtils.isEmpty(loginUser.getRefreshToken()))
        {
            return;
        }
        String refreshTokenKey = getRefreshTokenKey(loginUser.getRefreshToken());
        redisCache.setCacheObject(refreshTokenKey, loginUser, (int) getRefreshExpireMinutes(loginUser), TimeUnit.MINUTES);
    }

    /**
     * 设置用户代理信息
     * 
     * @param loginUser 登录信息
     */
    public void setUserAgent(LoginUser loginUser)
    {
        String userAgent = ServletUtils.getRequest().getHeader("User-Agent");
        String ip = IpUtils.getIpAddr();
        loginUser.setIpaddr(ip);
        loginUser.setLoginLocation(AddressUtils.getRealAddressByIP(ip));
        loginUser.setBrowser(UserAgentUtils.getBrowser(userAgent));
        loginUser.setOs(UserAgentUtils.getOperatingSystem(userAgent));
    }

    /**
     * 获取签名密钥
     */
    private Key getSigningKey()
    {
        byte[] keyBytes = Decoders.BASE64.decode(secret);
        return Keys.hmacShaKeyFor(keyBytes);
    }

    /**
     * 从数据声明生成令牌
     *
     * @param claims 数据声明
     * @return 令牌
     */
    private String createToken(Map<String, Object> claims)
    {
        String token = Jwts.builder()
                .setClaims(claims)
                .signWith(getSigningKey(), SignatureAlgorithm.HS512).compact();
        return token;
    }

    /**
     * 从令牌中获取数据声明
     *
     * @param token 令牌
     * @return 数据声明
     */
    private Claims parseToken(String token)
    {
        return Jwts.parserBuilder()
                .setSigningKey(getSigningKey())
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    /**
     * 从令牌中获取用户名
     *
     * @param token 令牌
     * @return 用户名
     */
    public String getUsernameFromToken(String token)
    {
        Claims claims = parseToken(token);
        return claims.getSubject();
    }

    /**
     * 获取请求token
     *
     * @param request
     * @return token
     */
    private String getToken(HttpServletRequest request)
    {
        String token = request.getHeader(header);
        if (StringUtils.isNotEmpty(token) && token.startsWith(Constants.TOKEN_PREFIX))
        {
            token = token.replace(Constants.TOKEN_PREFIX, "");
        }
        return token;
    }

    private String getTokenKey(String uuid)
    {
        return CacheConstants.LOGIN_TOKEN_KEY + uuid;
    }

    private String getRefreshTokenKey(String refreshToken)
    {
        return CacheConstants.REFRESH_TOKEN_KEY + refreshToken;
    }

    private long getRefreshExpireMinutes(LoginUser loginUser)
    {
        return Boolean.TRUE.equals(loginUser.getRememberMe()) ? rememberMeRefreshExpireTime : refreshExpireTime;
    }
}
