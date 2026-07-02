package com.ruoyi.system.service.impl;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.ruoyi.common.utils.AttendanceUtils;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.system.domain.CompanyLocation;
import com.ruoyi.system.domain.AttendanceLocationRisk;
import com.ruoyi.system.domain.DayOffAdjustment;
import com.ruoyi.system.domain.LeaveApplication;
import com.ruoyi.system.domain.TrustedDevice;
import com.ruoyi.system.domain.UserDevice;
import com.ruoyi.system.domain.dto.AttendanceLocationRiskRequest;
import com.ruoyi.system.mapper.AttendanceConfigMapper;
import com.ruoyi.system.mapper.CompanyLocationMapper;
import com.ruoyi.system.mapper.DayOffAdjustmentMapper;
import com.ruoyi.system.mapper.LeaveApplicationMapper;
import com.ruoyi.system.mapper.SysUserMapper;
import com.ruoyi.system.mapper.TrustedDeviceMapper;
import com.ruoyi.system.mapper.UserDeviceMapper;
import com.ruoyi.system.service.IAttendanceLocationRiskService;
import com.ruoyi.system.service.IAnnualLeaveQuotaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.system.mapper.AttendanceRecordMapper;
import com.ruoyi.system.domain.AttendanceRecord;
import com.ruoyi.system.service.IAttendanceRecordService;

/**
 * 鑰冨嫟璁板綍Service涓氬姟灞傚鐞?
 *
 * @author 浼婄敻
 * @date 2026-02-20
 */
@Service
public class AttendanceRecordServiceImpl implements IAttendanceRecordService {
    private static final Logger log = LoggerFactory.getLogger(AttendanceRecordServiceImpl.class);
    private static final boolean TEMP_ALLOW_ALL_DAY_CLOCK_FOR_TRUSTED_DEVICE_TEST = false;

    @Autowired
    private AttendanceRecordMapper attendanceRecordMapper;

    @Autowired
    private AttendanceConfigMapper attendanceConfigMapper;

    @Autowired
    private CompanyLocationMapper companyLocationMapper;

    @Autowired
    private DayOffAdjustmentMapper dayOffAdjustmentMapper;

    @Autowired
    private LeaveApplicationMapper leaveApplicationMapper;

    @Autowired
    private IAnnualLeaveQuotaService annualLeaveQuotaService;

    @Autowired
    private UserDeviceMapper userDeviceMapper;

    @Autowired
    private TrustedDeviceMapper trustedDeviceMapper;

    @Autowired
    private SysUserMapper sysUserMapper;

    @Autowired
    private IAttendanceLocationRiskService attendanceLocationRiskService;

    /**
     * 鏌ヨ鑰冨嫟璁板綍
     * 
     * @param id 鑰冨嫟璁板綍涓婚敭
     * @return 鑰冨嫟璁板綍
     */
    @Override
    public AttendanceRecord selectAttendanceRecordById(Long id) {
        return attendanceRecordMapper.selectAttendanceRecordById(id);
    }

    /**
     * 鏌ヨ鑰冨嫟璁板綍鍒楄〃
     * 
     * @param attendanceRecord 鑰冨嫟璁板綍
     * @return 鑰冨嫟璁板綍
     */
    @Override
    public List<AttendanceRecord> selectAttendanceRecordList(AttendanceRecord attendanceRecord) {
        return attendanceRecordMapper.selectAttendanceRecordList(attendanceRecord);
    }

    /**
     * 鏂板鑰冨嫟璁板綍
     * 
     * @param attendanceRecord 鑰冨嫟璁板綍
     * @return 缁撴灉
     */
    @Override
    public int insertAttendanceRecord(AttendanceRecord attendanceRecord) {
        attendanceRecord.setCreateTime(DateUtils.getNowDate());
        return attendanceRecordMapper.insertAttendanceRecord(attendanceRecord);
    }

    /**
     * 淇敼鑰冨嫟璁板綍
     * 
     * @param attendanceRecord 鑰冨嫟璁板綍
     * @return 缁撴灉
     */
    @Override
    public int updateAttendanceRecord(AttendanceRecord attendanceRecord) {
        attendanceRecord.setUpdateTime(DateUtils.getNowDate());
        return attendanceRecordMapper.updateAttendanceRecord(attendanceRecord);
    }

    /**
     * 鎵归噺鍒犻櫎鑰冨嫟璁板綍
     * 
     * @param ids 闇€瑕佸垹闄ょ殑鑰冨嫟璁板綍涓婚敭
     * @return 缁撴灉
     */
    @Override
    public int deleteAttendanceRecordByIds(Long[] ids) {
        return attendanceRecordMapper.deleteAttendanceRecordByIds(ids);
    }

    /**
     * 鍒犻櫎鑰冨嫟璁板綍淇℃伅
     *
     * @param id 鑰冨嫟璁板綍涓婚敭
     * @return 缁撴灉
     */
    @Override
    public int deleteAttendanceRecordById(Long id) {
        return attendanceRecordMapper.deleteAttendanceRecordById(id);
    }

    /**
     * 鍛樺伐鎵撳崱
     *
     * @param attendanceRecord 鎵撳崱淇℃伅
     * @return 缁撴灉
     */
    @Override
    public int clockIn(AttendanceRecord attendanceRecord) {
        Date now = DateUtils.getNowDate();
        attendanceRecord.setClockTime(now);
        if (attendanceRecord.getCreateTime() == null) {
            attendanceRecord.setCreateTime(now);
        }
        normalizeClockRequest(attendanceRecord);
        if (StringUtils.isNotBlank(attendanceRecord.getClockRequestId())
            && attendanceRecord.getEmployeeId() != null) {
            AttendanceRecord existingRequest = attendanceRecordMapper.selectByEmployeeAndRequestId(
                attendanceRecord.getEmployeeId(), attendanceRecord.getClockRequestId());
            if (existingRequest != null) {
                return 1;
            }
        }

        LocalTime clockTime = now.toInstant().atZone(ZoneId.systemDefault()).toLocalTime();
        LocalDate clockDate = now.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();

        // 1. GPS validation when not field work.
        boolean isFieldWork = Long.valueOf(2L).equals(attendanceRecord.getAttendanceType())
                || Long.valueOf(1L).equals(attendanceRecord.getIsFieldWork());
        UserDevice clockDeviceOwner = validateClockSecurity(attendanceRecord, isFieldWork);
        AttendanceLocationRisk blockedLocationRisk = attendanceLocationRiskService.evaluateClockBlock(attendanceRecord);
        if (blockedLocationRisk != null) {
            throw new ServiceException(buildClockBlockMessage(blockedLocationRisk));
        }
        if (!isFieldWork) {
            CompanyLocation companyLocation = companyLocationMapper.selectActiveLocation();
            if (companyLocation != null) {
                double distance = calculateDistance(
                        attendanceRecord.getGpsLat().doubleValue(),
                        attendanceRecord.getGpsLng().doubleValue(),
                        companyLocation.getGpsLat().doubleValue(),
                        companyLocation.getGpsLng().doubleValue());
                if (distance > companyLocation.getCheckRadius()) {
                    throw new ServiceException("不在打卡范围内，请到公司附近打卡");
                }
            }
        }

        // 2. Read time configs.
        String workStartTime;
        int month = clockDate.getMonthValue();
        if (month >= 5 && month <= 9) {
            workStartTime = attendanceConfigMapper.selectConfigValueByKey("summer_work_start_time");
        } else {
            workStartTime = attendanceConfigMapper.selectConfigValueByKey("winter_work_start_time");
        }
        String workEndTime = attendanceConfigMapper.selectConfigValueByKey("work_end_time");
        String clockOutStartTime = attendanceConfigMapper.selectConfigValueByKey("clock_out_start_time");
        String clockOutEndTime = attendanceConfigMapper.selectConfigValueByKey("clock_out_end_time");
        String afternoonStartTime = attendanceConfigMapper.selectConfigValueByKey("pm_start_time");
        String afternoonCheckinStart = attendanceConfigMapper.selectConfigValueByKey("pm_checkin_earliest");
        String afternoonCheckinEnd = attendanceConfigMapper.selectConfigValueByKey("pm_checkin_latest");

        workStartTime = normalizeTime(workStartTime, "09:00:00");
        workEndTime = normalizeTime(workEndTime, "17:30:00");
        clockOutStartTime = normalizeOptionalTime(clockOutStartTime);
        clockOutEndTime = normalizeOptionalTime(clockOutEndTime);
        afternoonStartTime = normalizeTime(afternoonStartTime, "13:30:00");
        afternoonCheckinStart = normalizeTime(afternoonCheckinStart, "13:00:00");
        afternoonCheckinEnd = normalizeTime(afternoonCheckinEnd, "14:00:00");

        LocalTime startTime = LocalTime.parse(workStartTime);
        LocalTime endTime = LocalTime.parse(workEndTime);
        LocalTime afternoonStart = LocalTime.parse(afternoonStartTime);
        LocalTime afternoonCheckinStartTime = LocalTime.parse(afternoonCheckinStart);
        LocalTime afternoonCheckinEndTime = LocalTime.parse(afternoonCheckinEnd);

        LocalTime morningWindowStart = startTime.minusMinutes(30);
        LocalTime morningWindowEnd = startTime.plusMinutes(30);
        LocalTime legacyEveningWindowStart = endTime.minusMinutes(30);
        LocalTime legacyEveningWindowEnd = endTime.plusMinutes(30);
        LocalTime eveningWindowStart = clockOutStartTime != null ? LocalTime.parse(clockOutStartTime) : legacyEveningWindowStart;
        LocalTime eveningWindowEnd = clockOutEndTime != null ? LocalTime.parse(clockOutEndTime) : legacyEveningWindowEnd;
        if (eveningWindowStart.isAfter(eveningWindowEnd)) {
            eveningWindowStart = legacyEveningWindowStart;
            eveningWindowEnd = legacyEveningWindowEnd;
        }

        String clockDateStr = DateUtils.parseDateToStr("yyyy-MM-dd", now);
        Long clockType;
        boolean isAfternoonCheckIn = false;
        if (isWithin(clockTime, morningWindowStart, morningWindowEnd)) {
            clockType = 1L;
        } else if (isWithin(clockTime, afternoonCheckinStartTime, afternoonCheckinEndTime)) {
            clockType = 1L;
            isAfternoonCheckIn = true;
        } else if (isWithin(clockTime, eveningWindowStart, eveningWindowEnd)) {
            clockType = 2L;
        } else {
            if (TEMP_ALLOW_ALL_DAY_CLOCK_FOR_TRUSTED_DEVICE_TEST) {
                AttendanceRecord clockInRecord = attendanceRecordMapper.selectRecordByEmployeeDateAndClockType(
                    attendanceRecord.getEmployeeId(), 1L, clockDateStr);
                clockType = clockInRecord == null || isOffRecord(clockInRecord) ? 1L : 2L;
            } else {
                throw new ServiceException("不在打卡时间范围内（上班 " + morningWindowStart + "-" + morningWindowEnd
                    + "，下午上班 " + afternoonCheckinStartTime + "-" + afternoonCheckinEndTime
                    + "，下班 " + eveningWindowStart + "-" + eveningWindowEnd + "），无法打卡");
            }
        }

        AttendanceRecord existing = attendanceRecordMapper.selectRecordByEmployeeDateAndClockType(
            attendanceRecord.getEmployeeId(), clockType, clockDateStr);
        boolean canOverrideMorningAbsenceWithAfternoonCheckIn = existing != null
            && Long.valueOf(1L).equals(clockType)
            && isAfternoonCheckIn
            && isAbsenceRecord(existing);
        if (existing != null && !isOffRecord(existing) && !canOverrideMorningAbsenceWithAfternoonCheckIn) {
            String clockTypeName = clockType == 1L ? "上班" : "下班";
            throw new ServiceException("今天已经" + clockTypeName + "打卡，请勿重复打卡");
        }
        attendanceRecord.setClockType(clockType);
        if (isAfternoonCheckIn) {
            attendanceRecord.setIsHalfDay(1);
        }

        if (attendanceRecord.getAttendanceType() == null) {
            attendanceRecord.setAttendanceType(isFieldWork ? 2L : 1L);
        }

        String lateGraceStr = attendanceConfigMapper.selectConfigValueByKey("late_grace_minutes");
        String earlyGraceStr = attendanceConfigMapper.selectConfigValueByKey("early_grace_minutes");

        int lateGrace = lateGraceStr != null ? Integer.parseInt(lateGraceStr) : 0;
        int earlyGrace = earlyGraceStr != null ? Integer.parseInt(earlyGraceStr) : 0;

        if (clockType == 1L) {
            String compareStart = isAfternoonCheckIn ? afternoonStartTime : workStartTime;
            if (AttendanceUtils.isLate(clockTime, compareStart, lateGrace)) {
                attendanceRecord.setStatus(1L);
            } else {
                attendanceRecord.setStatus(0L);
            }
        } else {
            if (AttendanceUtils.isEarlyLeave(clockTime, workEndTime, earlyGrace)) {
                attendanceRecord.setStatus(2L);
            } else {
                attendanceRecord.setStatus(0L);
            }
        }

        validateLateProofIfRequired(attendanceRecord);
        fillClockRiskDefaults(attendanceRecord);

        if (existing != null) {
            if (Long.valueOf(6L).equals(existing.getStatus())) {
                insertDayOffAdjustment(attendanceRecord.getEmployeeId(), clockDate, now);
            }
            if (Long.valueOf(5L).equals(existing.getStatus()) && Long.valueOf(3L).equals(existing.getAttendanceType())) {
                restoreAnnualLeaveIfNeeded(attendanceRecord.getEmployeeId(), clockDateStr);
            }
        }

        int rows = attendanceRecordMapper.insertAttendanceRecord(attendanceRecord);
        try {
            AttendanceLocationRisk locationRisk = attendanceLocationRiskService.evaluateAndSave(attendanceRecord);
            if (mergeLocationRisk(attendanceRecord, locationRisk)) {
                attendanceRecordMapper.updateAttendanceRecord(attendanceRecord);
            }
        } catch (Exception e) {
            log.warn("Location risk evaluation failed for attendance record {}", attendanceRecord.getId(), e);
        }
        registerClockDevice(attendanceRecord, clockDeviceOwner);
        return rows;
    }

    private String buildClockBlockMessage(AttendanceLocationRisk locationRisk)
    {
        if (locationRisk == null) {
            return "\u68c0\u6d4b\u5230\u8bbe\u5907\u73af\u5883\u5f02\u5e38\uff0c\u6253\u5361\u5931\u8d25\uff0c\u7cfb\u7edf\u5df2\u8bb0\u5f55\u672c\u6b21\u5f02\u5e38";
        }
        String flags = "," + StringUtils.defaultString(locationRisk.getRiskFlags()) + ",";
        if (flags.contains(",CLIENT_MOCKED,")
            || flags.contains(",MOCK_PROVIDER,")
            || flags.contains(",MOCK_LOCATION_ENABLED,")
            || flags.contains(",MOCK_LOCATION_APP_SELECTED,")
            || flags.contains(",ANDROID_NATIVE_MOCK_LOCATION,")
            || flags.contains(",IOS_SOFTWARE_SIMULATED_LOCATION,")
            || flags.contains(",IOS_IMPOSSIBLE_LOCATION_JUMP,")
            || flags.contains(",IOS_LOCATION_ATTRIBUTE_ANOMALY,")
            || flags.contains(",SERVER_IMPOSSIBLE_LOCATION_JUMP,")) {
            return "\u68c0\u6d4b\u5230\u865a\u62df\u5b9a\u4f4d\uff0c\u6253\u5361\u5931\u8d25\uff0c\u7cfb\u7edf\u5df2\u8bb0\u5f55\u672c\u6b21\u5f02\u5e38";
        }
        return "\u68c0\u6d4b\u5230\u8bbe\u5907\u73af\u5883\u5f02\u5e38\uff0c\u6253\u5361\u5931\u8d25\uff0c\u7cfb\u7edf\u5df2\u8bb0\u5f55\u672c\u6b21\u5f02\u5e38";
    }

    private void fillClockRiskDefaults(AttendanceRecord attendanceRecord)
    {
        if (StringUtils.isBlank(attendanceRecord.getRiskLevel())) {
            attendanceRecord.setRiskLevel(StringUtils.isBlank(attendanceRecord.getDeviceRiskType()) ? "low" : "medium");
        }
        if (StringUtils.isBlank(attendanceRecord.getAbnormalProcessStatus())) {
            attendanceRecord.setAbnormalProcessStatus(StringUtils.isBlank(attendanceRecord.getDeviceRiskType()) ? "none" : "pending");
        }
    }

    private boolean mergeLocationRisk(AttendanceRecord attendanceRecord, AttendanceLocationRisk locationRisk)
    {
        if (attendanceRecord == null || locationRisk == null || StringUtils.isBlank(locationRisk.getRiskLevel())) {
            return false;
        }
        if ("low".equals(locationRisk.getRiskLevel()) && locationRisk.getRiskScore() != null && locationRisk.getRiskScore() < 70) {
            return false;
        }
        String mergedLevel = maxRiskLevel(attendanceRecord.getRiskLevel(), locationRisk.getRiskLevel());
        String mergedTypes = appendRiskTypes(attendanceRecord.getRiskTypes(), "LOCATION_RISK", locationRisk.getRiskFlags());
        boolean changed = !StringUtils.equals(attendanceRecord.getRiskLevel(), mergedLevel)
            || !StringUtils.equals(attendanceRecord.getRiskTypes(), mergedTypes);
        if (changed) {
            attendanceRecord.setRiskLevel(mergedLevel);
            attendanceRecord.setRiskTypes(StringUtils.left(mergedTypes, 500));
            attendanceRecord.setUpdateTime(DateUtils.getNowDate());
        }
        return changed;
    }

    private String maxRiskLevel(String current, String incoming)
    {
        return riskRank(incoming) > riskRank(current) ? incoming : StringUtils.defaultIfBlank(current, incoming);
    }

    private int riskRank(String level)
    {
        if ("high".equals(level)) {
            return 3;
        }
        if ("medium".equals(level)) {
            return 2;
        }
        if ("low".equals(level)) {
            return 1;
        }
        return 0;
    }

    private String appendRiskTypes(String current, String... values)
    {
        java.util.LinkedHashSet<String> items = new java.util.LinkedHashSet<>();
        addRiskTypeValues(items, current);
        if (values != null) {
            for (String value : values) {
                addRiskTypeValues(items, value);
            }
        }
        return StringUtils.join(items, ",");
    }

    private void addRiskTypeValues(java.util.LinkedHashSet<String> items, String value)
    {
        if (StringUtils.isBlank(value)) {
            return;
        }
        for (String item : value.split(",")) {
            String clean = StringUtils.left(StringUtils.trimToEmpty(item), 50);
            if (StringUtils.isNotBlank(clean)) {
                items.add(clean);
            }
        }
    }

    private UserDevice validateClockSecurity(AttendanceRecord attendanceRecord, boolean isFieldWork)
    {
        if (attendanceRecord.getGpsLat() == null || attendanceRecord.getGpsLng() == null) {
            throw new ServiceException("\u6253\u5361\u5fc5\u987b\u63d0\u4ea4GPS\u5b9a\u4f4d");
        }
        if (isFieldWork) {
            if (StringUtils.isBlank(attendanceRecord.getFieldReason())) {
                throw new ServiceException("\u5916\u52e4\u6253\u5361\u5fc5\u987b\u586b\u5199\u5907\u6ce8");
            }
            if (StringUtils.isBlank(attendanceRecord.getScenePhoto())) {
                throw new ServiceException("\u5916\u52e4\u6253\u5361\u5fc5\u987b\u4e0a\u4f20\u73b0\u573a\u7167\u7247");
            }
            attendanceRecord.setFieldReason(StringUtils.left(attendanceRecord.getFieldReason().trim(), 500));
            attendanceRecord.setScenePhoto(StringUtils.left(attendanceRecord.getScenePhoto().trim(), 500));
        }

        if (!isLocalDeviceRiskEnabled()) {
            return null;
        }

        UserDevice deviceOwner = findClockDeviceOwner(attendanceRecord);
        TrustedDevice trustedDevice = findTrustedDevice(attendanceRecord);
        String riskType = resolveDeviceRiskType(attendanceRecord, trustedDevice, deviceOwner);
        boolean deviceMismatch = "OTHER_USER_PRIMARY_DEVICE".equals(riskType) || "OTHER_USER_DEVICE".equals(riskType);
        if (StringUtils.isNotBlank(riskType)) {
            applyDeviceRisk(attendanceRecord, trustedDevice, deviceOwner, riskType);
        }
        appendDeviceAudit(attendanceRecord, deviceOwner, deviceMismatch);
        return deviceOwner;
    }

    private boolean isLocalDeviceRiskEnabled()
    {
        String value = attendanceConfigMapper.selectConfigValueByKey("local_device_risk_enabled");
        String text = normalizeConfigValue(value);
        if (StringUtils.isBlank(text)) {
            return true;
        }
        return "true".equalsIgnoreCase(text) || "1".equals(text) || "yes".equalsIgnoreCase(text);
    }

    private String normalizeConfigValue(String value)
    {
        if (value == null) {
            return "";
        }
        return value.trim().replaceAll("^\"|\"$", "");
    }

    private void normalizeClockRequest(AttendanceRecord attendanceRecord)
    {
        if (StringUtils.isNotBlank(attendanceRecord.getClockRequestId())) {
            attendanceRecord.setClockRequestId(StringUtils.left(attendanceRecord.getClockRequestId().trim(), 64));
        }
    }

    private TrustedDevice findTrustedDevice(AttendanceRecord attendanceRecord)
    {
        if (StringUtils.isBlank(attendanceRecord.getTrustedDeviceId())) {
            return null;
        }
        return trustedDeviceMapper.selectByDeviceId(attendanceRecord.getTrustedDeviceId().trim());
    }

    private String resolveDeviceRiskType(AttendanceRecord attendanceRecord, TrustedDevice trustedDevice, UserDevice deviceOwner)
    {
        if (StringUtils.isNotBlank(attendanceRecord.getTrustedDeviceId())) {
            if (trustedDevice == null || trustedDevice.getUserId() == null) {
                return "UNKNOWN_TRUSTED_DEVICE";
            }
            if (attendanceRecord.getEmployeeId() != null && !attendanceRecord.getEmployeeId().equals(trustedDevice.getUserId())) {
                return Integer.valueOf(1).equals(trustedDevice.getIsPrimary()) ? "OTHER_USER_PRIMARY_DEVICE" : "OTHER_USER_DEVICE";
            }
            TrustedDevice primary = attendanceRecord.getEmployeeId() == null
                ? null : trustedDeviceMapper.selectPrimaryActiveByUserId(attendanceRecord.getEmployeeId());
            if (primary == null
                && TrustedDevice.STATUS_PENDING.equals(trustedDevice.getStatus())
                && !Integer.valueOf(1).equals(trustedDevice.getIsPrimary())) {
                return null;
            }
            TrustedDevice otherUserDevice = findOtherUserPrimaryTrustedDevice(trustedDevice, attendanceRecord.getEmployeeId());
            if (otherUserDevice != null) {
                return Integer.valueOf(1).equals(otherUserDevice.getIsPrimary()) ? "OTHER_USER_PRIMARY_DEVICE" : "OTHER_USER_DEVICE";
            }
            if (!TrustedDevice.STATUS_ACTIVE.equals(trustedDevice.getStatus())) {
                return "CURRENT_DEVICE_NOT_ACTIVE";
            }
            if (!Integer.valueOf(1).equals(trustedDevice.getIsPrimary())) {
                return "NON_PRIMARY_DEVICE";
            }
            return StringUtils.trimToNull(attendanceRecord.getDeviceRiskType());
        }
        if (deviceOwner != null && deviceOwner.getUserId() != null && attendanceRecord.getEmployeeId() != null
            && !deviceOwner.getUserId().equals(attendanceRecord.getEmployeeId())) {
            return "OTHER_USER_DEVICE";
        }
        return StringUtils.trimToNull(attendanceRecord.getDeviceRiskType());
    }

    private TrustedDevice findOtherUserPrimaryTrustedDevice(TrustedDevice trustedDevice, Long currentUserId)
    {
        if (trustedDevice == null || currentUserId == null || StringUtils.isBlank(trustedDevice.getDeviceFingerprintHash())) {
            return null;
        }
        return trustedDeviceMapper.selectOtherUserPrimaryByFingerprintHash(trustedDevice.getDeviceFingerprintHash(), currentUserId);
    }

    private void applyDeviceRisk(AttendanceRecord attendanceRecord, TrustedDevice trustedDevice, UserDevice deviceOwner, String riskType)
    {
        boolean confirmed = Long.valueOf(1L).equals(attendanceRecord.getDeviceRiskConfirmed())
            || Long.valueOf(1L).equals(attendanceRecord.getDeviceMismatchConfirmed());
        if (!confirmed) {
            Long ownerId = resolveDeviceOwnerId(trustedDevice, deviceOwner);
            String ownerName = getDeviceOwnerName(ownerId);
            throw new ServiceException(buildDeviceRiskConfirmMessage(riskType, ownerName));
        }
        String proofPhoto = StringUtils.defaultIfBlank(attendanceRecord.getAbnormalScenePhoto(), attendanceRecord.getScenePhoto());
        if (StringUtils.isBlank(proofPhoto)) {
            throw new ServiceException("异常设备打卡必须拍摄现场照片");
        }
        if (StringUtils.isBlank(attendanceRecord.getAbnormalRemark())) {
            throw new ServiceException("异常设备打卡必须填写原因");
        }
        Long ownerId = resolveDeviceOwnerId(trustedDevice, deviceOwner);
        String ownerName = getDeviceOwnerName(ownerId);
        attendanceRecord.setRiskLevel(StringUtils.defaultIfBlank(attendanceRecord.getRiskLevel(), "medium"));
        attendanceRecord.setRiskTypes(StringUtils.left(StringUtils.defaultIfBlank(attendanceRecord.getRiskTypes(), riskType), 500));
        attendanceRecord.setDeviceRiskType(StringUtils.left(riskType, 40));
        attendanceRecord.setDeviceRiskConfirmed(1L);
        attendanceRecord.setDeviceMismatchConfirmed(1L);
        attendanceRecord.setDeviceOwnerId(ownerId);
        attendanceRecord.setDeviceOwnerName(StringUtils.left(ownerName, 64));
        attendanceRecord.setAbnormalScenePhoto(StringUtils.left(proofPhoto.trim(), 500));
        attendanceRecord.setScenePhoto(StringUtils.left(proofPhoto.trim(), 500));
        attendanceRecord.setAbnormalRemark(StringUtils.left(attendanceRecord.getAbnormalRemark().trim(), 500));
        attendanceRecord.setAbnormalProcessStatus(StringUtils.defaultIfBlank(attendanceRecord.getAbnormalProcessStatus(), "pending"));
    }

    private String buildDeviceRiskConfirmMessage(String riskType, String ownerName)
    {
        String action = "继续打卡需拍摄现场照片并填写原因";
        if ("OTHER_USER_PRIMARY_DEVICE".equals(riskType)) {
            return "当前手机是" + ownerName + "的主考勤手机，" + action;
        }
        if ("OTHER_USER_DEVICE".equals(riskType)) {
            return "当前手机已登记在" + ownerName + "账号下，" + action;
        }
        if ("NON_PRIMARY_DEVICE".equals(riskType)) {
            return "当前手机不是你的主考勤手机，" + action;
        }
        if ("CURRENT_DEVICE_NOT_ACTIVE".equals(riskType)) {
            return "当前手机待确认，" + action;
        }
        if ("UNKNOWN_TRUSTED_DEVICE".equals(riskType)) {
            return "当前手机没有考勤记录，" + action;
        }
        return "当前手机存在考勤风险，" + action;
    }

    private Long resolveDeviceOwnerId(TrustedDevice trustedDevice, UserDevice deviceOwner)
    {
        if (trustedDevice != null && StringUtils.isNotBlank(trustedDevice.getDeviceFingerprintHash())) {
            Long currentUserId = trustedDevice.getUserId();
            if (currentUserId == null && deviceOwner != null) {
                currentUserId = deviceOwner.getUserId();
            }
            TrustedDevice otherUserDevice = currentUserId == null ? null
                : trustedDeviceMapper.selectOtherUserPrimaryByFingerprintHash(trustedDevice.getDeviceFingerprintHash(), currentUserId);
            if (otherUserDevice != null && otherUserDevice.getUserId() != null) {
                return otherUserDevice.getUserId();
            }
        }
        if (trustedDevice != null && trustedDevice.getUserId() != null) {
            return trustedDevice.getUserId();
        }
        return deviceOwner == null ? null : deviceOwner.getUserId();
    }

    private UserDevice findClockDeviceOwner(AttendanceRecord attendanceRecord)
    {
        if (StringUtils.isBlank(attendanceRecord.getDeviceToken())) {
            return null;
        }
        return userDeviceMapper.selectActiveByDeviceToken(attendanceRecord.getDeviceToken().trim());
    }

    private String getDeviceOwnerName(Long userId)
    {
        if (userId == null) {
            return "\u5176\u4ed6\u540c\u4e8b";
        }
        SysUser user = sysUserMapper.selectUserById(userId);
        if (user == null) {
            return "\u5176\u4ed6\u540c\u4e8b";
        }
        if (StringUtils.isNotBlank(user.getNickName())) {
            return user.getNickName();
        }
        return StringUtils.defaultIfBlank(user.getUserName(), "\u5176\u4ed6\u540c\u4e8b");
    }

    private void appendDeviceAudit(AttendanceRecord attendanceRecord, UserDevice deviceOwner, boolean deviceMismatch)
    {
        if (StringUtils.isBlank(attendanceRecord.getDeviceToken())
            && StringUtils.isBlank(attendanceRecord.getDeviceType())
            && StringUtils.isBlank(attendanceRecord.getDeviceModel())) {
            return;
        }
        String audit = "deviceToken=" + maskDeviceToken(attendanceRecord.getDeviceToken())
            + ", deviceType=" + safeAuditValue(attendanceRecord.getDeviceType(), 32)
            + ", deviceModel=" + safeAuditValue(attendanceRecord.getDeviceModel(), 80)
            + ", deviceMismatch=" + (deviceMismatch ? "1" : "0")
            + ", deviceRisk=" + safeAuditValue(attendanceRecord.getDeviceRiskType(), 40);
        if (deviceOwner != null && deviceOwner.getUserId() != null) {
            audit += ", deviceOwner=" + deviceOwner.getUserId();
        }
        String current = StringUtils.trimToEmpty(attendanceRecord.getRemark());
        String merged = StringUtils.isBlank(current) ? audit : current + " | " + audit;
        attendanceRecord.setRemark(StringUtils.left(merged, 500));
    }

    private String maskDeviceToken(String token)
    {
        String value = StringUtils.trimToEmpty(token);
        if (value.length() <= 10) {
            return value;
        }
        return value.substring(0, 6) + "..." + value.substring(value.length() - 4);
    }

    private String safeAuditValue(String value, int maxLength)
    {
        String text = StringUtils.trimToEmpty(value).replace('\r', ' ').replace('\n', ' ');
        return StringUtils.left(text, maxLength);
    }

    private void registerClockDevice(AttendanceRecord attendanceRecord, UserDevice deviceOwner)
    {
        if (StringUtils.isBlank(attendanceRecord.getDeviceToken()) || attendanceRecord.getEmployeeId() == null) {
            return;
        }
        if (deviceOwner != null && deviceOwner.getUserId() != null
            && !deviceOwner.getUserId().equals(attendanceRecord.getEmployeeId())) {
            return;
        }
        UserDevice userDevice = new UserDevice();
        userDevice.setUserId(attendanceRecord.getEmployeeId());
        userDevice.setDeviceToken(attendanceRecord.getDeviceToken().trim());
        userDevice.setDeviceType(StringUtils.left(StringUtils.trimToNull(attendanceRecord.getDeviceType()), 50));
        userDevice.setDeviceModel(StringUtils.left(StringUtils.trimToNull(attendanceRecord.getDeviceModel()), 100));
        userDevice.setIsActive(1L);
        userDevice.setLastLoginTime(DateUtils.getNowDate());
        userDeviceMapper.insertOrUpdateUserDevice(userDevice);
    }

    private void validateLateProofIfRequired(AttendanceRecord attendanceRecord)
    {
        if (!Long.valueOf(1L).equals(attendanceRecord.getClockType())
            || !Long.valueOf(1L).equals(attendanceRecord.getStatus())) {
            return;
        }
        if (StringUtils.isBlank(attendanceRecord.getLateReason())) {
            throw new ServiceException("迟到打卡需填写迟到原因");
        }
        attendanceRecord.setLateReason(StringUtils.left(attendanceRecord.getLateReason().trim(), 500));
        if (isLateProofRequired() && StringUtils.isBlank(attendanceRecord.getLateScenePhoto())) {
            throw new ServiceException("迟到打卡需上传现场照片");
        }
        if (StringUtils.isNotBlank(attendanceRecord.getLateScenePhoto())) {
            attendanceRecord.setLateScenePhoto(StringUtils.left(attendanceRecord.getLateScenePhoto().trim(), 500));
        }
    }

    private boolean isLateProofRequired()
    {
        String value = attendanceConfigMapper.selectConfigValueByKey("late_clock_proof_required");
        return "1".equals(value) || "true".equalsIgnoreCase(value) || "yes".equalsIgnoreCase(value);
    }

    /**
     * 璁＄畻涓や釜GPS鍧愭爣涔嬮棿鐨勮窛绂伙紙鍗曚綅锛氱背锛?
     */
    private double calculateDistance(double lat1, double lng1, double lat2, double lng2) {
        double earthRadius = 6371000; // 鍦扮悆鍗婂緞锛堢背锛?
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                        Math.sin(dLng / 2) * Math.sin(dLng / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return earthRadius * c;
    }
    private boolean isOffRecord(AttendanceRecord record)
    {
        if (record == null) {
            return false;
        }
        Long status = record.getStatus();
        Long type = record.getAttendanceType();
        return Long.valueOf(5L).equals(status)
            || Long.valueOf(6L).equals(status)
            || (Long.valueOf(0L).equals(status) && Long.valueOf(3L).equals(type));
    }

    private boolean isAbsenceRecord(AttendanceRecord record)
    {
        return record != null && Long.valueOf(4L).equals(record.getStatus());
    }

    private void insertDayOffAdjustment(Long employeeId, LocalDate clockDate, Date now)
    {
        DayOffAdjustment adjustment = new DayOffAdjustment();
        adjustment.setEmployeeId(employeeId);
        adjustment.setAdjustDate(Date.from(clockDate.atStartOfDay(ZoneId.systemDefault()).toInstant()));
        adjustment.setAdjustDays(new BigDecimal("0.5"));
        adjustment.setReason("Clock-in override day off");
        adjustment.setCreateTime(now);
        dayOffAdjustmentMapper.insertDayOffAdjustment(adjustment);
    }

    private void restoreAnnualLeaveIfNeeded(Long employeeId, String clockDateStr)
    {
        List<LeaveApplication> leaves = leaveApplicationMapper
            .selectApprovedLeaveByEmployeeAndDate(employeeId, clockDateStr);
        for (LeaveApplication leave : leaves) {
            if (leave.getLeaveType() != null && leave.getLeaveType() == 3L) {
                int year = leave.getStartTime().toInstant().atZone(ZoneId.systemDefault()).toLocalDate().getYear();
                annualLeaveQuotaService.restoreQuota(employeeId, year, new BigDecimal("0.5"));
                break;
            }
        }
    }

    private boolean isWithin(LocalTime time, LocalTime start, LocalTime end)
    {
        LocalTime minuteTime = AttendanceUtils.toMinute(time);
        return !minuteTime.isBefore(start) && !minuteTime.isAfter(end);
    }

    private String normalizeTime(String timeStr, String fallback)
    {
        if (timeStr == null || timeStr.trim().isEmpty()) {
            return fallback;
        }
        String normalized = timeStr.trim().replaceAll("^\"|\"$", "");
        if (normalized.length() == 5) {
            normalized = normalized + ":00";
        }
        return normalized;
    }

    private String normalizeOptionalTime(String timeStr)
    {
        if (timeStr == null || timeStr.trim().isEmpty()) {
            return null;
        }
        return normalizeTime(timeStr, null);
    }
}






