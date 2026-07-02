package com.ruoyi.system.service.impl;

import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.MessageDigest;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.system.domain.TrustedDevice;
import com.ruoyi.system.domain.TrustedDeviceChallenge;
import com.ruoyi.system.domain.TrustedDeviceEventLog;
import com.ruoyi.system.domain.dto.TrustedDeviceDiagnosticRequest;
import com.ruoyi.system.domain.dto.TrustedDeviceRegisterRequest;
import com.ruoyi.system.domain.dto.TrustedDeviceVerifyRequest;
import com.ruoyi.system.mapper.TrustedDeviceChallengeMapper;
import com.ruoyi.system.mapper.TrustedDeviceEventLogMapper;
import com.ruoyi.system.mapper.TrustedDeviceMapper;
import com.ruoyi.system.service.ITrustedDeviceService;

@Service
public class TrustedDeviceServiceImpl implements ITrustedDeviceService
{
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int CHALLENGE_TTL_SECONDS = 120;
    private static final String PURPOSE_CLOCK = "clock";
    private static final String RECOVERY_TYPE_FINGERPRINT_REINSTALL = "fingerprint_reinstall";
    private static final String RECOVERY_TYPE_IOS_PROFILE_REINSTALL = "ios_profile_reinstall";
    private static final String RECOVERY_TYPE_HARMONY_PROFILE_REINSTALL = "harmony_profile_reinstall";

    @Autowired
    private TrustedDeviceMapper trustedDeviceMapper;

    @Autowired
    private TrustedDeviceChallengeMapper challengeMapper;

    @Autowired
    private TrustedDeviceEventLogMapper eventLogMapper;

    @Override
    @Transactional
    public TrustedDevice recoverDeviceForLogin(Long userId, TrustedDeviceRegisterRequest request, String ip, String userAgent)
    {
        if (userId == null || request == null) {
            return null;
        }
        String publicKey = StringUtils.trimToEmpty(request.getPublicKey());
        if (StringUtils.isBlank(publicKey)) {
            return null;
        }
        String publicKeyHash = sha256Hex(publicKey);
        TrustedDevice existingByKey = trustedDeviceMapper.selectByPublicKeyHash(publicKeyHash);
        if (existingByKey != null && userId.equals(existingByKey.getUserId())) {
            return registerDevice(userId, request, ip, userAgent);
        }
        String platform = left(request.getPlatform(), 32);
        String deviceModel = left(request.getDeviceModel(), 120);
        String recoveryFingerprint = left(request.getRecoveryFingerprint(), 160);
        String deviceFingerprintHash = hashDeviceFingerprint(request.getDeviceFingerprint());
        String legacyDeviceFingerprintHash = hashDeviceFingerprint(request.getLegacyDeviceFingerprint());
        if (StringUtils.isBlank(platform)
            || (StringUtils.isBlank(deviceFingerprintHash)
                && StringUtils.isBlank(legacyDeviceFingerprintHash)
                && !hasIosRecoveryProfile(platform, recoveryFingerprint)
                && !hasHarmonyRecoveryProfile(platform, deviceModel, recoveryFingerprint))) {
            return null;
        }
        TrustedDevice candidate = findAutoRecoverCandidate(userId, platform, deviceModel, recoveryFingerprint,
            deviceFingerprintHash, legacyDeviceFingerprintHash);
        if (candidate == null) {
            return null;
        }
        return registerDevice(userId, request, ip, userAgent);
    }

    @Override
    @Transactional
    public TrustedDevice bindFirstPrimaryDevice(Long userId, TrustedDeviceRegisterRequest request, String ip, String userAgent)
    {
        if (trustedDeviceMapper.selectPrimaryActiveByUserId(userId) != null) {
            throw new ServiceException("当前账号已绑定主考勤手机，请使用主设备登录或联系管理员重置");
        }
        TrustedDevice device = registerOrUpdateFirstPrimaryCandidate(userId, request, ip, userAgent);
        trustedDeviceMapper.clearPrimaryByUserId(userId);
        trustedDeviceMapper.updateStatus(device.getDeviceId(), TrustedDevice.STATUS_ACTIVE, 0, null, true);
        trustedDeviceMapper.setPrimary(device.getDeviceId());
        trustedDeviceMapper.updateLastSeen(device.getDeviceId(), ip);
        logEvent(userId, device.getDeviceId(), "first_primary_bind", "confirmed", ip, userAgent, 0,
            "员工首次确认绑定当前手机为主考勤设备");
        return trustedDeviceMapper.selectByDeviceId(device.getDeviceId());
    }

    @Override
    @Transactional
    public TrustedDevice registerDevice(Long userId, TrustedDeviceRegisterRequest request, String ip, String userAgent)
    {
        if (userId == null) {
            throw new ServiceException("登录状态已过期，请重新登录");
        }
        if (request == null) {
            throw new ServiceException("手机校验信息不完整，请重新打开APP后再试");
        }
        String publicKey = StringUtils.trimToEmpty(request.getPublicKey());
        if (StringUtils.isBlank(publicKey)) {
            throw new ServiceException("手机校验信息不完整，请重新打开APP后再试");
        }
        String keyAlgorithm = normalizeAlgorithm(request.getKeyAlgorithm());
        validatePublicKey(publicKey, keyAlgorithm);

        String publicKeyHash = sha256Hex(publicKey);
        Date now = DateUtils.getNowDate();
        String platform = left(request.getPlatform(), 32);
        String deviceModel = left(request.getDeviceModel(), 120);
        String appVersion = left(request.getAppVersion(), 50);
        String installId = left(request.getInstallId(), 64);
        String recoveryFingerprint = left(request.getRecoveryFingerprint(), 160);
        String deviceFingerprintHash = hashDeviceFingerprint(request.getDeviceFingerprint());
        String legacyDeviceFingerprintHash = hashDeviceFingerprint(request.getLegacyDeviceFingerprint());
        TrustedDevice primary = trustedDeviceMapper.selectPrimaryActiveByUserId(userId);
        boolean noPrimary = primary == null;
        TrustedDevice existingByKey = trustedDeviceMapper.selectByPublicKeyHash(publicKeyHash);
        if (existingByKey != null) {
            if (!userId.equals(existingByKey.getUserId())) {
                trustedDeviceMapper.updateLastSeen(existingByKey.getDeviceId(), ip);
                logEvent(userId, existingByKey.getDeviceId(), "register", "foreign_bound", ip, userAgent, 90,
                    "当前手机已登记在其他账号下，本次按异常设备打卡处理");
                throw new ServiceException("当前手机已登记在其他员工账号下，请联系管理员处理");
            }
            TrustedDevice update = new TrustedDevice();
            update.setDeviceId(existingByKey.getDeviceId());
            update.setPlatform(platform);
            update.setDeviceModel(deviceModel);
            update.setAppVersion(appVersion);
            update.setInstallId(installId);
            update.setDeviceFingerprintHash(deviceFingerprintHash);
            update.setLastSeenTime(now);
            update.setLastIp(ip);
            boolean canPromoteExisting = false;
            boolean existingIsPrimary = primary != null
                && primary.getDeviceId() != null
                && primary.getDeviceId().equals(existingByKey.getDeviceId())
                && TrustedDevice.STATUS_ACTIVE.equals(existingByKey.getStatus())
                && Integer.valueOf(1).equals(existingByKey.getIsPrimary());
            boolean prepareFirstClockBinding = noPrimary
                && !TrustedDevice.STATUS_BLOCKED.equals(existingByKey.getStatus());
            if (canPromoteExisting) {
                update.setStatus(TrustedDevice.STATUS_ACTIVE);
                update.setIsPrimary(1);
                update.setActivatedTime(now);
                update.setRiskScore(0);
                update.setRiskReason(null);
            }
            if (existingIsPrimary) {
                update.setStatus(TrustedDevice.STATUS_ACTIVE);
                update.setIsPrimary(1);
                update.setRiskScore(0);
                update.setRiskReason(null);
            } else if (prepareFirstClockBinding) {
                update.setStatus(TrustedDevice.STATUS_PENDING);
                update.setIsPrimary(0);
                update.setRiskScore(0);
                update.setRiskReason("Waiting for first successful clock to bind as primary attendance device");
            }
            trustedDeviceMapper.updateTrustedDevice(update);
            if (canPromoteExisting) {
                trustedDeviceMapper.clearPrimaryByUserId(userId);
                trustedDeviceMapper.updateStatus(existingByKey.getDeviceId(), TrustedDevice.STATUS_ACTIVE, 0, null, true);
                trustedDeviceMapper.setPrimary(existingByKey.getDeviceId());
            }
            logEvent(userId, existingByKey.getDeviceId(), "register", "existing", ip, userAgent, 0,
                canPromoteExisting
                    ? "员工暂无主考勤手机，已恢复为主考勤手机"
                    : "手机已完成考勤确认");
            existingByKey.setPlatform(update.getPlatform());
            existingByKey.setDeviceModel(update.getDeviceModel());
            existingByKey.setAppVersion(update.getAppVersion());
            existingByKey.setInstallId(update.getInstallId());
            existingByKey.setDeviceFingerprintHash(update.getDeviceFingerprintHash());
            existingByKey.setLastSeenTime(update.getLastSeenTime());
            existingByKey.setLastIp(ip);
            if (canPromoteExisting) {
                existingByKey.setStatus(TrustedDevice.STATUS_ACTIVE);
                existingByKey.setIsPrimary(1);
                existingByKey.setActivatedTime(update.getActivatedTime());
                existingByKey.setRiskScore(0);
                existingByKey.setRiskReason(null);
            }
            if (existingIsPrimary) {
                existingByKey.setStatus(TrustedDevice.STATUS_ACTIVE);
                existingByKey.setIsPrimary(1);
                existingByKey.setRiskScore(0);
                existingByKey.setRiskReason(null);
            } else if (prepareFirstClockBinding) {
                existingByKey.setStatus(TrustedDevice.STATUS_PENDING);
                existingByKey.setIsPrimary(0);
                existingByKey.setRiskScore(0);
                existingByKey.setRiskReason("Waiting for first successful clock to bind as primary attendance device");
            }
            return existingByKey;
        }

        TrustedDevice recoveryCandidate = noPrimary ? null : findAutoRecoverCandidate(userId, platform, deviceModel,
            recoveryFingerprint, deviceFingerprintHash, legacyDeviceFingerprintHash);
        boolean autoRecovered = recoveryCandidate != null;
        String recoveryType = autoRecovered
            ? resolveRecoveryType(recoveryCandidate, platform, deviceModel, recoveryFingerprint,
                deviceFingerprintHash, legacyDeviceFingerprintHash)
            : null;
        if (autoRecovered) {
            return restoreRecoveredDevice(userId, recoveryCandidate, publicKey, publicKeyHash, keyAlgorithm,
                platform, deviceModel, appVersion, installId, deviceFingerprintHash, recoveryType, ip, userAgent, now);
        }
        TrustedDevice otherUserDevice = autoRecovered || noPrimary
            ? null : findOtherUserPrimaryDevice(userId, deviceFingerprintHash, legacyDeviceFingerprintHash);
        if (otherUserDevice != null) {
            TrustedDevice device = new TrustedDevice();
            device.setUserId(userId);
            device.setDeviceId("td_" + UUID.randomUUID().toString().replace("-", ""));
            device.setPublicKey(publicKey);
            device.setPublicKeyHash(publicKeyHash);
            device.setKeyAlgorithm(keyAlgorithm);
            device.setPlatform(platform);
            device.setDeviceModel(deviceModel);
            device.setAppVersion(appVersion);
            device.setInstallId(installId);
            device.setDeviceFingerprintHash(deviceFingerprintHash);
            device.setStatus(TrustedDevice.STATUS_REVIEW);
            device.setIsPrimary(0);
            device.setBindTime(now);
            device.setLastSeenTime(now);
            device.setBindIp(ip);
            device.setLastIp(ip);
            device.setRiskScore(90);
            device.setRiskReason("当前手机已登记在其他账号下，继续打卡需留下异常记录");
            trustedDeviceMapper.insertTrustedDevice(device);
            trustedDeviceMapper.updateLastSeen(otherUserDevice.getDeviceId(), ip);
            logEvent(userId, otherUserDevice.getDeviceId(), "register", "foreign_bound", ip, userAgent, 90,
                "当前手机已登记在其他账号下，本次按异常设备打卡处理");
            logEvent(userId, device.getDeviceId(), "register", "review", ip, userAgent, 90,
                "当前手机已登记在其他账号下，本次按异常设备打卡处理");
            return device;
        }
        int recentDeviceCount = trustedDeviceMapper.countRecentByUserId(userId, 30);
        int fingerprintUserCount = noPrimary || StringUtils.isBlank(deviceFingerprintHash)
            ? 0 : trustedDeviceMapper.countDistinctOtherPrimaryUsersByFingerprintHash(deviceFingerprintHash, userId);
        DeviceRiskDecision riskDecision = resolveDeviceRiskDecision(
            noPrimary, false, otherUserDevice != null, recentDeviceCount, fingerprintUserCount, deviceFingerprintHash);
        TrustedDevice device = new TrustedDevice();
        device.setUserId(userId);
        device.setDeviceId("td_" + UUID.randomUUID().toString().replace("-", ""));
        device.setPublicKey(publicKey);
        device.setPublicKeyHash(publicKeyHash);
        device.setKeyAlgorithm(keyAlgorithm);
        device.setPlatform(platform);
        device.setDeviceModel(deviceModel);
        device.setAppVersion(appVersion);
        device.setInstallId(installId);
        device.setDeviceFingerprintHash(deviceFingerprintHash);
        device.setRecoverFromDeviceId(null);
        device.setRecoveryType(null);
        device.setStatus(riskDecision.status);
        device.setIsPrimary(0);
        device.setBindTime(now);
        device.setActivatedTime(null);
        device.setLastSeenTime(now);
        device.setBindIp(ip);
        device.setLastIp(ip);
        device.setRiskScore(riskDecision.riskScore);
        device.setRiskReason(riskDecision.reason);
        trustedDeviceMapper.insertTrustedDevice(device);
        logEvent(userId, device.getDeviceId(), "register", resolveRegisterResult(riskDecision.status, false), ip, userAgent,
            device.getRiskScore(), device.getRiskReason());
        return device;
    }

    private TrustedDevice registerOrUpdateFirstPrimaryCandidate(Long userId, TrustedDeviceRegisterRequest request,
                                                                String ip, String userAgent)
    {
        if (userId == null) {
            throw new ServiceException("登录状态已过期，请重新登录");
        }
        if (request == null) {
            throw new ServiceException("手机校验信息不完整，请重新打开APP后再试");
        }
        String publicKey = StringUtils.trimToEmpty(request.getPublicKey());
        if (StringUtils.isBlank(publicKey)) {
            throw new ServiceException("手机校验信息不完整，请重新打开APP后再试");
        }
        String keyAlgorithm = normalizeAlgorithm(request.getKeyAlgorithm());
        validatePublicKey(publicKey, keyAlgorithm);

        String publicKeyHash = sha256Hex(publicKey);
        String platform = left(request.getPlatform(), 32);
        String deviceModel = left(request.getDeviceModel(), 120);
        String appVersion = left(request.getAppVersion(), 50);
        String installId = left(request.getInstallId(), 64);
        String deviceFingerprintHash = hashDeviceFingerprint(request.getDeviceFingerprint());
        String legacyDeviceFingerprintHash = hashDeviceFingerprint(request.getLegacyDeviceFingerprint());
        String primaryFingerprintHash = StringUtils.defaultIfBlank(deviceFingerprintHash, legacyDeviceFingerprintHash);
        if (StringUtils.isBlank(primaryFingerprintHash)) {
            throw new ServiceException("当前手机身份信息不完整，无法绑定为主考勤设备");
        }

        Date now = DateUtils.getNowDate();
        TrustedDevice existingByKey = trustedDeviceMapper.selectByPublicKeyHash(publicKeyHash);
        if (existingByKey != null && !userId.equals(existingByKey.getUserId())) {
            trustedDeviceMapper.updateLastSeen(existingByKey.getDeviceId(), ip);
            logEvent(userId, existingByKey.getDeviceId(), "first_primary_bind", "foreign_blocked", ip, userAgent, 90,
                "当前手机已登记在其他员工账号下，首次绑定已拒绝");
            throw new ServiceException("当前手机已登记在其他员工账号下，请联系管理员处理");
        }
        TrustedDevice otherUserDevice = trustedDeviceMapper.selectOtherUserByFingerprintHash(primaryFingerprintHash, userId);
        if (otherUserDevice != null) {
            trustedDeviceMapper.updateLastSeen(otherUserDevice.getDeviceId(), ip);
            logEvent(userId, otherUserDevice.getDeviceId(), "first_primary_bind", "foreign_fingerprint_blocked",
                ip, userAgent, 90, "当前手机指纹已登记在其他员工账号下，首次绑定已拒绝");
            throw new ServiceException("当前手机已登记在其他员工账号下，请联系管理员处理");
        }

        TrustedDevice device;
        if (existingByKey != null) {
            if (TrustedDevice.STATUS_BLOCKED.equals(existingByKey.getStatus())) {
                throw new ServiceException("当前手机已停用，请联系管理员处理");
            }
            TrustedDevice update = new TrustedDevice();
            update.setDeviceId(existingByKey.getDeviceId());
            update.setPlatform(platform);
            update.setDeviceModel(deviceModel);
            update.setAppVersion(appVersion);
            update.setInstallId(installId);
            update.setDeviceFingerprintHash(primaryFingerprintHash);
            update.setStatus(TrustedDevice.STATUS_ACTIVE);
            update.setIsPrimary(1);
            update.setActivatedTime(now);
            update.setLastSeenTime(now);
            update.setLastIp(ip);
            update.setRiskScore(0);
            update.setRiskReason(null);
            trustedDeviceMapper.updateTrustedDevice(update);
            device = trustedDeviceMapper.selectByDeviceId(existingByKey.getDeviceId());
        } else {
            device = new TrustedDevice();
            device.setUserId(userId);
            device.setDeviceId("td_" + UUID.randomUUID().toString().replace("-", ""));
            device.setPublicKey(publicKey);
            device.setPublicKeyHash(publicKeyHash);
            device.setKeyAlgorithm(keyAlgorithm);
            device.setPlatform(platform);
            device.setDeviceModel(deviceModel);
            device.setAppVersion(appVersion);
            device.setInstallId(installId);
            device.setDeviceFingerprintHash(primaryFingerprintHash);
            device.setRecoverFromDeviceId(null);
            device.setRecoveryType(null);
            device.setStatus(TrustedDevice.STATUS_ACTIVE);
            device.setIsPrimary(1);
            device.setBindTime(now);
            device.setActivatedTime(now);
            device.setLastSeenTime(now);
            device.setBindIp(ip);
            device.setLastIp(ip);
            device.setRiskScore(0);
            device.setRiskReason(null);
            trustedDeviceMapper.insertTrustedDevice(device);
        }
        return device;
    }

    private TrustedDevice restoreRecoveredDevice(Long userId, TrustedDevice recoveryCandidate,
                                                 String publicKey, String publicKeyHash, String keyAlgorithm,
                                                 String platform, String deviceModel, String appVersion,
                                                 String installId, String deviceFingerprintHash,
                                                 String recoveryType, String ip, String userAgent, Date now)
    {
        TrustedDevice update = new TrustedDevice();
        update.setDeviceId(recoveryCandidate.getDeviceId());
        update.setPublicKey(publicKey);
        update.setPublicKeyHash(publicKeyHash);
        update.setKeyAlgorithm(keyAlgorithm);
        update.setPlatform(platform);
        update.setDeviceModel(deviceModel);
        update.setAppVersion(appVersion);
        update.setInstallId(installId);
        update.setDeviceFingerprintHash(deviceFingerprintHash);
        update.setRecoveryType(recoveryType);
        update.setStatus(TrustedDevice.STATUS_ACTIVE);
        update.setIsPrimary(1);
        update.setActivatedTime(now);
        update.setLastSeenTime(now);
        update.setLastIp(ip);
        update.setRiskScore(0);
        update.setRiskReason("同一台手机重新安装后已自动恢复");
        trustedDeviceMapper.clearPrimaryByUserId(userId);
        trustedDeviceMapper.updateTrustedDevice(update);
        trustedDeviceMapper.setPrimary(recoveryCandidate.getDeviceId());
        logEvent(userId, recoveryCandidate.getDeviceId(), "auto_recover", "restored", ip, userAgent, 0,
            "同一台主考勤手机重新安装后，已更新原主设备密钥并保持主设备绑定");
        return trustedDeviceMapper.selectByDeviceId(recoveryCandidate.getDeviceId());
    }

    private TrustedDevice claimForeignNonPrimaryDeviceAsFirstPrimary(Long userId, TrustedDevice existingDevice,
                                                                     String platform, String deviceModel,
                                                                     String appVersion, String installId,
                                                                     String deviceFingerprintHash,
                                                                     String legacyDeviceFingerprintHash,
                                                                     String ip, String userAgent, Date now)
    {
        if (!canClaimForeignNonPrimaryDevice(userId, existingDevice, deviceFingerprintHash, legacyDeviceFingerprintHash)) {
            return null;
        }
        Long previousUserId = existingDevice.getUserId();
        TrustedDevice update = new TrustedDevice();
        update.setDeviceId(existingDevice.getDeviceId());
        update.setUserId(userId);
        update.setPlatform(platform);
        update.setDeviceModel(deviceModel);
        update.setAppVersion(appVersion);
        update.setInstallId(installId);
        update.setDeviceFingerprintHash(deviceFingerprintHash);
        update.setStatus(TrustedDevice.STATUS_ACTIVE);
        update.setIsPrimary(1);
        update.setBindTime(now);
        update.setActivatedTime(now);
        update.setLastSeenTime(now);
        update.setBindIp(ip);
        update.setLastIp(ip);
        update.setRiskScore(0);
        trustedDeviceMapper.updateTrustedDevice(update);
        trustedDeviceMapper.clearPrimaryByUserId(userId);
        trustedDeviceMapper.updateStatus(existingDevice.getDeviceId(), TrustedDevice.STATUS_ACTIVE, 0, null, true);
        trustedDeviceMapper.setPrimary(existingDevice.getDeviceId());
        logEvent(userId, existingDevice.getDeviceId(), "register", "claimed_primary", ip, userAgent, 0,
            "员工暂无主考勤手机，已作为首台主考勤手机");
        logEvent(previousUserId, existingDevice.getDeviceId(), "reassign", "non_primary_released", ip, userAgent, 20,
            "非主考勤手机记录已转为其他员工的主考勤手机");
        return trustedDeviceMapper.selectByDeviceId(existingDevice.getDeviceId());
    }

    private boolean canClaimForeignNonPrimaryDevice(Long userId, TrustedDevice existingDevice,
                                                   String deviceFingerprintHash, String legacyDeviceFingerprintHash)
    {
        if (userId == null || existingDevice == null || existingDevice.getUserId() == null) {
            return false;
        }
        if (trustedDeviceMapper.selectPrimaryActiveByUserId(userId) != null) {
            return false;
        }
        if (TrustedDevice.STATUS_BLOCKED.equals(existingDevice.getStatus())) {
            return false;
        }
        if (TrustedDevice.STATUS_ACTIVE.equals(existingDevice.getStatus())
            && Integer.valueOf(1).equals(existingDevice.getIsPrimary())) {
            return false;
        }
        String fingerprintHash = StringUtils.defaultIfBlank(deviceFingerprintHash, existingDevice.getDeviceFingerprintHash());
        return findOtherUserPrimaryDevice(userId, fingerprintHash, legacyDeviceFingerprintHash) == null;
    }

    @Override
    @Transactional
    public Map<String, Object> createChallenge(Long userId, String deviceId, String purpose, String ip, String userAgent)
    {
        if (userId == null) {
            throw new ServiceException("登录状态已过期，请重新登录");
        }
        String normalizedPurpose = StringUtils.defaultIfBlank(StringUtils.trimToNull(purpose), PURPOSE_CLOCK);
        TrustedDevice device = requireChallengeDevice(userId, deviceId);
        if (TrustedDevice.STATUS_BLOCKED.equals(device.getStatus())
            || TrustedDevice.STATUS_REPLACED.equals(device.getStatus())) {
            logEvent(userId, device.getDeviceId(), "challenge", "rejected", ip, userAgent, 80,
                "当前手机已停用");
            throw new ServiceException("当前手机已停用，请联系管理员");
        }

        byte[] randomBytes = new byte[32];
        RANDOM.nextBytes(randomBytes);
        TrustedDeviceChallenge challenge = new TrustedDeviceChallenge();
        challenge.setChallengeId("tc_" + UUID.randomUUID().toString().replace("-", ""));
        challenge.setUserId(userId);
        challenge.setDeviceId(device.getDeviceId());
        challenge.setChallenge(Base64.getEncoder().encodeToString(randomBytes));
        challenge.setPurpose(normalizedPurpose);
        challenge.setExpiresAt(new Date(System.currentTimeMillis() + CHALLENGE_TTL_SECONDS * 1000L));
        challenge.setUsed(0);
        challengeMapper.insertTrustedDeviceChallenge(challenge);
        trustedDeviceMapper.updateLastSeen(device.getDeviceId(), ip);
        logEvent(userId, device.getDeviceId(), "challenge", "created", ip, userAgent, 0, normalizedPurpose);

        Map<String, Object> data = new HashMap<>();
        data.put("challengeId", challenge.getChallengeId());
        data.put("challenge", challenge.getChallenge());
        data.put("purpose", challenge.getPurpose());
        data.put("expiresAt", challenge.getExpiresAt());
        return data;
    }

    @Override
    @Transactional
    public void verifyForClock(Long userId, TrustedDeviceVerifyRequest request, String ip, String userAgent)
    {
        if (request == null) {
            throw new ServiceException("手机校验未完成，请重新打开APP后再打卡");
        }
        TrustedDevice device = requireChallengeDevice(userId, request.getDeviceId());
        if (TrustedDevice.STATUS_BLOCKED.equals(device.getStatus())
            || TrustedDevice.STATUS_REPLACED.equals(device.getStatus())) {
            logEvent(userId, device.getDeviceId(), "clock_verify", "rejected", ip, userAgent, 80,
                "当前手机已停用");
            throw new ServiceException("当前手机已停用，请联系管理员");
        }
        String challengeId = StringUtils.trimToEmpty(request.getChallengeId());
        String signature = StringUtils.trimToEmpty(request.getSignature());
        if (StringUtils.isBlank(challengeId) || StringUtils.isBlank(signature)) {
            throw new ServiceException("手机校验信息不完整，请重新打开APP后再试");
        }
        TrustedDeviceChallenge challenge = challengeMapper.selectByChallengeId(challengeId);
        if (challenge == null || !device.getDeviceId().equals(challenge.getDeviceId()) || !userId.equals(challenge.getUserId())) {
            logEvent(userId, device.getDeviceId(), "clock_verify", "rejected", ip, userAgent, 90,
                "Challenge mismatch");
            throw new ServiceException("手机校验失败，请重新打开APP后再试");
        }
        if (challenge.getUsed() != null && challenge.getUsed() == 1) {
            logEvent(userId, device.getDeviceId(), "clock_verify", "rejected", ip, userAgent, 90,
                "Challenge reused");
            throw new ServiceException("本次手机校验已失效，请重新打卡");
        }
        if (challenge.getExpiresAt() == null || challenge.getExpiresAt().before(DateUtils.getNowDate())) {
            logEvent(userId, device.getDeviceId(), "clock_verify", "rejected", ip, userAgent, 70,
                "Challenge expired");
            throw new ServiceException("手机校验已过期，请重新打卡");
        }
        String purpose = StringUtils.defaultIfBlank(request.getPurpose(), PURPOSE_CLOCK);
        if (!purpose.equals(challenge.getPurpose())) {
            throw new ServiceException("手机校验失败，请重新打开APP后再试");
        }
        if (!verifySignature(device.getPublicKey(), device.getKeyAlgorithm(), challenge.getChallenge(), signature)) {
            logEvent(userId, device.getDeviceId(), "clock_verify", "rejected", ip, userAgent, 95,
                "Signature verification failed");
            throw new ServiceException("手机校验失败，请重新打开APP后再试");
        }
        int marked = challengeMapper.markUsed(challenge.getChallengeId());
        if (marked == 0) {
            throw new ServiceException("本次手机校验已失效，请重新打卡");
        }
        trustedDeviceMapper.updateLastClock(device.getDeviceId(), ip);
        logEvent(userId, device.getDeviceId(), "clock_verify", "passed", ip, userAgent, 0, "clock");
    }

    @Override
    @Transactional
    public TrustedDevice activatePrimaryAfterSuccessfulClock(Long userId, String deviceId, String ip, String userAgent)
    {
        if (userId == null || StringUtils.isBlank(deviceId)) {
            return null;
        }
        TrustedDevice device = trustedDeviceMapper.selectByDeviceId(deviceId.trim());
        if (device == null || device.getUserId() == null || !userId.equals(device.getUserId())) {
            throw new ServiceException("当前手机未绑定当前账号，请重新打开APP后打卡");
        }
        TrustedDevice primary = trustedDeviceMapper.selectPrimaryActiveByUserId(userId);
        if (primary != null) {
            if (!primary.getDeviceId().equals(device.getDeviceId())) {
                throw new ServiceException("当前手机不是你的主考勤手机，请使用已绑定主设备或联系管理员解绑");
            }
            trustedDeviceMapper.updateLastClock(device.getDeviceId(), ip);
            return primary;
        }
        if (!TrustedDevice.STATUS_PENDING.equals(device.getStatus())) {
            throw new ServiceException("当前手机状态无法绑定为主考勤手机，请重新打开APP后打卡");
        }
        trustedDeviceMapper.clearPrimaryByUserId(userId);
        trustedDeviceMapper.updateStatus(device.getDeviceId(), TrustedDevice.STATUS_ACTIVE, 0, null, true);
        trustedDeviceMapper.setPrimary(device.getDeviceId());
        trustedDeviceMapper.updateLastClock(device.getDeviceId(), ip);
        logEvent(userId, device.getDeviceId(), "bind_primary_after_clock", "active", ip, userAgent, 0,
            "First successful clock bound this phone as the primary attendance device");
        return trustedDeviceMapper.selectByDeviceId(device.getDeviceId());
    }

    @Override
    public void logClientDiagnostic(Long userId, TrustedDeviceDiagnosticRequest request, String ip, String userAgent)
    {
        if (userId == null || request == null) {
            return;
        }
        String stage = StringUtils.defaultIfBlank(StringUtils.trimToNull(request.getStage()), "unknown");
        logEvent(userId, request.getDeviceId(), "client_diagnostic", stage, ip, userAgent, 40,
            buildClientDiagnosticRemark(request));
    }

    @Override
    public List<TrustedDevice> selectUserDevices(Long userId)
    {
        return trustedDeviceMapper.selectByUserId(userId);
    }

    @Override
    public List<TrustedDevice> selectDeviceList(TrustedDevice query)
    {
        return trustedDeviceMapper.selectTrustedDeviceList(query);
    }

    @Override
    @Transactional
    public TrustedDevice approveDevice(String deviceId, Long operatorId, String ip, String userAgent)
    {
        TrustedDevice device = requireDevice(deviceId);
        trustedDeviceMapper.updateStatus(device.getDeviceId(), TrustedDevice.STATUS_ACTIVE, 0, null, true);
        if (trustedDeviceMapper.countActiveByUserId(device.getUserId()) == 1) {
            trustedDeviceMapper.clearPrimaryByUserId(device.getUserId());
            trustedDeviceMapper.setPrimary(device.getDeviceId());
        }
        logEvent(operatorId, device.getDeviceId(), "approve", "active", ip, userAgent, 0,
            "管理员已确认该手机可用于考勤，员工ID：" + device.getUserId());
        return trustedDeviceMapper.selectByDeviceId(device.getDeviceId());
    }

    @Override
    @Transactional
    public TrustedDevice blockDevice(String deviceId, Long operatorId, String ip, String userAgent)
    {
        TrustedDevice device = requireDevice(deviceId);
        trustedDeviceMapper.updateStatus(device.getDeviceId(), TrustedDevice.STATUS_BLOCKED, 100,
            "管理员已拉黑该手机，操作人ID：" + operatorId, false);
        logEvent(operatorId, device.getDeviceId(), "block", "blocked", ip, userAgent, 100,
            "管理员已拉黑该员工考勤手机，员工ID：" + device.getUserId());
        return trustedDeviceMapper.selectByDeviceId(device.getDeviceId());
    }

    @Override
    @Transactional
    public TrustedDevice markReview(String deviceId, Long operatorId, String ip, String userAgent)
    {
        TrustedDevice device = requireDevice(deviceId);
        trustedDeviceMapper.updateStatus(device.getDeviceId(), TrustedDevice.STATUS_REVIEW, 60,
            "管理员标记该手机需复核，操作人ID：" + operatorId, false);
        logEvent(operatorId, device.getDeviceId(), "review", "review", ip, userAgent, 60,
            "管理员标记该员工考勤手机需复核，员工ID：" + device.getUserId());
        return trustedDeviceMapper.selectByDeviceId(device.getDeviceId());
    }

    @Override
    @Transactional
    public TrustedDevice setPrimaryDevice(String deviceId, Long operatorId, String ip, String userAgent)
    {
        TrustedDevice device = requireDevice(deviceId);
        if (!TrustedDevice.STATUS_ACTIVE.equals(device.getStatus())) {
            throw new ServiceException("只有已确认的考勤手机才能设为主设备");
        }
        trustedDeviceMapper.clearPrimaryByUserId(device.getUserId());
        trustedDeviceMapper.setPrimary(device.getDeviceId());
        logEvent(operatorId, device.getDeviceId(), "set_primary", "primary", ip, userAgent, 0,
            "管理员已设为员工主考勤手机，员工ID：" + device.getUserId());
        return trustedDeviceMapper.selectByDeviceId(device.getDeviceId());
    }

    @Override
    @Transactional
    public TrustedDevice unbindPrimaryDevice(String deviceId, Long operatorId, String ip, String userAgent)
    {
        TrustedDevice device = requireDevice(deviceId);
        if (!Integer.valueOf(1).equals(device.getIsPrimary())) {
            throw new ServiceException("只能解绑员工当前主考勤手机");
        }
        String reason = "管理员已解绑员工主考勤手机，操作人ID：" + operatorId;
        int updated = trustedDeviceMapper.unbindPrimary(device.getDeviceId(), reason);
        if (updated == 0) {
            throw new ServiceException("主考勤手机状态已变化，请刷新后重试");
        }
        logEvent(operatorId, device.getDeviceId(), "unbind_primary", "replaced", ip, userAgent, 30,
            "管理员已解绑员工主考勤手机，员工ID：" + device.getUserId());
        device.setStatus(TrustedDevice.STATUS_UNBOUND);
        device.setIsPrimary(0);
        device.setRiskScore(30);
        device.setRiskReason(reason);
        return device;
    }

    @Override
    @Transactional
    public TrustedDevice deleteDevice(String deviceId, Long operatorId, String ip, String userAgent)
    {
        TrustedDevice device = requireDevice(deviceId);
        int deleted = trustedDeviceMapper.deleteByDeviceId(device.getDeviceId());
        if (deleted == 0) {
            throw new ServiceException("考勤手机记录状态已变化，请刷新后重试");
        }
        logEvent(operatorId, device.getDeviceId(), "delete", "released", ip, userAgent, 0,
            "管理员已删除并释放员工考勤手机，原员工ID：" + device.getUserId());
        return device;
    }

    @Override
    public void logEvent(Long userId, String deviceId, String eventType, String result, String ip, String userAgent,
                         Integer riskScore, String remark)
    {
        TrustedDeviceEventLog log = new TrustedDeviceEventLog();
        log.setUserId(userId);
        log.setDeviceId(left(deviceId, 64));
        log.setEventType(left(eventType, 40));
        log.setResult(left(result, 20));
        log.setIp(left(ip, 64));
        log.setUserAgent(left(userAgent, 255));
        log.setRiskScore(riskScore == null ? 0 : riskScore);
        log.setRemark(left(remark, 500));
        eventLogMapper.insertTrustedDeviceEventLog(log);
    }

    private TrustedDevice requireDeviceForUser(Long userId, String deviceId)
    {
        if (StringUtils.isBlank(deviceId)) {
            throw new ServiceException("请选择考勤手机");
        }
        TrustedDevice device = trustedDeviceMapper.selectByDeviceId(deviceId.trim());
        if (device == null || device.getUserId() == null || !device.getUserId().equals(userId)) {
            throw new ServiceException("当前手机未绑定当前账号，请联系管理员");
        }
        return device;
    }

    private TrustedDevice requireChallengeDevice(Long userId, String deviceId)
    {
        if (StringUtils.isBlank(deviceId)) {
            throw new ServiceException("请选择考勤手机");
        }
        TrustedDevice device = trustedDeviceMapper.selectByDeviceId(deviceId.trim());
        if (device == null || device.getUserId() == null) {
            throw new ServiceException("当前手机没有考勤记录，请联系管理员");
        }
        if (!device.getUserId().equals(userId)) {
            throw new ServiceException("当前手机不是你的主考勤手机，请使用已绑定主设备或联系管理员解绑");
        }
        TrustedDevice primary = trustedDeviceMapper.selectPrimaryActiveByUserId(userId);
        if (primary == null) {
            if (TrustedDevice.STATUS_PENDING.equals(device.getStatus())
                && !Integer.valueOf(1).equals(device.getIsPrimary())) {
                return device;
            }
            throw new ServiceException("当前账号尚未绑定主考勤手机，请重新打开APP后打卡");
        }
        if (!primary.getDeviceId().equals(device.getDeviceId())) {
            throw new ServiceException("当前手机不是你的主考勤手机，请使用已绑定主设备或联系管理员解绑");
        }
        if (!TrustedDevice.STATUS_ACTIVE.equals(device.getStatus())) {
            throw new ServiceException("当前手机已停用或待确认，请联系管理员");
        }
        if (!Integer.valueOf(1).equals(device.getIsPrimary())) {
            throw new ServiceException("当前手机不是你的主考勤手机，请使用已绑定主设备或联系管理员解绑");
        }
        return device;
    }

    private TrustedDevice requireDevice(String deviceId)
    {
        if (StringUtils.isBlank(deviceId)) {
            throw new ServiceException("请选择考勤手机");
        }
        TrustedDevice device = trustedDeviceMapper.selectByDeviceId(deviceId.trim());
        if (device == null) {
            throw new ServiceException("考勤手机记录不存在");
        }
        return device;
    }

    private TrustedDevice findAutoRecoverCandidate(Long userId, String platform, String deviceModel,
                                                   String recoveryFingerprint, String deviceFingerprintHash,
                                                   String legacyDeviceFingerprintHash)
    {
        if (userId == null || StringUtils.isBlank(platform)) {
            return null;
        }
        TrustedDevice candidate = null;
        if (StringUtils.isNotBlank(deviceFingerprintHash)) {
            candidate = trustedDeviceMapper.selectAutoRecoverCandidate(userId, platform, deviceFingerprintHash);
        }
        if (candidate == null
            && StringUtils.isNotBlank(legacyDeviceFingerprintHash)
            && !StringUtils.equals(deviceFingerprintHash, legacyDeviceFingerprintHash)) {
            candidate = trustedDeviceMapper.selectAutoRecoverCandidate(userId, platform, legacyDeviceFingerprintHash);
        }
        if (candidate == null && hasIosRecoveryProfile(platform, recoveryFingerprint)) {
            String profileFingerprintHash = iosProfileDeviceFingerprintHash(recoveryFingerprint);
            if (StringUtils.isNotBlank(profileFingerprintHash)) {
                candidate = trustedDeviceMapper.selectIosProfileRecoverCandidate(userId, profileFingerprintHash);
            }
        }
        if (candidate == null && hasHarmonyRecoveryProfile(platform, deviceModel, recoveryFingerprint)) {
            candidate = trustedDeviceMapper.selectHarmonyProfileRecoverCandidate(userId, deviceModel);
        }
        return candidate;
    }

    private boolean hasIosRecoveryProfile(String platform, String recoveryFingerprint)
    {
        return isIosPlatform(platform)
            && StringUtils.startsWith(StringUtils.trimToEmpty(recoveryFingerprint), "ios-profile-v1|");
    }

    private String iosProfileDeviceFingerprintHash(String recoveryFingerprint)
    {
        String value = StringUtils.trimToEmpty(recoveryFingerprint);
        String[] parts = value.split("\\|", -1);
        if (parts.length < 4 || !"ios-profile-v1".equals(parts[0])) {
            return null;
        }
        return hashDeviceFingerprint(StringUtils.join(new String[] { "ios", parts[1], parts[2], parts[3] }, "|"));
    }

    private boolean hasHarmonyRecoveryProfile(String platform, String deviceModel, String recoveryFingerprint)
    {
        return isHarmonyPlatform(platform)
            && StringUtils.isNotBlank(deviceModel)
            && StringUtils.startsWith(StringUtils.trimToEmpty(recoveryFingerprint), "harmony-profile-v1|");
    }

    private boolean isIosPlatform(String platform)
    {
        return "ios".equals(StringUtils.lowerCase(StringUtils.trimToEmpty(platform)));
    }

    private boolean isHarmonyPlatform(String platform)
    {
        String value = StringUtils.lowerCase(StringUtils.trimToEmpty(platform));
        return "harmony".equals(value) || "harmonyos".equals(value) || "ohos".equals(value);
    }

    private String resolveRecoveryType(TrustedDevice recoveryCandidate, String platform, String deviceModel,
                                       String recoveryFingerprint, String deviceFingerprintHash,
                                       String legacyDeviceFingerprintHash)
    {
        String candidateHash = recoveryCandidate == null ? null : recoveryCandidate.getDeviceFingerprintHash();
        if (StringUtils.isNotBlank(candidateHash)
            && (StringUtils.equals(candidateHash, deviceFingerprintHash)
                || StringUtils.equals(candidateHash, legacyDeviceFingerprintHash))) {
            return RECOVERY_TYPE_FINGERPRINT_REINSTALL;
        }
        if (hasHarmonyRecoveryProfile(platform, deviceModel, recoveryFingerprint)) {
            return RECOVERY_TYPE_HARMONY_PROFILE_REINSTALL;
        }
        if (hasIosRecoveryProfile(platform, recoveryFingerprint)) {
            return RECOVERY_TYPE_IOS_PROFILE_REINSTALL;
        }
        return RECOVERY_TYPE_FINGERPRINT_REINSTALL;
    }

    private TrustedDevice findOtherUserPrimaryDevice(Long userId, String deviceFingerprintHash, String legacyDeviceFingerprintHash)
    {
        if (userId == null) {
            return null;
        }
        TrustedDevice candidate = null;
        if (StringUtils.isNotBlank(deviceFingerprintHash)) {
            candidate = trustedDeviceMapper.selectOtherUserPrimaryByFingerprintHash(deviceFingerprintHash, userId);
        }
        if (candidate == null
            && StringUtils.isNotBlank(legacyDeviceFingerprintHash)
            && !StringUtils.equals(deviceFingerprintHash, legacyDeviceFingerprintHash)) {
            candidate = trustedDeviceMapper.selectOtherUserPrimaryByFingerprintHash(legacyDeviceFingerprintHash, userId);
        }
        return candidate;
    }

    private boolean shouldActivateExistingDevice(TrustedDevice existing)
    {
        if (existing == null || existing.getUserId() == null) {
            return false;
        }
        boolean canRestoreStatus = TrustedDevice.STATUS_PENDING.equals(existing.getStatus())
            || TrustedDevice.STATUS_REPLACED.equals(existing.getStatus());
        return canRestoreStatus
            && (existing.getRiskScore() == null || existing.getRiskScore() <= 40)
            && trustedDeviceMapper.selectPrimaryActiveByUserId(existing.getUserId()) == null;
    }

    private DeviceRiskDecision resolveDeviceRiskDecision(boolean firstActive, boolean autoRecovered,
                                                        boolean otherUserDevice, int recentDeviceCount, int fingerprintUserCount,
                                                        String deviceFingerprintHash)
    {
        DeviceRiskDecision decision = new DeviceRiskDecision();
        decision.status = TrustedDevice.STATUS_PENDING;
        decision.riskScore = 50;
        LinkedHashSet<String> reasons = new LinkedHashSet<>();
        if (firstActive) {
            if (otherUserDevice || fingerprintUserCount > 0) {
                decision.status = TrustedDevice.STATUS_REVIEW;
                decision.riskScore = 90;
                reasons.add("当前手机已登记在其他账号下，继续打卡需留下异常记录");
            } else {
                decision.status = TrustedDevice.STATUS_PENDING;
                decision.riskScore = 0;
                decision.reason = "Waiting for first successful clock to bind as primary attendance device";
                return decision;
            }
        } else if (autoRecovered) {
            decision.status = TrustedDevice.STATUS_ACTIVE;
            decision.riskScore = 20;
            reasons.add("已识别为同一台手机，可能是重新安装后自动恢复");
        } else {
            reasons.add("员工已有主考勤手机");
        }
        if (StringUtils.isBlank(deviceFingerprintHash)) {
            decision.riskScore = Math.max(decision.riskScore, 60);
            reasons.add("手机身份信息不完整，无法确认主考勤手机");
        }
        if (recentDeviceCount >= 3) {
            decision.status = autoRecovered ? TrustedDevice.STATUS_ACTIVE : TrustedDevice.STATUS_REVIEW;
            decision.riskScore = Math.max(decision.riskScore, 75);
            reasons.add("30天内多次更换考勤手机");
        }
        if ((otherUserDevice || fingerprintUserCount >= 1) && !autoRecovered) {
            decision.status = TrustedDevice.STATUS_REVIEW;
            decision.riskScore = Math.max(decision.riskScore, 85);
            reasons.add("当前手机已登记在其他账号下");
        }
        decision.reason = left(StringUtils.join(reasons, "; "), 500);
        return decision;
    }

    private String resolveRegisterResult(String status, boolean autoRecovered)
    {
        if (autoRecovered) {
            return "auto_recovered";
        }
        if (TrustedDevice.STATUS_ACTIVE.equals(status)) {
            return "active";
        }
        if (TrustedDevice.STATUS_REVIEW.equals(status)) {
            return "review";
        }
        return "pending";
    }

    private void validatePublicKey(String publicKey, String algorithm)
    {
        try {
            byte[] decoded = Base64.getDecoder().decode(publicKey);
            KeyFactory.getInstance(toKeyFactoryAlgorithm(algorithm)).generatePublic(new X509EncodedKeySpec(decoded));
        } catch (Exception e) {
            throw new ServiceException("手机校验失败，请重新打开APP后再试");
        }
    }

    private boolean verifySignature(String publicKey, String algorithm, String challenge, String signatureText)
    {
        try {
            byte[] keyBytes = Base64.getDecoder().decode(publicKey);
            PublicKey key = KeyFactory.getInstance(toKeyFactoryAlgorithm(algorithm))
                .generatePublic(new X509EncodedKeySpec(keyBytes));
            Signature signature = Signature.getInstance(toSignatureAlgorithm(algorithm));
            signature.initVerify(key);
            signature.update(challenge.getBytes(StandardCharsets.UTF_8));
            return signature.verify(Base64.getDecoder().decode(signatureText));
        } catch (Exception e) {
            return false;
        }
    }

    private String normalizeAlgorithm(String algorithm)
    {
        String value = StringUtils.defaultIfBlank(algorithm, "EC").trim().toUpperCase();
        if ("ECDSA".equals(value)) {
            return "EC";
        }
        if (!"EC".equals(value) && !"RSA".equals(value)) {
            throw new ServiceException("当前手机校验方式暂不支持");
        }
        return value;
    }

    private String toKeyFactoryAlgorithm(String algorithm)
    {
        return "RSA".equalsIgnoreCase(algorithm) ? "RSA" : "EC";
    }

    private String toSignatureAlgorithm(String algorithm)
    {
        return "RSA".equalsIgnoreCase(algorithm) ? "SHA256withRSA" : "SHA256withECDSA";
    }

    private String sha256Hex(String value)
    {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(hash.length * 2);
            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new ServiceException("手机校验失败，请重新打开APP后再试");
        }
    }

    private String hashDeviceFingerprint(String value)
    {
        String text = StringUtils.trimToNull(value);
        if (text == null) {
            return null;
        }
        return sha256Hex(text);
    }

    private String buildClientDiagnosticRemark(TrustedDeviceDiagnosticRequest request)
    {
        StringBuilder sb = new StringBuilder();
        appendDiagnostic(sb, "platform", request.getPlatform());
        appendDiagnostic(sb, "appPlus", request.getAppPlus());
        appendDiagnostic(sb, "supported", request.getSupported());
        appendDiagnostic(sb, "iosSupported", request.getIosSupported());
        appendDiagnostic(sb, "iosNative", request.getIosNativeSupported());
        appendDiagnostic(sb, "iosWebCrypto", request.getIosWebCryptoSupported());
        appendDiagnostic(sb, "iosMode", request.getIosCryptoMode());
        appendDiagnostic(sb, "iosDeviceId", request.getIosDeviceIdentifier());
        appendDiagnostic(sb, "iosFallbackId", request.getIosFallbackDeviceIdentifier());
        appendDiagnostic(sb, "harmony", request.getHarmony());
        appendDiagnostic(sb, "harmonySupported", request.getHarmonySupported());
        appendDiagnostic(sb, "harmonyNative", request.getHarmonyNativeSupported());
        appendDiagnostic(sb, "harmonyWebCrypto", request.getHarmonyWebCryptoSupported());
        appendDiagnostic(sb, "harmonyMode", request.getHarmonyCryptoMode());
        appendDiagnostic(sb, "harmonyDeviceId", request.getHarmonyDeviceIdentifier());
        appendDiagnostic(sb, "harmonyFallbackId", request.getHarmonyFallbackDeviceIdentifier());
        appendDiagnostic(sb, "status", request.getStatus());
        appendDiagnostic(sb, "error", request.getError());
        appendDiagnostic(sb, "nativeError", request.getNativeError());
        appendDiagnostic(sb, "iosLastError", request.getIosLastError());
        appendDiagnostic(sb, "harmonyLastError", request.getHarmonyLastError());
        return left(sb.toString(), 500);
    }

    private void appendDiagnostic(StringBuilder sb, String key, Object value)
    {
        String text = normalizeDiagnosticValue(value);
        if (StringUtils.isBlank(text)) {
            return;
        }
        if (sb.length() > 0) {
            sb.append("; ");
        }
        sb.append(key).append("=").append(text);
    }

    private String normalizeDiagnosticValue(Object value)
    {
        if (value == null) {
            return null;
        }
        String text = String.valueOf(value).replaceAll("[\\r\\n\\t]+", " ").trim();
        if (StringUtils.isBlank(text)) {
            return null;
        }
        return left(text, 160);
    }

    private static class DeviceRiskDecision
    {
        private String status;
        private int riskScore;
        private String reason;
    }

    private String left(String value, int maxLength)
    {
        String text = StringUtils.trimToNull(value);
        if (text == null) {
            return null;
        }
        return text.length() > maxLength ? text.substring(0, maxLength) : text;
    }
}
