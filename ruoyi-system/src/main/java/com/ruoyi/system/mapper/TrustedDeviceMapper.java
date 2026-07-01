package com.ruoyi.system.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.TrustedDevice;

public interface TrustedDeviceMapper
{
    TrustedDevice selectByDeviceId(@Param("deviceId") String deviceId);

    TrustedDevice selectByPublicKeyHash(@Param("publicKeyHash") String publicKeyHash);

    List<TrustedDevice> selectByUserId(@Param("userId") Long userId);

    TrustedDevice selectPrimaryActiveByUserId(@Param("userId") Long userId);

    TrustedDevice selectAutoRecoverCandidate(@Param("userId") Long userId,
                                             @Param("platform") String platform,
                                             @Param("deviceFingerprintHash") String deviceFingerprintHash);

    TrustedDevice selectHarmonyProfileRecoverCandidate(@Param("userId") Long userId,
                                                       @Param("deviceModel") String deviceModel);

    TrustedDevice selectIosProfileRecoverCandidate(@Param("userId") Long userId,
                                                   @Param("deviceFingerprintHash") String deviceFingerprintHash);

    TrustedDevice selectOtherUserByFingerprintHash(@Param("deviceFingerprintHash") String deviceFingerprintHash,
                                                   @Param("userId") Long userId);

    TrustedDevice selectOtherUserPrimaryByFingerprintHash(@Param("deviceFingerprintHash") String deviceFingerprintHash,
                                                          @Param("userId") Long userId);

    List<TrustedDevice> selectTrustedDeviceList(TrustedDevice trustedDevice);

    int countActiveByUserId(@Param("userId") Long userId);

    int countRecentByUserId(@Param("userId") Long userId, @Param("days") int days);

    int countDistinctUsersByFingerprintHash(@Param("deviceFingerprintHash") String deviceFingerprintHash);

    int countDistinctOtherUsersByFingerprintHash(@Param("deviceFingerprintHash") String deviceFingerprintHash,
                                                 @Param("userId") Long userId);

    int countDistinctOtherPrimaryUsersByFingerprintHash(@Param("deviceFingerprintHash") String deviceFingerprintHash,
                                                        @Param("userId") Long userId);

    int insertTrustedDevice(TrustedDevice trustedDevice);

    int updateTrustedDevice(TrustedDevice trustedDevice);

    int updateLastSeen(@Param("deviceId") String deviceId, @Param("lastIp") String lastIp);

    int updateLastClock(@Param("deviceId") String deviceId, @Param("lastIp") String lastIp);

    int updateStatus(@Param("deviceId") String deviceId,
                     @Param("status") String status,
                     @Param("riskScore") Integer riskScore,
                     @Param("riskReason") String riskReason,
                     @Param("activated") boolean activated);

    int unbindPrimary(@Param("deviceId") String deviceId,
                      @Param("riskReason") String riskReason);

    int deleteByDeviceId(@Param("deviceId") String deviceId);

    int clearPrimaryByUserId(@Param("userId") Long userId);

    int setPrimary(@Param("deviceId") String deviceId);
}
