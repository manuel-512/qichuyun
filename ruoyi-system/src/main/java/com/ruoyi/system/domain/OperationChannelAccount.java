package com.ruoyi.system.domain;

import java.util.Date;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 渠道账号对象 operation_channel_account
 *
 * @author 阿然
 */
public class OperationChannelAccount extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;

    /** 渠道类型：wechat_mp/wechat_video/douyin */
    @Excel(name = "渠道类型")
    private String channelType;

    /** 账号名称 */
    @Excel(name = "账号名称")
    private String accountName;

    /** 平台账号ID */
    @Excel(name = "平台账号ID")
    private String accountId;

    /** 应用ID */
    private String appId;

    /** 应用密钥 */
    private String appSecret;

    /** 访问令牌 */
    private String accessToken;

    /** 刷新令牌 */
    private String refreshToken;

    /** 令牌过期时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date tokenExpireTime;

    /** 授权状态（0未授权 1已授权 2失效） */
    @Excel(name = "授权状态", readConverterExp = "0=未授权,1=已授权,2=失效")
    private String authStatus;

    /** 最后同步时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date lastSyncTime;

    /** 最近错误信息 */
    private String lastErrorMsg;

    public Long getId()
    {
        return id;
    }

    public void setId(Long id)
    {
        this.id = id;
    }

    public String getChannelType()
    {
        return channelType;
    }

    public void setChannelType(String channelType)
    {
        this.channelType = channelType;
    }

    public String getAccountName()
    {
        return accountName;
    }

    public void setAccountName(String accountName)
    {
        this.accountName = accountName;
    }

    public String getAccountId()
    {
        return accountId;
    }

    public void setAccountId(String accountId)
    {
        this.accountId = accountId;
    }

    public String getAppId()
    {
        return appId;
    }

    public void setAppId(String appId)
    {
        this.appId = appId;
    }

    public String getAppSecret()
    {
        return appSecret;
    }

    public void setAppSecret(String appSecret)
    {
        this.appSecret = appSecret;
    }

    public String getAccessToken()
    {
        return accessToken;
    }

    public void setAccessToken(String accessToken)
    {
        this.accessToken = accessToken;
    }

    public String getRefreshToken()
    {
        return refreshToken;
    }

    public void setRefreshToken(String refreshToken)
    {
        this.refreshToken = refreshToken;
    }

    public Date getTokenExpireTime()
    {
        return tokenExpireTime;
    }

    public void setTokenExpireTime(Date tokenExpireTime)
    {
        this.tokenExpireTime = tokenExpireTime;
    }

    public String getAuthStatus()
    {
        return authStatus;
    }

    public void setAuthStatus(String authStatus)
    {
        this.authStatus = authStatus;
    }

    public Date getLastSyncTime()
    {
        return lastSyncTime;
    }

    public void setLastSyncTime(Date lastSyncTime)
    {
        this.lastSyncTime = lastSyncTime;
    }

    public String getLastErrorMsg()
    {
        return lastErrorMsg;
    }

    public void setLastErrorMsg(String lastErrorMsg)
    {
        this.lastErrorMsg = lastErrorMsg;
    }
}
