package com.ruoyi.web.controller.system;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.system.domain.UserLocation;
import com.ruoyi.system.service.IUserLocationService;

/**
 * 用户精准位置Controller
 *
 * @author ruoyi
 * @date 2026-04-09
 */
@RestController
@RequestMapping("/system/userLocation")
public class UserLocationController extends BaseController
{
    @Autowired
    private IUserLocationService userLocationService;

    /**
     * 上传用户精准位置（App调用）
     * 无需权限，只要登录即可
     */
    @Log(title = "用户位置上传", businessType = BusinessType.OTHER)
    @PostMapping("/upload")
    public AjaxResult upload(@RequestBody UserLocation userLocation)
    {
        Long userId = SecurityUtils.getUserId();
        if (userId == null)
        {
            return error("用户未登录");
        }
        userLocation.setUserId(userId);
        int rows = userLocationService.uploadUserLocation(userLocation);
        return rows > 0 ? success() : error("上传失败");
    }

    /**
     * 获取当前用户的精准位置（Web端调用）
     * 无需权限，只要登录即可
     */
    @GetMapping("/get")
    public AjaxResult getCurrentUserLocation()
    {
        Long userId = SecurityUtils.getUserId();
        if (userId == null)
        {
            return error("用户未登录");
        }
        UserLocation location = userLocationService.selectUserLocationByUserId(userId);
        if (location == null)
        {
            return success(null);
        }
        return success(location);
    }
}
