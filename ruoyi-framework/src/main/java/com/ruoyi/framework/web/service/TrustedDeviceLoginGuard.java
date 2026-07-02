package com.ruoyi.framework.web.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.constant.UserConstants;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.model.TrustedDeviceCandidateBody;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.ServletUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.common.utils.ip.IpUtils;
import com.ruoyi.system.domain.TrustedDevice;
import com.ruoyi.system.domain.dto.TrustedDeviceRegisterRequest;
import com.ruoyi.system.mapper.SysUserMapper;
import com.ruoyi.system.mapper.TrustedDeviceMapper;
import com.ruoyi.system.service.ITrustedDeviceService;

/**
 * App login guard based on the employee's primary trusted device.
 */
@Component
public class TrustedDeviceLoginGuard
{
    private static final Set<String> TRUSTED_DEVICE_EXEMPT_ROLE_KEYS = Set.of(Constants.SUPER_ADMIN, "general_manager");

    @Autowired
    private TrustedDeviceMapper trustedDeviceMapper;

    @Autowired
    private SysUserMapper userMapper;

    @Autowired
    private ITrustedDeviceService trustedDeviceService;

    public TrustedDevice checkAppLoginDevice(Long userId, Boolean appClient, String trustedDeviceId)
    {
        return checkAppRefreshDevice(userId, appClient, trustedDeviceId);
    }

    public TrustedDevice checkAppLoginDevice(Long userId, Boolean appClient, String trustedDeviceId,
                                             TrustedDeviceCandidateBody candidate)
    {
        return checkAppLoginDevice(userId, appClient, trustedDeviceId, candidate, true);
    }

    public TrustedDevice checkAppRefreshDevice(Long userId, Boolean appClient, String trustedDeviceId)
    {
        return checkAppLoginDevice(userId, appClient, trustedDeviceId, null, false);
    }

    public boolean requiresPrimaryBindAfterLogin(Long userId, Boolean appClient)
    {
        if (!Boolean.TRUE.equals(appClient) || userId == null)
        {
            return false;
        }
        if (isTrustedDeviceExemptUser(userId))
        {
            return false;
        }
        return trustedDeviceMapper.selectPrimaryActiveByUserId(userId) == null;
    }

    private TrustedDevice checkAppLoginDevice(Long userId, Boolean appClient, String trustedDeviceId,
                                             TrustedDeviceCandidateBody candidate, boolean requireCandidateProof)
    {
        if (!Boolean.TRUE.equals(appClient) || userId == null)
        {
            return null;
        }
        if (isTrustedDeviceExemptUser(userId))
        {
            return null;
        }
        TrustedDevice primary = trustedDeviceMapper.selectPrimaryActiveByUserId(userId);
        if (primary == null)
        {
            return null;
        }
        String currentDeviceId = StringUtils.trimToEmpty(trustedDeviceId);
        if (currentDeviceId.equals(primary.getDeviceId()))
        {
            if (candidateMatchesPrimary(primary, candidate, requireCandidateProof))
            {
                return primary;
            }
            TrustedDevice recovered = recoverActivePrimary(userId, candidate);
            if (recovered != null)
            {
                return recovered;
            }
            throw new ServiceException("当前手机与主考勤手机不一致，请使用已绑定主设备登录");
        }
        if (!requireCandidateProof)
        {
            throw new ServiceException("当前账号仅允许主设备登录，请使用已绑定主设备或联系管理员解绑主设备");
        }
        TrustedDevice recovered = recoverActivePrimary(userId, candidate);
        if (recovered != null)
        {
            return recovered;
        }
        throw new ServiceException("当前账号仅允许主设备登录，请使用已绑定主设备或联系管理员解绑主设备");
    }

    private boolean candidateMatchesPrimary(TrustedDevice primary, TrustedDeviceCandidateBody candidate,
                                            boolean requireCandidateProof)
    {
        if (candidate == null || StringUtils.isBlank(candidate.getPublicKey()))
        {
            if (requireCandidateProof)
            {
                throw new ServiceException("当前手机缺少主考勤设备校验信息，请重新打开APP后再试");
            }
            return true;
        }
        TrustedDevice sameKeyDevice = trustedDeviceMapper.selectByPublicKeyHash(sha256Hex(candidate.getPublicKey()));
        return sameKeyDevice != null && primary.getDeviceId().equals(sameKeyDevice.getDeviceId());
    }

    private boolean isTrustedDeviceExemptUser(Long userId)
    {
        if (SecurityUtils.isAdmin(userId))
        {
            return true;
        }
        SysUser user = userMapper.selectUserById(userId);
        if (user == null || user.getRoles() == null)
        {
            return false;
        }
        return user.getRoles().stream()
                .filter(role -> role != null && UserConstants.ROLE_NORMAL.equals(role.getStatus()))
                .map(SysRole::getRoleKey)
                .map(StringUtils::trimToEmpty)
                .anyMatch(TRUSTED_DEVICE_EXEMPT_ROLE_KEYS::contains);
    }

    private TrustedDevice recoverSameDevice(Long userId, TrustedDeviceCandidateBody candidate)
    {
        if (candidate == null)
        {
            return null;
        }
        TrustedDeviceRegisterRequest request = buildRegisterRequest(candidate);
        return trustedDeviceService.recoverDeviceForLogin(userId, request, IpUtils.getIpAddr(), getUserAgent());
    }

    private TrustedDevice recoverActivePrimary(Long userId, TrustedDeviceCandidateBody candidate)
    {
        TrustedDevice recovered = recoverSameDevice(userId, candidate);
        if (recovered != null && userId.equals(recovered.getUserId())
            && TrustedDevice.STATUS_ACTIVE.equals(recovered.getStatus())
            && Integer.valueOf(1).equals(recovered.getIsPrimary()))
        {
            return recovered;
        }
        return null;
    }

    private TrustedDeviceRegisterRequest buildRegisterRequest(TrustedDeviceCandidateBody candidate)
    {
        TrustedDeviceRegisterRequest request = new TrustedDeviceRegisterRequest();
        request.setPublicKey(candidate.getPublicKey());
        request.setKeyAlgorithm(candidate.getKeyAlgorithm());
        request.setPlatform(candidate.getPlatform());
        request.setDeviceModel(candidate.getDeviceModel());
        request.setAppVersion(candidate.getAppVersion());
        request.setInstallId(candidate.getInstallId());
        request.setRecoveryFingerprint(candidate.getRecoveryFingerprint());
        request.setDeviceFingerprint(candidate.getDeviceFingerprint());
        request.setLegacyDeviceFingerprint(candidate.getLegacyDeviceFingerprint());
        return request;
    }

    private String sha256Hex(String value)
    {
        try
        {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(StringUtils.trimToEmpty(value).getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(bytes.length * 2);
            for (byte b : bytes)
            {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        }
        catch (Exception e)
        {
            throw new ServiceException("手机校验失败，请重新打开APP后再试");
        }
    }

    private String getUserAgent()
    {
        try
        {
            return ServletUtils.getRequest().getHeader("User-Agent");
        }
        catch (Exception e)
        {
            return null;
        }
    }
}
