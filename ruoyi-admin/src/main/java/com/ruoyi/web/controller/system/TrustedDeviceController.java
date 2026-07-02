package com.ruoyi.web.controller.system;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.constant.UserConstants;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.ServletUtils;
import com.ruoyi.common.utils.ip.IpUtils;
import com.ruoyi.system.domain.TrustedDevice;
import com.ruoyi.system.domain.dto.TrustedDeviceChallengeRequest;
import com.ruoyi.system.domain.dto.TrustedDeviceDiagnosticRequest;
import com.ruoyi.system.domain.dto.TrustedDeviceRegisterRequest;
import com.ruoyi.system.service.ITrustedDeviceService;

@RestController
@RequestMapping("/system/trusted-device")
public class TrustedDeviceController extends BaseController
{
    private static final Set<String> TRUSTED_DEVICE_EXEMPT_ROLE_KEYS = Set.of(Constants.SUPER_ADMIN, "general_manager");

    @Autowired
    private ITrustedDeviceService trustedDeviceService;

    @PostMapping("/register")
    public AjaxResult register(@RequestBody TrustedDeviceRegisterRequest request)
    {
        if (isTrustedDeviceExemptUser()) {
            return success(exemptTrustedDevicePayload());
        }
        TrustedDevice device = trustedDeviceService.registerDevice(getUserId(), request, getClientIp(), getUserAgent());
        return success(device);
    }

    @PostMapping("/bind-primary")
    public AjaxResult bindPrimary(@RequestBody TrustedDeviceRegisterRequest request)
    {
        if (isTrustedDeviceExemptUser()) {
            return success(exemptTrustedDevicePayload());
        }
        TrustedDevice device = trustedDeviceService.bindFirstPrimaryDevice(getUserId(), request, getClientIp(), getUserAgent());
        return success(device);
    }

    @PostMapping("/challenge")
    public AjaxResult challenge(@RequestBody TrustedDeviceChallengeRequest request)
    {
        if (isTrustedDeviceExemptUser()) {
            return success(Map.of(
                "exempt", true,
                "status", "exempt",
                "deviceId", "",
                "challengeId", "exempt",
                "challenge", "trusted-device-exempt"
            ));
        }
        Map<String, Object> data = trustedDeviceService.createChallenge(
            getUserId(), request.getDeviceId(), request.getPurpose(), getClientIp(), getUserAgent());
        return success(data);
    }

    @PostMapping("/diagnostic")
    public AjaxResult diagnostic(@RequestBody TrustedDeviceDiagnosticRequest request)
    {
        if (isTrustedDeviceExemptUser()) {
            return success(exemptTrustedDevicePayload());
        }
        trustedDeviceService.logClientDiagnostic(getUserId(), request, getClientIp(), getUserAgent());
        return success();
    }

    @GetMapping("/my")
    public AjaxResult myDevices()
    {
        if (isTrustedDeviceExemptUser()) {
            return success(Collections.emptyList());
        }
        return success(trustedDeviceService.selectUserDevices(getUserId()));
    }

    @PreAuthorize("@ss.hasAnyRoles('admin,admin_manager,general_manager')")
    @GetMapping("/list")
    public TableDataInfo list(TrustedDevice query)
    {
        startPage();
        return getDataTable(trustedDeviceService.selectDeviceList(query));
    }

    @PreAuthorize("@ss.hasPermi('system:trustedDevice:edit') or @ss.hasPermi('system:user:edit') or @ss.hasAnyRoles('admin,admin_manager,general_manager')")
    @PutMapping("/approve/{deviceId}")
    public AjaxResult approve(@PathVariable String deviceId)
    {
        return success(trustedDeviceService.approveDevice(deviceId, getUserId(), getClientIp(), getUserAgent()));
    }

    @PreAuthorize("@ss.hasPermi('system:trustedDevice:edit') or @ss.hasPermi('system:user:edit') or @ss.hasAnyRoles('admin,admin_manager,general_manager')")
    @PutMapping("/block/{deviceId}")
    public AjaxResult block(@PathVariable String deviceId)
    {
        return success(trustedDeviceService.blockDevice(deviceId, getUserId(), getClientIp(), getUserAgent()));
    }

    @PreAuthorize("@ss.hasPermi('system:trustedDevice:edit') or @ss.hasPermi('system:user:edit') or @ss.hasAnyRoles('admin,admin_manager,general_manager')")
    @PutMapping("/review/{deviceId}")
    public AjaxResult review(@PathVariable String deviceId)
    {
        return success(trustedDeviceService.markReview(deviceId, getUserId(), getClientIp(), getUserAgent()));
    }

    @PreAuthorize("@ss.hasPermi('system:trustedDevice:edit') or @ss.hasPermi('system:user:edit') or @ss.hasAnyRoles('admin,admin_manager,general_manager')")
    @PutMapping("/primary/{deviceId}")
    public AjaxResult primary(@PathVariable String deviceId)
    {
        return success(trustedDeviceService.setPrimaryDevice(deviceId, getUserId(), getClientIp(), getUserAgent()));
    }

    @PreAuthorize("@ss.hasPermi('system:trustedDevice:edit') or @ss.hasPermi('system:user:edit') or @ss.hasAnyRoles('admin,admin_manager,general_manager')")
    @DeleteMapping("/primary/{deviceId}")
    public AjaxResult unbindPrimary(@PathVariable String deviceId)
    {
        return success(trustedDeviceService.unbindPrimaryDevice(deviceId, getUserId(), getClientIp(), getUserAgent()));
    }

    @PreAuthorize("@ss.hasPermi('system:trustedDevice:edit') or @ss.hasPermi('system:user:edit') or @ss.hasAnyRoles('admin,admin_manager,general_manager')")
    @DeleteMapping("/{deviceId}")
    public AjaxResult delete(@PathVariable String deviceId)
    {
        return success(trustedDeviceService.deleteDevice(deviceId, getUserId(), getClientIp(), getUserAgent()));
    }

    private String getClientIp()
    {
        return IpUtils.getIpAddr();
    }

    private String getUserAgent()
    {
        try {
            return ServletUtils.getRequest().getHeader("User-Agent");
        } catch (Exception e) {
            return "";
        }
    }

    private Map<String, Object> exemptTrustedDevicePayload()
    {
        return Map.of(
            "exempt", true,
            "status", "exempt",
            "deviceId", ""
        );
    }

    private boolean isTrustedDeviceExemptUser()
    {
        if (SecurityUtils.isAdmin()) {
            return true;
        }
        if (getLoginUser() == null || getLoginUser().getUser() == null || getLoginUser().getUser().getRoles() == null) {
            return false;
        }
        return getLoginUser().getUser().getRoles().stream()
            .filter(role -> role != null && UserConstants.ROLE_NORMAL.equals(role.getStatus()))
            .map(SysRole::getRoleKey)
            .filter(roleKey -> roleKey != null)
            .map(String::trim)
            .anyMatch(TRUSTED_DEVICE_EXEMPT_ROLE_KEYS::contains);
    }
}
