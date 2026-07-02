package com.ruoyi.web.controller.system;

import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.system.domain.AttendanceRecord;
import com.ruoyi.system.domain.TrustedDevice;
import com.ruoyi.system.domain.UserDevice;
import com.ruoyi.system.domain.dto.TrustedDeviceVerifyRequest;
import com.ruoyi.system.mapper.TrustedDeviceMapper;
import com.ruoyi.system.service.IAttendanceParticipantService;
import com.ruoyi.system.service.IAttendanceRecordService;
import com.ruoyi.system.service.ISysConfigService;
import com.ruoyi.system.service.ITrustedDeviceService;
import com.ruoyi.system.service.ILeaveApplicationService;
import com.ruoyi.system.mapper.SysUserMapper;
import com.ruoyi.system.mapper.UserDeviceMapper;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.ip.IpUtils;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.RequestParam;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * 考勤记录Controller
 *
 * @author 伊甸
 * @date 2026-02-20
 */
@Tag(name = "考勤记录管理")
@RestController
@RequestMapping("/system/record")
public class AttendanceRecordController extends BaseController
{
    private static final Set<String> TRUSTED_DEVICE_EXEMPT_ROLE_KEYS = Set.of(Constants.SUPER_ADMIN, "general_manager");

    @Autowired
    private IAttendanceRecordService attendanceRecordService;

    @Autowired
    private ILeaveApplicationService leaveApplicationService;

    @Autowired
    private UserDeviceMapper userDeviceMapper;

    @Autowired
    private TrustedDeviceMapper trustedDeviceMapper;

    @Autowired
    private SysUserMapper sysUserMapper;

    @Autowired
    private ISysConfigService configService;

    @Autowired
    private ITrustedDeviceService trustedDeviceService;

    @Autowired
    private IAttendanceParticipantService attendanceParticipantService;

    /**
     * 打卡接口
     */
    @Operation(summary = "员工打卡")
    @Log(title = "打卡", businessType = BusinessType.INSERT)
    @PostMapping("/clock")
    @Transactional
    public AjaxResult clock(@RequestBody AttendanceRecord attendanceRecord)
    {
        if ("web".equalsIgnoreCase(String.valueOf(attendanceRecord.getDeviceType()))) {
            return AjaxResult.error("Web端不支持打卡，请使用APP打卡");
        }

        // 根据PRD文档：总经理不能打卡
        Set<Long> roleIds = SecurityUtils.getLoginUser().getUser().getRoles().stream()
            .map(role -> role.getRoleId()).collect(Collectors.toSet());
        if (roleIds.contains(2L) || !attendanceParticipantService.isAttendanceParticipant(getUserId())) {
            return AjaxResult.error("总经理无需打卡");
        }

        Long employeeId = getUserId();

        attendanceRecord.setEmployeeId(employeeId);
        attendanceRecord.setEmployeeName(SecurityUtils.getLoginUser().getUser().getNickName());
        if (SecurityUtils.getLoginUser().getUser().getDept() != null) {
            attendanceRecord.setDeptId(SecurityUtils.getLoginUser().getUser().getDept().getDeptId());
            attendanceRecord.setDeptName(SecurityUtils.getLoginUser().getUser().getDept().getDeptName());
        }
        verifyTrustedDeviceIfRequired(employeeId, attendanceRecord);
        if (attendanceRecord.getLocationRisk() != null) {
            attendanceRecord.getLocationRisk().setClientIp(IpUtils.getIpAddr());
        }
        attendanceRecord.setRemark(buildClockAuditRemark(attendanceRecord.getRemark()));
        int rows = attendanceRecordService.clockIn(attendanceRecord);
        if (rows > 0 && isLocalDeviceRiskEnabled() && !isTrustedDeviceExemptUser()
            && trimToNull(attendanceRecord.getTrustedDeviceId()) != null) {
            trustedDeviceService.activatePrimaryAfterSuccessfulClock(employeeId, attendanceRecord.getTrustedDeviceId(),
                IpUtils.getIpAddr(), currentUserAgent());
        }
        return toAjax(rows);
    }

    @PostMapping("/clock/device-check")
    public AjaxResult checkClockDevice(@RequestBody AttendanceRecord attendanceRecord)
    {
        return success(buildClockPrecheck(attendanceRecord));
    }

    @PostMapping("/clock/precheck")
    public AjaxResult precheckClock(@RequestBody AttendanceRecord attendanceRecord)
    {
        return success(buildClockPrecheck(attendanceRecord));
    }

    private Map<String, Object> buildClockPrecheck(AttendanceRecord attendanceRecord)
    {
        Map<String, Object> data = new HashMap<>();
        data.put("mismatch", false);
        data.put("risk", false);
        data.put("riskLevel", "low");
        data.put("riskType", "");
        data.put("allowContinue", true);
        data.put("requirePhoto", false);
        data.put("requireRemark", false);
        data.put("processMode", "record_only");
        data.put("deviceRiskEnabled", isLocalDeviceRiskEnabled());

        if (!isLocalDeviceRiskEnabled() || isTrustedDeviceExemptUser()) {
            return data;
        }

        Long currentUserId = getUserId();
        String trustedDeviceId = trimToNull(attendanceRecord.getTrustedDeviceId());
        if (trustedDeviceId != null) {
            TrustedDevice trustedDevice = trustedDeviceMapper.selectByDeviceId(trustedDeviceId);
            if (trustedDevice == null || trustedDevice.getUserId() == null) {
                blockDeviceRisk(data, "UNKNOWN_TRUSTED_DEVICE", "high", null, null, null,
                    "当前手机没有考勤记录，请重新登录或联系管理员");
                return data;
            }
            fillTrustedDevice(data, trustedDevice);
            TrustedDevice primary = trustedDeviceMapper.selectPrimaryActiveByUserId(currentUserId);
            if (primary == null && TrustedDevice.STATUS_REVIEW.equals(trustedDevice.getStatus())
                && currentUserId.equals(trustedDevice.getUserId())) {
                return data;
            }
            if (TrustedDevice.STATUS_BLOCKED.equals(trustedDevice.getStatus())
                || TrustedDevice.STATUS_REVIEW.equals(trustedDevice.getStatus())) {
                blockDeviceRisk(data, "CURRENT_DEVICE_NOT_ACTIVE", "high", trustedDevice.getUserId(),
                    getOwnerName(trustedDevice.getUserId()), trustedDevice.getDeviceModel(),
                    "当前手机已停用，请联系管理员");
                return data;
            }
            if (!currentUserId.equals(trustedDevice.getUserId())) {
                String ownerName = getOwnerName(trustedDevice.getUserId());
                String riskType = Integer.valueOf(1).equals(trustedDevice.getIsPrimary())
                    ? "OTHER_USER_PRIMARY_DEVICE" : "OTHER_USER_DEVICE";
                blockDeviceRisk(data,
                    riskType,
                    "high", trustedDevice.getUserId(), ownerName, trustedDevice.getDeviceModel(),
                    buildOtherUserDeviceBlockMessage(riskType, ownerName));
                return data;
            }
            TrustedDevice otherUserDevice = primary == null ? null : findOtherUserPrimaryTrustedDevice(trustedDevice, currentUserId);
            if (otherUserDevice != null) {
                String ownerName = getOwnerName(otherUserDevice.getUserId());
                String riskType = Integer.valueOf(1).equals(otherUserDevice.getIsPrimary())
                    ? "OTHER_USER_PRIMARY_DEVICE" : "OTHER_USER_DEVICE";
                blockDeviceRisk(data,
                    riskType,
                    "high", otherUserDevice.getUserId(), ownerName, otherUserDevice.getDeviceModel(),
                    buildOtherUserDeviceBlockMessage(riskType, ownerName));
                return data;
            }
            if (!TrustedDevice.STATUS_ACTIVE.equals(trustedDevice.getStatus())) {
                if (primary != null) {
                    blockDeviceRisk(data, "NON_PRIMARY_DEVICE", "high", null, null, trustedDevice.getDeviceModel(),
                        "当前手机不是你的主考勤手机，请使用已绑定主设备或联系管理员解绑");
                } else if (TrustedDevice.STATUS_PENDING.equals(trustedDevice.getStatus())
                    || TrustedDevice.STATUS_REPLACED.equals(trustedDevice.getStatus())
                    || TrustedDevice.STATUS_UNBOUND.equals(trustedDevice.getStatus())) {
                    return data;
                } else {
                    blockDeviceRisk(data, "CURRENT_DEVICE_NOT_ACTIVE", "high", null, null, trustedDevice.getDeviceModel(),
                        "当前手机待确认，请联系管理员");
                }
                return data;
            }
            if (!Integer.valueOf(1).equals(trustedDevice.getIsPrimary())) {
                blockDeviceRisk(data, "NON_PRIMARY_DEVICE", "high", null, null, trustedDevice.getDeviceModel(),
                    "当前手机不是你的主考勤手机，请使用已绑定主设备或联系管理员解绑");
            }
            return data;
        }

        String deviceToken = trimToNull(attendanceRecord.getDeviceToken());
        if (deviceToken == null) {
            return data;
        }
        UserDevice ownerDevice = userDeviceMapper.selectActiveByDeviceToken(deviceToken);
        if (ownerDevice == null || ownerDevice.getUserId() == null) {
            return data;
        }
        data.put("ownerId", ownerDevice.getUserId());
        data.put("deviceModel", ownerDevice.getDeviceModel());
        if (!ownerDevice.getUserId().equals(currentUserId)) {
            String ownerName = getOwnerName(ownerDevice.getUserId());
            markDeviceRisk(data, "OTHER_USER_DEVICE", "medium", ownerDevice.getUserId(), ownerName,
                ownerDevice.getDeviceModel(), buildOtherUserDeviceMessage("OTHER_USER_DEVICE", ownerName));
        }
        return data;
    }

    private String buildOtherUserDeviceMessage(String riskType, String ownerName)
    {
        if ("OTHER_USER_PRIMARY_DEVICE".equals(riskType)) {
            return "当前手机是" + ownerName + "的主考勤手机，继续打卡会留下异常记录";
        }
        return "当前手机已登记在" + ownerName + "账号下，继续打卡会留下异常记录";
    }

    private String buildOtherUserDeviceBlockMessage(String riskType, String ownerName)
    {
        if ("OTHER_USER_PRIMARY_DEVICE".equals(riskType)) {
            return "当前手机是" + ownerName + "的主考勤手机，请使用自己的主设备或联系管理员解绑";
        }
        return "当前手机已登记在" + ownerName + "账号下，请使用自己的主设备或联系管理员解绑";
    }

    private TrustedDevice findOtherUserPrimaryTrustedDevice(TrustedDevice trustedDevice, Long currentUserId)
    {
        if (trustedDevice == null || currentUserId == null || trimToNull(trustedDevice.getDeviceFingerprintHash()) == null) {
            return null;
        }
        return trustedDeviceMapper.selectOtherUserPrimaryByFingerprintHash(trustedDevice.getDeviceFingerprintHash(), currentUserId);
    }

    private void fillTrustedDevice(Map<String, Object> data, TrustedDevice device)
    {
        data.put("trustedDeviceId", device.getDeviceId());
        data.put("ownerId", device.getUserId());
        data.put("deviceModel", device.getDeviceModel());
        data.put("deviceStatus", device.getStatus());
        data.put("isPrimary", device.getIsPrimary());
    }

    private void markDeviceRisk(Map<String, Object> data, String riskType, String riskLevel,
                                Long ownerId, String ownerName, String deviceModel, String message)
    {
        data.put("mismatch", ownerId != null && !ownerId.equals(getUserId()));
        data.put("risk", true);
        data.put("riskType", riskType);
        data.put("riskTypes", riskType);
        data.put("riskLevel", riskLevel);
        data.put("allowContinue", true);
        data.put("requirePhoto", true);
        data.put("requireRemark", true);
        data.put("ownerId", ownerId);
        data.put("ownerName", ownerName);
        data.put("deviceModel", deviceModel);
        data.put("message", message);
    }

    private void blockDeviceRisk(Map<String, Object> data, String riskType, String riskLevel,
                                 Long ownerId, String ownerName, String deviceModel, String message)
    {
        markDeviceRisk(data, riskType, riskLevel, ownerId, ownerName, deviceModel, message);
        data.put("allowContinue", false);
        data.put("requirePhoto", false);
        data.put("requireRemark", false);
        data.put("processMode", "blocked");
    }

    private String getOwnerName(Long userId)
    {
        if (userId == null) {
            return "其他同事";
        }
        SysUser owner = sysUserMapper.selectUserById(userId);
        if (owner == null) {
            return "其他同事";
        }
        return owner.getNickName() != null && !owner.getNickName().trim().isEmpty()
            ? owner.getNickName() : owner.getUserName();
    }

    private String trimToNull(String value)
    {
        if (value == null) {
            return null;
        }
        String text = value.trim();
        return text.isEmpty() ? null : text;
    }

    private String buildClockAuditRemark(String originalRemark)
    {
        String userAgent = "";
        try {
            userAgent = com.ruoyi.common.utils.ServletUtils.getRequest().getHeader("User-Agent");
        } catch (Exception ignored) {
        }
        String audit = "打卡审计: ip=" + safeText(IpUtils.getIpAddr(), 64)
            + ", ua=" + safeText(userAgent, 180);
        if (originalRemark == null || originalRemark.trim().isEmpty()) {
            return audit;
        }
        String merged = originalRemark.trim() + " | " + audit;
        return merged.length() > 500 ? merged.substring(0, 500) : merged;
    }

    private String currentUserAgent()
    {
        try {
            return com.ruoyi.common.utils.ServletUtils.getRequest().getHeader("User-Agent");
        } catch (Exception ignored) {
            return "";
        }
    }

    private void verifyTrustedDeviceIfRequired(Long employeeId, AttendanceRecord attendanceRecord)
    {
        if (!isLocalDeviceRiskEnabled()) {
            return;
        }
        if (isTrustedDeviceExemptUser()) {
            return;
        }
        if (!isTrustedDeviceClockRequired()) {
            return;
        }
        boolean hasSignature = attendanceRecord.getTrustedDeviceId() != null
            && attendanceRecord.getTrustedChallengeId() != null
            && attendanceRecord.getTrustedSignature() != null;
        String ip = IpUtils.getIpAddr();
        String userAgent = "";
        try {
            userAgent = com.ruoyi.common.utils.ServletUtils.getRequest().getHeader("User-Agent");
        } catch (Exception ignored) {
        }
        if (!hasSignature) {
            trustedDeviceService.logEvent(employeeId, attendanceRecord.getTrustedDeviceId(), "clock_verify",
                "missing_rejected", ip, userAgent, 70, "手机校验信息缺失，已拒绝打卡");
            throw new com.ruoyi.common.exception.ServiceException("手机校验未完成，请重新打开APP后再打卡");
        }
        TrustedDeviceVerifyRequest request = new TrustedDeviceVerifyRequest();
        request.setDeviceId(attendanceRecord.getTrustedDeviceId());
        request.setChallengeId(attendanceRecord.getTrustedChallengeId());
        request.setSignature(attendanceRecord.getTrustedSignature());
        request.setPurpose("clock");
        trustedDeviceService.verifyForClock(employeeId, request, ip, userAgent);
    }

    private boolean isTrustedDeviceClockRequired()
    {
        String value = configService.selectConfigByKey("trusted_device_clock_required");
        return isTruthy(value);
    }

    private boolean isLocalDeviceRiskEnabled()
    {
        String value = configService.selectConfigByKey("local_device_risk_enabled");
        if (trimToNull(value) == null) {
            return true;
        }
        return isTruthy(value);
    }

    private boolean isTruthy(String value)
    {
        String text = trimToNull(value);
        return "true".equalsIgnoreCase(text) || "1".equals(text) || "yes".equalsIgnoreCase(text);
    }

    private boolean isTrustedDeviceExemptUser()
    {
        if (SecurityUtils.isAdmin()) {
            return true;
        }
        if (SecurityUtils.getLoginUser().getUser() == null || SecurityUtils.getLoginUser().getUser().getRoles() == null) {
            return false;
        }
        return SecurityUtils.getLoginUser().getUser().getRoles().stream()
            .anyMatch(role -> role != null
                && role.getRoleKey() != null
                && TRUSTED_DEVICE_EXEMPT_ROLE_KEYS.contains(role.getRoleKey().trim()));
    }

    private String safeText(String value, int maxLength)
    {
        if (value == null) {
            return "";
        }
        String text = value.replace('\r', ' ').replace('\n', ' ').trim();
        return text.length() > maxLength ? text.substring(0, maxLength) : text;
    }

    /**
     * 查询考勤记录列表
     */
    @Operation(summary = "查询考勤记录列表")
    @PreAuthorize("@ss.hasPermi('system:record:list')")
    @GetMapping("/list")
    public TableDataInfo list(AttendanceRecord attendanceRecord)
    {
        startPage();
        // 根据角色权限过滤数据：超管(1)、总经理(2)、行政部主管(3)、财务部主管(7)可查看全部，其他角色只能查看本人
        Set<Long> roleIds = SecurityUtils.getLoginUser().getUser().getRoles().stream()
            .map(role -> role.getRoleId()).collect(Collectors.toSet());
        if (!roleIds.contains(1L) && !roleIds.contains(2L) && !roleIds.contains(3L) && !roleIds.contains(7L)) {
            attendanceRecord.setEmployeeId(getUserId());
        }
        List<AttendanceRecord> list = attendanceRecordService.selectAttendanceRecordList(attendanceRecord);
        return getDataTable(list);
    }

    /**
     * 导出考勤记录列表
     */
    @Operation(summary = "导出考勤记录列表")
    @PreAuthorize("@ss.hasPermi('system:record:export')")
    @Log(title = "考勤记录", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, AttendanceRecord attendanceRecord)
    {
        List<AttendanceRecord> list = attendanceRecordService.selectAttendanceRecordList(attendanceRecord);
        ExcelUtil<AttendanceRecord> util = new ExcelUtil<AttendanceRecord>(AttendanceRecord.class);
        util.exportExcel(response, list, "考勤记录数据");
    }

    /**
     * 获取考勤记录详细信息
     */
    @Operation(summary = "获取考勤记录详细信息")
    @PreAuthorize("@ss.hasPermi('system:record:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id)
    {
        return success(attendanceRecordService.selectAttendanceRecordById(id));
    }

    /**
     * 新增考勤记录
     */
    @Operation(summary = "新增考勤记录")
    @PreAuthorize("@ss.hasPermi('system:record:add')")
    @Log(title = "考勤记录", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody AttendanceRecord attendanceRecord)
    {
        if (!attendanceParticipantService.isAttendanceParticipant(attendanceRecord.getEmployeeId())) {
            return error("总经理不参与考勤记录");
        }
        return toAjax(attendanceRecordService.insertAttendanceRecord(attendanceRecord));
    }

    /**
     * 修改考勤记录
     */
    @Operation(summary = "修改考勤记录")
    @PreAuthorize("@ss.hasPermi('system:record:edit')")
    @Log(title = "考勤记录", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody AttendanceRecord attendanceRecord)
    {
        if (!attendanceParticipantService.isAttendanceParticipant(attendanceRecord.getEmployeeId())) {
            return error("总经理不参与考勤记录");
        }
        return toAjax(attendanceRecordService.updateAttendanceRecord(attendanceRecord));
    }

    @Operation(summary = "处理异常打卡")
    @PreAuthorize("@ss.hasPermi('system:record:edit')")
    @Log(title = "处理异常打卡", businessType = BusinessType.UPDATE)
    @PutMapping("/abnormal/process")
    public AjaxResult processAbnormal(@RequestBody AttendanceRecord attendanceRecord)
    {
        if (attendanceRecord.getId() == null) {
            return AjaxResult.error("考勤记录ID不能为空");
        }
        String status = trimToNull(attendanceRecord.getAbnormalProcessStatus());
        if (status == null) {
            return AjaxResult.error("处理状态不能为空");
        }
        if (!"confirmed".equals(status) && !"rejected".equals(status) && !"ignored".equals(status)) {
            return AjaxResult.error("处理状态不正确");
        }
        AttendanceRecord existing = attendanceRecordService.selectAttendanceRecordById(attendanceRecord.getId());
        if (existing == null) {
            return AjaxResult.error("考勤记录不存在");
        }
        if (trimToNull(existing.getDeviceRiskType()) == null) {
            return AjaxResult.error("该记录不是异常设备打卡记录");
        }
        if (!"pending".equals(existing.getAbnormalProcessStatus())) {
            return AjaxResult.error("该异常记录已处理，请勿重复处理");
        }
        AttendanceRecord update = new AttendanceRecord();
        update.setId(attendanceRecord.getId());
        update.setAbnormalProcessStatus(status);
        update.setAbnormalProcessRemark(safeText(attendanceRecord.getAbnormalProcessRemark(), 500));
        update.setAbnormalProcessBy(getUserId());
        update.setAbnormalProcessTime(new java.util.Date());
        return toAjax(attendanceRecordService.updateAttendanceRecord(update));
    }

    /**
     * 删除考勤记录
     */
    @Operation(summary = "删除考勤记录")
    @PreAuthorize("@ss.hasPermi('system:record:remove')")
    @Log(title = "考勤记录", businessType = BusinessType.DELETE)
	@DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        return toAjax(attendanceRecordService.deleteAttendanceRecordByIds(ids));
    }

    /** 打卡页面：查询当前用户今日打卡记录（自服务接口，无需权限校验） */
    @Operation(summary = "查询本人今日打卡记录")
    @GetMapping("/myToday")
    public TableDataInfo myToday()
    {
        AttendanceRecord query = new AttendanceRecord();
        query.setEmployeeId(getUserId());
        String today = new java.text.SimpleDateFormat("yyyy-MM-dd").format(new java.util.Date());
        query.setBeginClockTime(today);
        query.setEndClockTime(today);
        List<AttendanceRecord> list = attendanceRecordService.selectAttendanceRecordList(query);
        return getDataTable(list);
    }

    /** 打卡页面：查询当前用户指定月份打卡记录（自服务接口，无需权限校验） */
    @Operation(summary = "查询本人月度打卡记录")
    @GetMapping("/myMonth")
    public TableDataInfo myMonth(@RequestParam String month)
    {
        AttendanceRecord query = new AttendanceRecord();
        query.setEmployeeId(getUserId());
        // month格式: yyyy-MM，计算该月首尾日期
        try {
            java.time.YearMonth ym = java.time.YearMonth.parse(month);
            query.setBeginClockTime(ym.atDay(1).toString());
            query.setEndClockTime(ym.atEndOfMonth().toString());
        } catch (Exception e) {
            return getDataTable(java.util.Collections.emptyList());
        }
        List<AttendanceRecord> list = attendanceRecordService.selectAttendanceRecordList(query);
        return getDataTable(list);
    }
}
