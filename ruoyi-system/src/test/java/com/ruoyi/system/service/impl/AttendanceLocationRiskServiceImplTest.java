package com.ruoyi.system.service.impl;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import com.ruoyi.system.domain.AttendanceLocationRisk;
import com.ruoyi.system.domain.AttendanceRecord;
import com.ruoyi.system.domain.GpsTrack;
import com.ruoyi.system.domain.dto.AttendanceLocationRiskRequest;
import com.ruoyi.system.mapper.AttendanceLocationRiskMapper;
import com.ruoyi.system.mapper.CompanyLocationMapper;
import com.ruoyi.system.mapper.GpsTrackMapper;
import com.ruoyi.system.mapper.SysUserMapper;
import com.ruoyi.system.service.IPushNotificationService;
import com.ruoyi.system.service.ISysConfigService;
import com.ruoyi.system.service.ISysUserNoticeService;

class AttendanceLocationRiskServiceImplTest
{
    @InjectMocks
    private AttendanceLocationRiskServiceImpl service;

    @Mock
    private AttendanceLocationRiskMapper attendanceLocationRiskMapper;

    @Mock
    private CompanyLocationMapper companyLocationMapper;

    @Mock
    private GpsTrackMapper gpsTrackMapper;

    @Mock
    private ISysConfigService configService;

    @Mock
    private SysUserMapper sysUserMapper;

    @Mock
    private ISysUserNoticeService userNoticeService;

    @Mock
    private IPushNotificationService pushNotificationService;

    @BeforeEach
    void setUp()
    {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void evaluateClockBlockBlocksAndroidMockLocation()
    {
        AttendanceRecord record = buildRecord("android", "android");
        record.getLocationRisk().setClientMocked(true);

        AttendanceLocationRisk risk = service.evaluateClockBlock(record);

        assertNotNull(risk);
        assertTrue(risk.getRiskFlags().contains("MOCK_PROVIDER"));
        assertTrue(risk.getRiskFlags().contains("CLOCK_BLOCKED"));
        verify(attendanceLocationRiskMapper).insertAttendanceLocationRisk(any(AttendanceLocationRisk.class));
    }

    @Test
    void evaluateClockBlockDoesNotApplyAndroidRuleToIos()
    {
        AttendanceRecord record = buildRecord("ios", "ios");
        record.getLocationRisk().setClientMocked(true);

        AttendanceLocationRisk risk = service.evaluateClockBlock(record);

        assertNull(risk);
        verify(attendanceLocationRiskMapper, never()).insertAttendanceLocationRisk(any(AttendanceLocationRisk.class));
    }

    @Test
    void evaluateClockBlockAllowsAndroidSpecificFlagWithoutPlatformText()
    {
        AttendanceRecord record = buildRecord("", "");
        record.getLocationRisk().setRiskFlags(Collections.singletonList("ANDROID_NATIVE_MOCK_LOCATION"));

        AttendanceLocationRisk risk = service.evaluateClockBlock(record);

        assertNotNull(risk);
        assertTrue(risk.getRiskFlags().contains("ANDROID_NATIVE_MOCK_LOCATION"));
        assertTrue(risk.getRiskFlags().contains("CLOCK_BLOCKED"));
        verify(attendanceLocationRiskMapper).insertAttendanceLocationRisk(any(AttendanceLocationRisk.class));
    }

    @Test
    void evaluateClockBlockBlocksAndroidRequestWithoutSecurityEvidence()
    {
        AttendanceRecord record = new AttendanceRecord();
        record.setEmployeeId(1L);
        record.setEmployeeName("tester");
        record.setDeviceType("android");

        AttendanceLocationRisk risk = service.evaluateClockBlock(record);

        assertNotNull(risk);
        assertTrue(risk.getRiskFlags().contains("NO_ANDROID_SECURITY_EVIDENCE"));
        assertTrue(risk.getRiskFlags().contains("CLOCK_BLOCKED"));
        verify(attendanceLocationRiskMapper).insertAttendanceLocationRisk(any(AttendanceLocationRisk.class));
    }

    @Test
    void evaluateClockBlockAllowsAndroidDeveloperOptionsWithoutMockApp()
    {
        AttendanceRecord record = buildRecord("android", "android");
        record.getLocationRisk().setRiskFlags(Collections.singletonList("ANDROID_DEVELOPER_OPTIONS_ENABLED"));

        AttendanceLocationRisk risk = service.evaluateClockBlock(record);

        assertNull(risk);
        verify(attendanceLocationRiskMapper, never()).insertAttendanceLocationRisk(any(AttendanceLocationRisk.class));
    }

    @Test
    void evaluateClockBlockBlocksAndroidSelectedMockLocationApp()
    {
        AttendanceRecord record = buildRecord("android", "android");
        record.getLocationRisk().setRiskFlags(Collections.singletonList("MOCK_LOCATION_APP_SELECTED"));

        AttendanceLocationRisk risk = service.evaluateClockBlock(record);

        assertNotNull(risk);
        assertTrue(risk.getRiskFlags().contains("MOCK_LOCATION_APP_SELECTED"));
        assertTrue(risk.getRiskFlags().contains("CLOCK_BLOCKED"));
        verify(attendanceLocationRiskMapper).insertAttendanceLocationRisk(any(AttendanceLocationRisk.class));
    }

    @Test
    void evaluateClockBlockBlocksIosSoftwareSimulatedLocation()
    {
        AttendanceRecord record = buildRecord("ios", "ios");
        record.getLocationRisk().setRiskFlags(Collections.singletonList("IOS_SOFTWARE_SIMULATED_LOCATION"));

        AttendanceLocationRisk risk = service.evaluateClockBlock(record);

        assertNotNull(risk);
        assertTrue(risk.getRiskFlags().contains("IOS_SOFTWARE_SIMULATED_LOCATION"));
        assertTrue(risk.getRiskFlags().contains("CLOCK_BLOCKED"));
        verify(attendanceLocationRiskMapper).insertAttendanceLocationRisk(any(AttendanceLocationRisk.class));
    }

    @Test
    void evaluateClockBlockBlocksIosImpossibleLocationJumpFromClientHistory()
    {
        AttendanceRecord record = buildRecord("ios", "ios");
        record.getLocationRisk().setMaxHistoricalJumpDistance(new BigDecimal("5000"));
        record.getLocationRisk().setMaxHistoricalSpeedMps(new BigDecimal("100"));

        AttendanceLocationRisk risk = service.evaluateClockBlock(record);

        assertNotNull(risk);
        assertTrue(risk.getRiskFlags().contains("IOS_IMPOSSIBLE_LOCATION_JUMP"));
        assertTrue(risk.getRiskFlags().contains("CLOCK_BLOCKED"));
        verify(attendanceLocationRiskMapper).insertAttendanceLocationRisk(any(AttendanceLocationRisk.class));
    }

    @Test
    void evaluateClockBlockBlocksIosLocationAttributeAnomaly()
    {
        AttendanceRecord record = buildRecord("ios", "ios");
        record.getLocationRisk().setRiskFlags(Collections.singletonList("IOS_LOCATION_ATTRIBUTE_ANOMALY"));

        AttendanceLocationRisk risk = service.evaluateClockBlock(record);

        assertNotNull(risk);
        assertTrue(risk.getRiskFlags().contains("IOS_LOCATION_ATTRIBUTE_ANOMALY"));
        assertTrue(risk.getRiskFlags().contains("CLOCK_BLOCKED"));
        verify(attendanceLocationRiskMapper).insertAttendanceLocationRisk(any(AttendanceLocationRisk.class));
    }

    @Test
    void evaluateClockBlockBlocksIosImpossibleLocationJumpFromServerTrack()
    {
        AttendanceRecord record = buildRecord("ios", "ios");
        Date clockTime = new Date();
        record.setClockTime(clockTime);
        record.setGpsLat(new BigDecimal("31.230416"));
        record.setGpsLng(new BigDecimal("121.473701"));

        GpsTrack track = new GpsTrack();
        track.setEmployeeId(1L);
        track.setGpsLat(new BigDecimal("31.130416"));
        track.setGpsLng(new BigDecimal("121.373701"));
        track.setRecordTime(new Date(clockTime.getTime() - 60_000L));
        when(gpsTrackMapper.selectGpsTrackList(any(GpsTrack.class))).thenReturn(Arrays.asList(track));

        AttendanceLocationRisk risk = service.evaluateClockBlock(record);

        assertNotNull(risk);
        assertTrue(risk.getRiskFlags().contains("SERVER_IMPOSSIBLE_LOCATION_JUMP"));
        assertTrue(risk.getRiskFlags().contains("CLOCK_BLOCKED"));
        verify(attendanceLocationRiskMapper).insertAttendanceLocationRisk(any(AttendanceLocationRisk.class));
    }

    @Test
    void evaluateClockBlockDoesNotBlockIosAccessoryLocationOnly()
    {
        AttendanceRecord record = buildRecord("ios", "ios");
        record.getLocationRisk().setRiskFlags(Collections.singletonList("IOS_LOCATION_FROM_ACCESSORY"));

        AttendanceLocationRisk risk = service.evaluateClockBlock(record);

        assertNull(risk);
        verify(attendanceLocationRiskMapper, never()).insertAttendanceLocationRisk(any(AttendanceLocationRisk.class));
    }

    private AttendanceRecord buildRecord(String deviceType, String appPlatform)
    {
        AttendanceRecord record = new AttendanceRecord();
        record.setEmployeeId(1L);
        record.setEmployeeName("tester");
        record.setDeviceType(deviceType);
        AttendanceLocationRiskRequest request = new AttendanceLocationRiskRequest();
        request.setAppPlatform(appPlatform);
        record.setLocationRisk(request);
        return record;
    }
}
