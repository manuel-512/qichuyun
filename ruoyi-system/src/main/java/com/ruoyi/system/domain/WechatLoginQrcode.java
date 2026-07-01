package com.ruoyi.system.domain;

import java.util.Date;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.fasterxml.jackson.annotation.JsonFormat;

/**
 * 微信扫码登录二维码临时状态对象 sys_wechat_login_qrcode
 * 
 * @author ruoyi
 */
public class WechatLoginQrcode
{
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;

    /** 场景码（二维码标识） */
    private String sceneCode;

    /** 二维码图片URL */
    private String qrCodeUrl;

    /** 状态（0-待扫描 1-已扫描 2-已确认 3-已过期） */
    private String status;

    /** 微信OpenID */
    private String openid;

    /** 绑定的用户ID */
    private Long userId;

    /** 创建时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;

    /** 过期时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date expireTime;

    /** 更新时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date updateTime;

    public Long getId()
    {
        return id;
    }

    public void setId(Long id)
    {
        this.id = id;
    }

    public String getSceneCode()
    {
        return sceneCode;
    }

    public void setSceneCode(String sceneCode)
    {
        this.sceneCode = sceneCode;
    }

    public String getQrCodeUrl()
    {
        return qrCodeUrl;
    }

    public void setQrCodeUrl(String qrCodeUrl)
    {
        this.qrCodeUrl = qrCodeUrl;
    }

    public String getStatus()
    {
        return status;
    }

    public void setStatus(String status)
    {
        this.status = status;
    }

    public String getOpenid()
    {
        return openid;
    }

    public void setOpenid(String openid)
    {
        this.openid = openid;
    }

    public Long getUserId()
    {
        return userId;
    }

    public void setUserId(Long userId)
    {
        this.userId = userId;
    }

    public Date getCreateTime()
    {
        return createTime;
    }

    public void setCreateTime(Date createTime)
    {
        this.createTime = createTime;
    }

    public Date getExpireTime()
    {
        return expireTime;
    }

    public void setExpireTime(Date expireTime)
    {
        this.expireTime = expireTime;
    }

    public Date getUpdateTime()
    {
        return updateTime;
    }

    public void setUpdateTime(Date updateTime)
    {
        this.updateTime = updateTime;
    }

    @Override
    public String toString() {
        return new ToStringBuilder(this, ToStringStyle.MULTI_LINE_STYLE)
            .append("id", getId())
            .append("sceneCode", getSceneCode())
            .append("qrCodeUrl", getQrCodeUrl())
            .append("status", getStatus())
            .append("openid", getOpenid())
            .append("userId", getUserId())
            .append("createTime", getCreateTime())
            .append("expireTime", getExpireTime())
            .append("updateTime", getUpdateTime())
            .toString();
    }
}
