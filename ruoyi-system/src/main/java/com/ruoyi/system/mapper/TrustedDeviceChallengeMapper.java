package com.ruoyi.system.mapper;

import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.TrustedDeviceChallenge;

public interface TrustedDeviceChallengeMapper
{
    TrustedDeviceChallenge selectByChallengeId(@Param("challengeId") String challengeId);

    int insertTrustedDeviceChallenge(TrustedDeviceChallenge challenge);

    int markUsed(@Param("challengeId") String challengeId);
}
