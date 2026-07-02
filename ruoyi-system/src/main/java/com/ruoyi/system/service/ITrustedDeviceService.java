package com.ruoyi.system.service;

import java.util.List;
import java.util.Map;
import com.ruoyi.system.domain.TrustedDevice;
import com.ruoyi.system.domain.dto.TrustedDeviceDiagnosticRequest;
import com.ruoyi.system.domain.dto.TrustedDeviceRegisterRequest;
import com.ruoyi.system.domain.dto.TrustedDeviceVerifyRequest;

public interface ITrustedDeviceService
{
    TrustedDevice registerDevice(Long userId, TrustedDeviceRegisterRequest request, String ip, String userAgent);

    TrustedDevice bindFirstPrimaryDevice(Long userId, TrustedDeviceRegisterRequest request, String ip, String userAgent);

    TrustedDevice recoverDeviceForLogin(Long userId, TrustedDeviceRegisterRequest request, String ip, String userAgent);

    Map<String, Object> createChallenge(Long userId, String deviceId, String purpose, String ip, String userAgent);

    void verifyForClock(Long userId, TrustedDeviceVerifyRequest request, String ip, String userAgent);

    TrustedDevice activatePrimaryAfterSuccessfulClock(Long userId, String deviceId, String ip, String userAgent);

    void logClientDiagnostic(Long userId, TrustedDeviceDiagnosticRequest request, String ip, String userAgent);

    List<TrustedDevice> selectUserDevices(Long userId);

    List<TrustedDevice> selectDeviceList(TrustedDevice query);

    TrustedDevice approveDevice(String deviceId, Long operatorId, String ip, String userAgent);

    TrustedDevice blockDevice(String deviceId, Long operatorId, String ip, String userAgent);

    TrustedDevice markReview(String deviceId, Long operatorId, String ip, String userAgent);

    TrustedDevice setPrimaryDevice(String deviceId, Long operatorId, String ip, String userAgent);

    TrustedDevice unbindPrimaryDevice(String deviceId, Long operatorId, String ip, String userAgent);

    TrustedDevice deleteDevice(String deviceId, Long operatorId, String ip, String userAgent);

    void logEvent(Long userId, String deviceId, String eventType, String result, String ip, String userAgent,
                  Integer riskScore, String remark);
}
