package com.ruoyi.system.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.InetAddress;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.StringJoiner;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.system.domain.AttendanceLocationRisk;
import com.ruoyi.system.domain.AttendanceRecord;
import com.ruoyi.system.domain.CompanyLocation;
import com.ruoyi.system.domain.GpsTrack;
import com.ruoyi.system.domain.SysUserNotice;
import com.ruoyi.system.domain.dto.AttendanceLocationRiskRequest;
import com.ruoyi.system.mapper.AttendanceLocationRiskMapper;
import com.ruoyi.system.mapper.CompanyLocationMapper;
import com.ruoyi.system.mapper.GpsTrackMapper;
import com.ruoyi.system.mapper.SysUserMapper;
import com.ruoyi.system.service.IAttendanceLocationRiskService;
import com.ruoyi.system.service.IPushNotificationService;
import com.ruoyi.system.service.ISysUserNoticeService;
import com.ruoyi.system.service.ISysConfigService;

@Service
public class AttendanceLocationRiskServiceImpl implements IAttendanceLocationRiskService
{
    private static final Logger log = LoggerFactory.getLogger(AttendanceLocationRiskServiceImpl.class);
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final List<String> ATTENDANCE_RISK_NOTIFY_ROLE_KEYS =
        Arrays.asList("admin", "admin_manager", "general_manager");

    @Autowired
    private AttendanceLocationRiskMapper attendanceLocationRiskMapper;

    @Autowired
    private CompanyLocationMapper companyLocationMapper;

    @Autowired(required = false)
    private GpsTrackMapper gpsTrackMapper;

    @Autowired
    private ISysConfigService configService;

    @Autowired
    private SysUserMapper sysUserMapper;

    @Autowired
    private ISysUserNoticeService userNoticeService;

    @Autowired(required = false)
    private IPushNotificationService pushNotificationService;

    @Override
    public AttendanceLocationRisk evaluateAndSave(AttendanceRecord attendanceRecord)
    {
        if (attendanceRecord == null || !isEnabled()) {
            return null;
        }
        if (isOrdinaryClockInsideCompanyRadius(attendanceRecord)) {
            return null;
        }
        AttendanceLocationRisk risk = buildBaseRisk(attendanceRecord);
        RiskResult result = evaluate(attendanceRecord.getLocationRisk());
        risk.setRiskScore(result.score);
        risk.setRiskLevel(resolveRiskLevel(result.score));
        risk.setRiskFlags(join(result.flags));
        risk.setRiskReason(StringUtils.left(join(result.reasons), 500));
        risk.setDecision(resolveDecision(result.score));
        risk.setProcessStatus(AttendanceLocationRisk.PROCESS_PENDING);
        fillPayloadFields(risk, attendanceRecord.getLocationRisk());
        attendanceLocationRiskMapper.insertAttendanceLocationRisk(risk);
        notifyManagersIfNeeded(risk);
        return risk;
    }

    @Override
    public AttendanceLocationRisk evaluateClockBlock(AttendanceRecord attendanceRecord)
    {
        if (attendanceRecord == null || !isEnabled()) {
            return null;
        }
        if (isAndroidClockRequest(attendanceRecord) && attendanceRecord.getLocationRisk() == null) {
            RiskResult missingEvidence = new RiskResult();
            addRisk(missingEvidence, 100, "NO_ANDROID_SECURITY_EVIDENCE", "Android clock request is missing location security evidence");
            missingEvidence.flags.add("CLOCK_BLOCKED");
            return saveClockBlockRisk(attendanceRecord, missingEvidence);
        }
        RiskResult result = evaluate(attendanceRecord.getLocationRisk());
        evaluateServerLocationHistory(attendanceRecord, result);
        if (!isClockBlockScope(attendanceRecord, result)) {
            return null;
        }
        if (!hasHardBlockSignal(attendanceRecord.getLocationRisk(), result)) {
            return null;
        }
        if (!result.flags.contains("CLOCK_BLOCKED")) {
            result.flags.add("CLOCK_BLOCKED");
        }
        return saveClockBlockRisk(attendanceRecord, result);
    }

    private AttendanceLocationRisk saveClockBlockRisk(AttendanceRecord attendanceRecord, RiskResult result)
    {
        AttendanceLocationRisk risk = buildBaseRisk(attendanceRecord);
        risk.setRiskScore(Math.max(result.score, intConfig("attendance_location_risk_block_score", 100)));
        risk.setRiskLevel("high");
        risk.setRiskFlags(join(result.flags));
        risk.setRiskReason(StringUtils.left(join(result.reasons), 500));
        risk.setDecision("block");
        risk.setProcessStatus(AttendanceLocationRisk.PROCESS_PENDING);
        fillPayloadFields(risk, attendanceRecord.getLocationRisk());
        attendanceLocationRiskMapper.insertAttendanceLocationRisk(risk);
        notifyManagersIfNeeded(risk);
        return risk;
    }

    private boolean isAndroidClockRequest(AttendanceRecord record)
    {
        return record != null && StringUtils.containsIgnoreCase(record.getDeviceType(), "android");
    }

    private boolean isClockBlockScope(AttendanceRecord record, RiskResult result)
    {
        AttendanceLocationRiskRequest payload = record.getLocationRisk();
        String platformText = StringUtils.lowerCase(StringUtils.defaultString(record.getDeviceType()))
            + "," + StringUtils.lowerCase(payload == null ? "" : StringUtils.defaultString(payload.getAppPlatform()));
        if (platformText.contains("android")) {
            return true;
        }
        Set<String> flags = collectRiskFlags(payload, result);
        if (platformText.contains("ios") && containsAny(flags,
            "IOS_SOFTWARE_SIMULATED_LOCATION",
            "IOS_IMPOSSIBLE_LOCATION_JUMP",
            "IOS_LOCATION_ATTRIBUTE_ANOMALY",
            "SERVER_IMPOSSIBLE_LOCATION_JUMP")) {
            return true;
        }
        return containsAny(flags,
            "MOCK_LOCATION_ENABLED",
            "MOCK_LOCATION_APP_SELECTED",
            "ANDROID_NATIVE_MOCK_LOCATION",
            "ROOT_BINARY_FOUND",
            "ROOT_BUILD_TAGS",
            "MAGISK_APP_FOUND",
            "HOOK_FRAMEWORK_APP",
            "EMULATOR_BUILD",
            "IOS_SOFTWARE_SIMULATED_LOCATION",
            "IOS_IMPOSSIBLE_LOCATION_JUMP",
            "IOS_LOCATION_ATTRIBUTE_ANOMALY",
            "SERVER_IMPOSSIBLE_LOCATION_JUMP");
    }

    private boolean hasHardBlockSignal(AttendanceLocationRiskRequest payload, RiskResult result)
    {
        if (payload == null) {
            return false;
        }
        if (Boolean.TRUE.equals(payload.getClientMocked()) || Boolean.TRUE.equals(payload.getMockLocationEnabled())) {
            return true;
        }
        Set<String> flags = collectRiskFlags(payload, result);
        return containsAny(flags,
            "CLIENT_MOCKED",
            "MOCK_PROVIDER",
            "MOCK_LOCATION_ENABLED",
            "MOCK_LOCATION_APP_SELECTED",
            "ANDROID_NATIVE_MOCK_LOCATION",
            "ROOT_BINARY_FOUND",
            "ROOT_BUILD_TAGS",
            "MAGISK_APP_FOUND",
            "HOOK_FRAMEWORK_APP",
            "EMULATOR_BUILD",
            "IOS_SOFTWARE_SIMULATED_LOCATION",
            "IOS_IMPOSSIBLE_LOCATION_JUMP",
            "IOS_LOCATION_ATTRIBUTE_ANOMALY",
            "SERVER_IMPOSSIBLE_LOCATION_JUMP");
    }

    private void evaluateServerLocationHistory(AttendanceRecord record, RiskResult result)
    {
        if (record == null || result == null || gpsTrackMapper == null || !isIosClockRequest(record)
            || record.getEmployeeId() == null || record.getGpsLat() == null || record.getGpsLng() == null) {
            return;
        }
        int windowMinutes = intConfig("attendance_ios_location_history_minutes", 30);
        Date clockTime = record.getClockTime() == null ? DateUtils.getNowDate() : record.getClockTime();
        Date beginTime = new Date(clockTime.getTime() - Math.max(1, windowMinutes) * 60L * 1000L);
        GpsTrack query = new GpsTrack();
        query.setEmployeeId(record.getEmployeeId());
        query.setBeginRecordTime(DateUtils.parseDateToStr("yyyy-MM-dd HH:mm:ss", beginTime));
        query.setEndRecordTime(DateUtils.parseDateToStr("yyyy-MM-dd HH:mm:ss", clockTime));
        List<GpsTrack> tracks = gpsTrackMapper.selectGpsTrackList(query);
        if (tracks == null || tracks.isEmpty()) {
            return;
        }
        double maxDistance = 0D;
        double maxSpeed = 0D;
        for (GpsTrack track : tracks) {
            if (track == null || track.getGpsLat() == null || track.getGpsLng() == null || track.getRecordTime() == null) {
                continue;
            }
            long seconds = Math.abs(clockTime.getTime() - track.getRecordTime().getTime()) / 1000L;
            if (seconds < 5 || seconds > windowMinutes * 60L) {
                continue;
            }
            double distance = calculateDistance(
                track.getGpsLat().doubleValue(),
                track.getGpsLng().doubleValue(),
                record.getGpsLat().doubleValue(),
                record.getGpsLng().doubleValue());
            double speed = distance / Math.max(1L, seconds);
            maxDistance = Math.max(maxDistance, distance);
            maxSpeed = Math.max(maxSpeed, speed);
        }
        int minDistance = intConfig("attendance_ios_impossible_jump_min_meters", 2000);
        int maxSpeedMps = intConfig("attendance_ios_impossible_jump_speed_mps", 70);
        if (maxDistance >= minDistance && maxSpeed >= maxSpeedMps) {
            addRisk(result, 100, "SERVER_IMPOSSIBLE_LOCATION_JUMP",
                "Recent GPS track and clock location imply impossible travel speed");
        }
    }

    private boolean isIosClockRequest(AttendanceRecord record)
    {
        if (record == null) {
            return false;
        }
        AttendanceLocationRiskRequest payload = record.getLocationRisk();
        String platformText = StringUtils.lowerCase(StringUtils.defaultString(record.getDeviceType()))
            + "," + StringUtils.lowerCase(payload == null ? "" : StringUtils.defaultString(payload.getAppPlatform()));
        return platformText.contains("ios");
    }

    private Set<String> collectRiskFlags(AttendanceLocationRiskRequest payload, RiskResult result)
    {
        Set<String> flags = new LinkedHashSet<>(result == null ? new LinkedHashSet<>() : result.flags);
        if (payload == null) {
            return flags;
        }
        if (payload.getRiskFlags() != null) {
            for (String flag : payload.getRiskFlags()) {
                String clean = StringUtils.trimToEmpty(flag);
                if (StringUtils.isNotBlank(clean)) {
                    flags.add(clean);
                }
            }
        }
        return flags;
    }

    private boolean containsAny(Set<String> flags, String... targets)
    {
        if (flags == null || flags.isEmpty()) {
            return false;
        }
        for (String target : targets) {
            if (flags.contains(target)) {
                return true;
            }
        }
        return false;
    }

    private boolean isOrdinaryClockInsideCompanyRadius(AttendanceRecord attendanceRecord)
    {
        if (attendanceRecord == null
            || !Long.valueOf(1L).equals(attendanceRecord.getAttendanceType())
            || Long.valueOf(1L).equals(attendanceRecord.getIsFieldWork())
            || attendanceRecord.getGpsLat() == null
            || attendanceRecord.getGpsLng() == null) {
            return false;
        }
        CompanyLocation companyLocation = companyLocationMapper.selectActiveLocation();
        if (companyLocation == null
            || companyLocation.getGpsLat() == null
            || companyLocation.getGpsLng() == null
            || companyLocation.getCheckRadius() == null) {
            return false;
        }
        double distance = calculateDistance(
            attendanceRecord.getGpsLat().doubleValue(),
            attendanceRecord.getGpsLng().doubleValue(),
            companyLocation.getGpsLat().doubleValue(),
            companyLocation.getGpsLng().doubleValue());
        return distance <= companyLocation.getCheckRadius();
    }

    private double calculateDistance(double lat1, double lng1, double lat2, double lng2)
    {
        double earthRadius = 6371000;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
            + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
            * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return earthRadius * c;
    }

    @Override
    public AttendanceLocationRisk selectAttendanceLocationRiskById(Long id)
    {
        return attendanceLocationRiskMapper.selectAttendanceLocationRiskById(id);
    }

    @Override
    public List<AttendanceLocationRisk> selectAttendanceLocationRiskList(AttendanceLocationRisk query)
    {
        return attendanceLocationRiskMapper.selectAttendanceLocationRiskList(query);
    }

    private void notifyManagersIfNeeded(AttendanceLocationRisk risk)
    {
        if (!shouldNotifyManagers(risk)) {
            return;
        }
        List<Long> userIds = sysUserMapper.selectUserIdsByRoleKeys(ATTENDANCE_RISK_NOTIFY_ROLE_KEYS);
        if (userIds == null || userIds.isEmpty()) {
            return;
        }
        Set<Long> receivers = new LinkedHashSet<>(userIds);
        receivers.remove(risk.getEmployeeId());
        if (receivers.isEmpty()) {
            return;
        }

        String title = "考勤异常提醒：疑似模拟定位";
        String content = buildRiskNotificationContent(risk);
        String extras = buildRiskPushExtras(risk);
        for (Long userId : receivers) {
            if (userId == null) {
                continue;
            }
            try {
                insertManagerNotice(userId, title, content);
                if (pushNotificationService != null) {
                    pushNotificationService.sendPushToUser(userId, title, content, extras);
                }
            } catch (Exception e) {
                log.warn("Send attendance location risk notification failed, userId={}, riskId={}", userId, risk.getId(), e);
            }
        }
    }

    private boolean shouldNotifyManagers(AttendanceLocationRisk risk)
    {
        if (risk == null) {
            return false;
        }
        String flags = "," + StringUtils.defaultString(risk.getRiskFlags()) + ",";
        return Integer.valueOf(1).equals(risk.getClientMocked())
            || Integer.valueOf(1).equals(risk.getMockLocationEnabled())
            || flags.contains(",MOCK_PROVIDER,")
            || flags.contains(",MOCK_LOCATION_ENABLED,")
            || flags.contains(",CLIENT_MOCKED,")
            || ("high".equalsIgnoreCase(risk.getRiskLevel()) && "block".equalsIgnoreCase(risk.getDecision()));
    }

    private void insertManagerNotice(Long userId, String title, String content)
    {
        SysUserNotice notice = new SysUserNotice();
        notice.setUserId(userId);
        notice.setTitle(StringUtils.left(title, 100));
        notice.setContent(StringUtils.left(content, 500));
        notice.setType("1");
        notice.setStatus("0");
        userNoticeService.insertUserNotice(notice);
    }

    private String buildRiskNotificationContent(AttendanceLocationRisk risk)
    {
        String employee = StringUtils.defaultIfBlank(risk.getEmployeeName(), "未知员工");
        String dept = StringUtils.defaultIfBlank(risk.getDeptName(), "未知部门");
        String flags = StringUtils.defaultIfBlank(risk.getRiskFlags(), "定位异常");
        String score = risk.getRiskScore() == null ? "0" : String.valueOf(risk.getRiskScore());
        String time = risk.getClockTime() == null ? "" : DateUtils.parseDateToStr("yyyy-MM-dd HH:mm:ss", risk.getClockTime());
        return employee + "（" + dept + "）打卡疑似使用模拟定位，请及时核查。"
            + "时间：" + time + "；风险：" + flags + "；评分：" + score;
    }

    private String buildRiskPushExtras(AttendanceLocationRisk risk)
    {
        long riskId = risk.getId() == null ? 0L : risk.getId();
        long recordId = risk.getRecordId() == null ? 0L : risk.getRecordId();
        return "{\"type\":\"attendance_risk\",\"action\":\"mock_location\",\"riskId\":" + riskId
            + ",\"recordId\":" + recordId + "}";
    }

    @Override
    public int markIgnored(Long id, Long operatorId, String remark)
    {
        return attendanceLocationRiskMapper.updateProcessStatus(
            id, AttendanceLocationRisk.PROCESS_IGNORED, operatorId, StringUtils.left(StringUtils.trimToEmpty(remark), 500));
    }

    @Override
    public int markConfirmed(Long id, Long operatorId, String remark)
    {
        return attendanceLocationRiskMapper.updateProcessStatus(
            id, AttendanceLocationRisk.PROCESS_CONFIRMED, operatorId, StringUtils.left(StringUtils.trimToEmpty(remark), 500));
    }

    @Override
    public int markPending(Long id, Long operatorId, String remark)
    {
        return attendanceLocationRiskMapper.updateProcessStatus(
            id, AttendanceLocationRisk.PROCESS_PENDING, operatorId, StringUtils.left(StringUtils.trimToEmpty(remark), 500));
    }

    @Override
    public int deleteAttendanceLocationRiskByIds(Long[] ids)
    {
        return attendanceLocationRiskMapper.deleteAttendanceLocationRiskByIds(ids);
    }

    private AttendanceLocationRisk buildBaseRisk(AttendanceRecord record)
    {
        AttendanceLocationRisk risk = new AttendanceLocationRisk();
        risk.setRecordId(record.getId());
        risk.setEmployeeId(record.getEmployeeId());
        risk.setEmployeeName(StringUtils.left(record.getEmployeeName(), 64));
        risk.setDeptId(record.getDeptId());
        risk.setDeptName(StringUtils.left(record.getDeptName(), 64));
        risk.setClockTime(record.getClockTime() == null ? DateUtils.getNowDate() : record.getClockTime());
        risk.setGpsLat(record.getGpsLat());
        risk.setGpsLng(record.getGpsLng());
        risk.setAddress(StringUtils.left(record.getAddress(), 500));
        risk.setTrustedDeviceId(StringUtils.left(record.getTrustedDeviceId(), 64));
        return risk;
    }

    private void fillPayloadFields(AttendanceLocationRisk risk, AttendanceLocationRiskRequest payload)
    {
        if (payload == null) {
            risk.setClientPayload(null);
            return;
        }
        risk.setGpsAccuracy(scale(payload.getGpsAccuracy()));
        risk.setGpsSpeed(scale(payload.getGpsSpeed()));
        risk.setGpsAltitude(scale(payload.getGpsAltitude()));
        risk.setProvider(StringUtils.left(payload.getProvider(), 40));
        risk.setClientMocked(toInt(payload.getClientMocked()));
        risk.setDeveloperMode(toInt(payload.getDeveloperMode()));
        risk.setMockLocationEnabled(toInt(payload.getMockLocationEnabled()));
        risk.setSampleCount(payload.getSampleCount());
        risk.setLocationStable(toInt(payload.getLocationStable()));
        risk.setMaxJumpDistance(scale(payload.getMaxJumpDistance()));
        risk.setMaxSpeedMps(scale(payload.getMaxSpeedMps()));
        risk.setDistanceToCompany(scale(payload.getDistanceToCompany()));
        risk.setWifiSsid(StringUtils.left(cleanWifiValue(payload.getWifiSsid()), 128));
        risk.setWifiBssid(StringUtils.left(cleanWifiValue(payload.getWifiBssid()), 64));
        risk.setNetworkType(StringUtils.left(payload.getNetworkType(), 32));
        risk.setClientIp(StringUtils.left(payload.getClientIp(), 64));
        risk.setOfficeIpMatched(officeIpConfigured() ? toInt(matchesOfficeIp(payload.getClientIp())) : null);
        risk.setClientTimeMillis(payload.getClientTimeMillis());
        risk.setTimezoneOffsetMinutes(payload.getTimezoneOffsetMinutes());
        risk.setClockSkewSeconds(clockSkewSeconds(payload.getClientTimeMillis()));
        risk.setAppPlatform(StringUtils.left(payload.getAppPlatform(), 32));
        risk.setAppVersion(StringUtils.left(payload.getAppVersion(), 50));
        try {
            risk.setClientPayload(StringUtils.left(OBJECT_MAPPER.writeValueAsString(payload), 4000));
        } catch (Exception e) {
            risk.setClientPayload(null);
        }
    }

    private RiskResult evaluate(AttendanceLocationRiskRequest payload)
    {
        RiskResult result = new RiskResult();
        if (payload == null) {
            addRisk(result, 20, "NO_CLIENT_EVIDENCE", "No client location risk evidence");
            return result;
        }
        if (Boolean.TRUE.equals(payload.getClientMocked())) {
            addRisk(result, 100, "MOCK_PROVIDER", "Location marked as mocked by system");
        }
        if (Boolean.TRUE.equals(payload.getMockLocationEnabled())) {
            addRisk(result, 80, "MOCK_LOCATION_ENABLED", "Mock location is enabled");
        }
        BigDecimal accuracy = payload.getGpsAccuracy();
        if (gt(accuracy, 100)) {
            addRisk(result, 70, "LOW_ACCURACY", "GPS accuracy is greater than 100m");
        } else if (gt(accuracy, 50)) {
            addRisk(result, 30, "MEDIUM_ACCURACY", "GPS accuracy is greater than 50m");
        }
        Integer sampleCount = payload.getSampleCount();
        if (sampleCount == null || sampleCount < 2) {
            addRisk(result, 10, "LOW_SAMPLE_COUNT", "Location sample count is low");
        }
        if (gt(payload.getMaxJumpDistance(), 500)) {
            addRisk(result, 60, "LOCATION_JUMP", "Short-time location jump is over 500m");
        } else if (gt(payload.getMaxJumpDistance(), 100)) {
            addRisk(result, 30, "LOCATION_JUMP_WARN", "Short-time location jump is over 100m");
        }
        if (gt(payload.getMaxSpeedMps(), 55)) {
            addRisk(result, 60, "IMPOSSIBLE_SPEED", "Calculated speed is over 55m/s");
        } else if (gt(payload.getMaxSpeedMps(), 15)) {
            addRisk(result, 30, "HIGH_SPEED", "Calculated speed is over 15m/s");
        }
        if (gt(payload.getMaxHistoricalJumpDistance(), intConfig("attendance_ios_impossible_jump_min_meters", 2000))
            && gt(payload.getMaxHistoricalSpeedMps(), intConfig("attendance_ios_impossible_jump_speed_mps", 70))) {
            addRisk(result, 100, "IOS_IMPOSSIBLE_LOCATION_JUMP",
                "Recent iOS location history and clock location imply impossible travel speed");
        }
        if (gt(payload.getDistanceToCompany(), intConfig("attendance_location_distance_block_meters", 1000))) {
            addRisk(result, 80, "FAR_FROM_COMPANY", "Distance to company is over block threshold");
        } else if (gt(payload.getDistanceToCompany(), intConfig("attendance_location_distance_review_meters", 300))) {
            addRisk(result, 40, "DISTANCE_WARN", "Distance to company is over review threshold");
        }
        evaluateWifi(result, payload);
        evaluateIp(result, payload);
        Integer skew = clockSkewSeconds(payload.getClientTimeMillis());
        if (skew != null) {
            int absSkew = Math.abs(skew);
            if (absSkew > intConfig("attendance_device_time_block_seconds", 300)) {
                addRisk(result, 70, "DEVICE_TIME_SKEW", "Client time differs from server time by more than 5 minutes");
            } else if (absSkew > intConfig("attendance_device_time_review_seconds", 60)) {
                addRisk(result, 25, "DEVICE_TIME_WARN", "Client time differs from server time by more than 1 minute");
            }
        }
        if (payload.getRiskFlags() != null) {
            for (String flag : payload.getRiskFlags()) {
                String clean = StringUtils.left(StringUtils.trimToEmpty(flag), 50);
                if (StringUtils.isNotBlank(clean) && !result.flags.contains(clean)) {
                    result.flags.add(clean);
                }
            }
        }
        return result;
    }

    private void addRisk(RiskResult result, int score, String flag, String reason)
    {
        result.score += score;
        if (!result.flags.contains(flag)) {
            result.flags.add(flag);
        }
        result.reasons.add(reason);
    }

    private void evaluateWifi(RiskResult result, AttendanceLocationRiskRequest payload)
    {
        String configuredSsids = configService.selectConfigByKey("attendance_office_wifi_ssids");
        String configuredBssids = configService.selectConfigByKey("attendance_office_wifi_bssids");
        boolean hasWifiRule = StringUtils.isNotBlank(configuredSsids) || StringUtils.isNotBlank(configuredBssids);
        String ssid = cleanWifiValue(payload.getWifiSsid());
        String bssid = cleanWifiValue(payload.getWifiBssid());
        if (!hasWifiRule) {
            return;
        }
        if (StringUtils.isBlank(ssid) && StringUtils.isBlank(bssid)) {
            addRisk(result, 15, "WIFI_NOT_COLLECTED", "Office Wi-Fi rule exists but client Wi-Fi evidence is missing");
            return;
        }
        boolean ssidMatched = matchesConfiguredValue(ssid, configuredSsids);
        boolean bssidMatched = matchesConfiguredValue(bssid, configuredBssids);
        if (!ssidMatched && !bssidMatched) {
            addRisk(result, 70, "OFFICE_WIFI_MISMATCH", "Current Wi-Fi does not match office Wi-Fi rules");
        }
    }

    private void evaluateIp(RiskResult result, AttendanceLocationRiskRequest payload)
    {
        if (!officeIpConfigured()) {
            return;
        }
        if (!matchesOfficeIp(payload.getClientIp())) {
            addRisk(result, 40, "OFFICE_IP_MISMATCH", "Client IP does not match office network rules");
        }
    }

    private String resolveRiskLevel(int score)
    {
        if (score >= intConfig("attendance_location_risk_block_score", 100)) {
            return "high";
        }
        if (score >= intConfig("attendance_location_risk_review_score", 70)) {
            return "medium";
        }
        return "low";
    }

    private String resolveDecision(int score)
    {
        String mode = StringUtils.defaultIfBlank(configService.selectConfigByKey("attendance_location_risk_mode"), "observe");
        if (!"block".equalsIgnoreCase(mode) && !"review".equalsIgnoreCase(mode)) {
            return "observe";
        }
        if ("block".equalsIgnoreCase(mode) && score >= intConfig("attendance_location_risk_block_score", 100)) {
            return "block";
        }
        if (score >= intConfig("attendance_location_risk_review_score", 70)) {
            return "review";
        }
        return "pass";
    }

    private boolean isEnabled()
    {
        String value = configService.selectConfigByKey("attendance_location_risk_enabled");
        return value == null || "true".equalsIgnoreCase(value) || "1".equals(value) || "yes".equalsIgnoreCase(value);
    }

    private String cleanWifiValue(String value)
    {
        String text = StringUtils.trimToEmpty(value);
        if (text.startsWith("\"") && text.endsWith("\"") && text.length() > 1) {
            text = text.substring(1, text.length() - 1);
        }
        return StringUtils.trimToNull(text);
    }

    private boolean matchesConfiguredValue(String value, String configured)
    {
        if (StringUtils.isBlank(value) || StringUtils.isBlank(configured)) {
            return false;
        }
        String normalized = value.trim();
        for (String item : configured.split(",")) {
            String rule = StringUtils.trimToEmpty(item);
            if (StringUtils.isBlank(rule)) {
                continue;
            }
            if (StringUtils.equalsIgnoreCase(normalized, rule)) {
                return true;
            }
        }
        return false;
    }

    private boolean matchesOfficeIp(String ip)
    {
        String configured = configService.selectConfigByKey("attendance_office_ip_patterns");
        if (StringUtils.isBlank(ip) || StringUtils.isBlank(configured)) {
            return false;
        }
        String cleanIp = ip.trim();
        for (String item : configured.split(",")) {
            String rule = StringUtils.trimToEmpty(item);
            if (StringUtils.isBlank(rule)) {
                continue;
            }
            if (matchesIpPattern(cleanIp, rule)) {
                return true;
            }
        }
        return false;
    }

    private boolean officeIpConfigured()
    {
        return StringUtils.isNotBlank(configService.selectConfigByKey("attendance_office_ip_patterns"));
    }

    private boolean matchesIpPattern(String ip, String rule)
    {
        if (StringUtils.equals(ip, rule)) {
            return true;
        }
        if (rule.endsWith("*")) {
            return ip.startsWith(rule.substring(0, rule.length() - 1));
        }
        if (rule.contains("/")) {
            return matchesCidr(ip, rule);
        }
        return false;
    }

    private boolean matchesCidr(String ip, String cidr)
    {
        try {
            String[] parts = cidr.split("/");
            if (parts.length != 2) {
                return false;
            }
            byte[] address = InetAddress.getByName(ip).getAddress();
            byte[] network = InetAddress.getByName(parts[0]).getAddress();
            if (address.length != network.length) {
                return false;
            }
            int prefix = Integer.parseInt(parts[1]);
            if (prefix < 0 || prefix > address.length * 8) {
                return false;
            }
            int fullBytes = prefix / 8;
            int remainingBits = prefix % 8;
            for (int i = 0; i < fullBytes; i++) {
                if (address[i] != network[i]) {
                    return false;
                }
            }
            if (remainingBits == 0) {
                return true;
            }
            int mask = (-1) << (8 - remainingBits);
            return (address[fullBytes] & mask) == (network[fullBytes] & mask);
        } catch (Exception e) {
            return false;
        }
    }

    private Integer clockSkewSeconds(Long clientTimeMillis)
    {
        if (clientTimeMillis == null || clientTimeMillis <= 0) {
            return null;
        }
        long diff = DateUtils.getNowDate().getTime() - clientTimeMillis;
        return (int) Math.max(Math.min(diff / 1000, Integer.MAX_VALUE), Integer.MIN_VALUE);
    }

    private int intConfig(String key, int fallback)
    {
        String value = configService.selectConfigByKey(key);
        try {
            return StringUtils.isBlank(value) ? fallback : Integer.parseInt(value.trim());
        } catch (Exception e) {
            return fallback;
        }
    }

    private boolean gt(BigDecimal value, int threshold)
    {
        return value != null && value.compareTo(BigDecimal.valueOf(threshold)) > 0;
    }

    private BigDecimal scale(BigDecimal value)
    {
        return value == null ? null : value.setScale(2, RoundingMode.HALF_UP);
    }

    private Integer toInt(Boolean value)
    {
        if (value == null) {
            return null;
        }
        return value ? 1 : 0;
    }

    private String join(List<String> values)
    {
        if (values == null || values.isEmpty()) {
            return "";
        }
        StringJoiner joiner = new StringJoiner(",");
        for (String value : values) {
            if (StringUtils.isNotBlank(value)) {
                joiner.add(value);
            }
        }
        return joiner.toString();
    }

    private static class RiskResult
    {
        private int score = 0;
        private final List<String> flags = new ArrayList<>();
        private final List<String> reasons = new ArrayList<>();
    }
}
