package com.ruoyi.web.controller.system;

import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Set;
import com.fasterxml.jackson.databind.JsonNode;
import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.annotation.RateLimiter;
import com.ruoyi.common.constant.UserConstants;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.enums.LimitType;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.ip.IpUtils;
import com.ruoyi.framework.web.service.SysPermissionService;
import com.ruoyi.framework.web.service.TokenService;
import com.ruoyi.system.domain.DingTalkApprovalRaw;
import com.ruoyi.system.domain.DingTalkAttendanceRaw;
import com.ruoyi.system.domain.DingTalkSyncLog;
import com.ruoyi.system.domain.DingTalkUserBinding;
import com.ruoyi.system.service.IDingTalkAttendanceSyncService;
import com.ruoyi.system.service.ISysUserService;
import com.ruoyi.system.service.impl.DingTalkOpenClient;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/system/dingtalk-attendance")
public class DingTalkAttendanceController extends BaseController
{
    @Autowired
    private IDingTalkAttendanceSyncService dingTalkAttendanceSyncService;

    @Autowired
    private DingTalkOpenClient dingTalkOpenClient;

    @Autowired
    private ISysUserService userService;

    @Autowired
    private SysPermissionService permissionService;

    @Autowired
    private TokenService tokenService;

    @Anonymous
    @PostMapping("/auth/login")
    @RateLimiter(key = "dingtalkAuthLogin", time = 60, count = 30, limitType = LimitType.IP)
    public AjaxResult dingTalkAuthLogin(@RequestBody Map<String, Object> body)
    {
        String authCode = body == null ? "" : StringUtils.trimToEmpty(String.valueOf(body.get("authCode")));
        JsonNode root = dingTalkOpenClient.getUserInfoByAuthCode(authCode);
        String dingUserId = root.path("result").path("userid").asText(root.path("userid").asText(""));
        if (StringUtils.isBlank(dingUserId)) {
            return AjaxResult.error("DingTalk auth did not return userid");
        }

        DingTalkUserBinding query = new DingTalkUserBinding();
        query.setDingUserId(dingUserId);
        query.setActiveFlag(1);
        List<DingTalkUserBinding> bindings = dingTalkAttendanceSyncService.selectUserBindings(query);
        if (bindings == null || bindings.isEmpty()) {
            return AjaxResult.error("DingTalk user is not bound to a local employee: " + dingUserId);
        }

        SysUser user = userService.selectUserById(bindings.get(0).getUserId());
        if (user == null) {
            return AjaxResult.error("Bound local user does not exist");
        }
        if (UserConstants.USER_DISABLE.equals(user.getStatus())) {
            return AjaxResult.error("Local user is disabled");
        }

        Set<String> permissions = permissionService.getMenuPermission(user);
        LoginUser loginUser = new LoginUser(user.getUserId(), user.getDeptId(), user, permissions);
        userService.updateLoginInfo(user.getUserId(), IpUtils.getIpAddr(), DateUtils.getNowDate());
        AjaxResult ajax = AjaxResult.success();
        ajax.putAll(tokenService.createToken(loginUser, true));
        ajax.put("dingUserId", dingUserId);
        ajax.put("userId", user.getUserId());
        ajax.put("nickName", user.getNickName());
        return ajax;
    }

    @GetMapping("/bindings")
    @PreAuthorize("@ss.hasPermi('system:attendance:query') or @ss.hasAnyRoles('admin,admin_manager,general_manager')")
    public TableDataInfo bindings(DingTalkUserBinding query)
    {
        startPage();
        List<DingTalkUserBinding> list = dingTalkAttendanceSyncService.selectUserBindings(query);
        return getDataTable(list);
    }

    @PostMapping("/bindings")
    @PreAuthorize("@ss.hasPermi('system:attendance:edit') or @ss.hasAnyRoles('admin,admin_manager,general_manager')")
    @Log(title = "DingTalk user binding", businessType = BusinessType.INSERT)
    public AjaxResult saveBinding(@RequestBody DingTalkUserBinding binding)
    {
        return toAjax(dingTalkAttendanceSyncService.saveUserBinding(binding));
    }

    @PostMapping("/sync/attendance")
    @PreAuthorize("@ss.hasPermi('system:attendance:edit') or @ss.hasAnyRoles('admin,admin_manager,general_manager')")
    @Log(title = "DingTalk attendance sync", businessType = BusinessType.IMPORT)
    public AjaxResult syncAttendance(@RequestParam String beginTime, @RequestParam String endTime)
    {
        Date begin = DateUtils.parseDate(beginTime);
        Date end = DateUtils.parseDate(endTime);
        return success(dingTalkAttendanceSyncService.syncAttendanceRecords(begin, end, getUsername()));
    }

    @PostMapping("/sync/approval")
    @PreAuthorize("@ss.hasPermi('system:attendance:edit') or @ss.hasAnyRoles('admin,admin_manager,general_manager')")
    @Log(title = "DingTalk approval sync", businessType = BusinessType.IMPORT)
    public AjaxResult syncApproval(@RequestParam String beginTime, @RequestParam String endTime)
    {
        Date begin = DateUtils.parseDate(beginTime);
        Date end = DateUtils.parseDate(endTime);
        return success(dingTalkAttendanceSyncService.syncApprovalRecords(begin, end, getUsername()));
    }

    @PostMapping("/interpret/attendance")
    @PreAuthorize("@ss.hasPermi('system:attendance:edit') or @ss.hasAnyRoles('admin,admin_manager,general_manager')")
    @Log(title = "DingTalk attendance interpret", businessType = BusinessType.IMPORT)
    public AjaxResult interpretAttendance(@RequestParam String beginTime, @RequestParam String endTime)
    {
        Date begin = DateUtils.parseDate(beginTime);
        Date end = DateUtils.parseDate(endTime);
        return success(dingTalkAttendanceSyncService.interpretAttendanceRaw(begin, end, getUsername()));
    }

    @PostMapping("/interpret/approval")
    @PreAuthorize("@ss.hasPermi('system:attendance:edit') or @ss.hasAnyRoles('admin,admin_manager,general_manager')")
    @Log(title = "DingTalk approval interpret", businessType = BusinessType.IMPORT)
    public AjaxResult interpretApproval(@RequestParam String beginTime, @RequestParam String endTime)
    {
        Date begin = DateUtils.parseDate(beginTime);
        Date end = DateUtils.parseDate(endTime);
        return success(dingTalkAttendanceSyncService.interpretApprovalRaw(begin, end, getUsername()));
    }

    @GetMapping("/raw/attendance")
    @PreAuthorize("@ss.hasPermi('system:attendance:query') or @ss.hasAnyRoles('admin,admin_manager,general_manager')")
    public TableDataInfo attendanceRaw(DingTalkAttendanceRaw query)
    {
        startPage();
        return getDataTable(dingTalkAttendanceSyncService.selectAttendanceRawList(query));
    }

    @GetMapping("/raw/approval")
    @PreAuthorize("@ss.hasPermi('system:attendance:query') or @ss.hasAnyRoles('admin,admin_manager,general_manager')")
    public TableDataInfo approvalRaw(DingTalkApprovalRaw query)
    {
        startPage();
        return getDataTable(dingTalkAttendanceSyncService.selectApprovalRawList(query));
    }

    @GetMapping("/sync/logs")
    @PreAuthorize("@ss.hasPermi('system:attendance:query') or @ss.hasAnyRoles('admin,admin_manager,general_manager')")
    public TableDataInfo syncLogs(DingTalkSyncLog query)
    {
        startPage();
        return getDataTable(dingTalkAttendanceSyncService.selectSyncLogs(query));
    }

    @Anonymous
    @GetMapping("/jsapi/sign")
    public AjaxResult jsapiSign(@RequestParam String url)
    {
        Map<String, Object> config = dingTalkOpenClient.jsapiAuthConfig(url);
        return success(config);
    }
}
