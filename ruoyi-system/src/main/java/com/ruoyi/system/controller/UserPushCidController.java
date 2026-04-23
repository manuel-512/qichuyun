package com.ruoyi.system.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.system.service.IUserPushCidService;

/**
 * 用户推送CID Controller
 * 
 * @author ruoyi
 */
@RestController
@RequestMapping("/system/push")
public class UserPushCidController extends BaseController
{
    @Autowired
    private IUserPushCidService userPushCidService;

    /**
     * 绑定用户推送CID
     */
    @PostMapping("/bind")
    public AjaxResult bindCid(@RequestBody PushCidRequest request)
    {
        Long userId = SecurityUtils.getUserId();
        String platform = request.getPlatform() != null ? request.getPlatform() : "android";
        userPushCidService.saveOrUpdateUserCid(userId, request.getCid(), platform);
        return success();
    }

    /**
     * 解绑用户推送CID
     */
    @PostMapping("/unbind")
    public AjaxResult unbindCid()
    {
        Long userId = SecurityUtils.getUserId();
        userPushCidService.unbindUserCid(userId);
        return success();
    }
}

/**
 * 绑定CID请求
 */
class PushCidRequest
{
    private String cid;
    private String platform;

    public String getCid()
    {
        return cid;
    }

    public void setCid(String cid)
    {
        this.cid = cid;
    }

    public String getPlatform()
    {
        return platform;
    }

    public void setPlatform(String platform)
    {
        this.platform = platform;
    }
}