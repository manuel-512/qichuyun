package com.ruoyi.system.service;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.domain.OperationChannelAccount;
import com.ruoyi.system.domain.OperationInteractionRaw;
import com.ruoyi.system.mapper.OperationChannelAccountMapper;
import com.ruoyi.system.mapper.OperationContentPostMapper;
import com.ruoyi.system.mapper.OperationDataQualityReportMapper;
import com.ruoyi.system.mapper.OperationInteractionRawMapper;
import com.ruoyi.system.service.impl.OperationChannelAccountServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 渠道接入核心链路测试（8.1.1）
 * 覆盖：授权、拉取、重试、断链恢复
 */
@ExtendWith(MockitoExtension.class)
class OperationChannelAccountServiceTest
{
    private static final String UPDATE_BY = "tester";
    private static final String SCOPE_INTERACTION = "interaction";

    @Mock
    private OperationChannelAccountMapper operationChannelAccountMapper;

    @Mock
    private OperationContentPostMapper operationContentPostMapper;

    @Mock
    private OperationDataQualityReportMapper operationDataQualityReportMapper;

    @Mock
    private OperationInteractionRawMapper operationInteractionRawMapper;

    @Mock
    private ISysUserNoticeService userNoticeService;

    @InjectMocks
    private OperationChannelAccountServiceImpl operationChannelAccountService;

    @Test
    void testAuthorizationRefreshTokenSuccess()
    {
        OperationChannelAccount account = buildAuthorizedAccount();
        account.setRefreshToken("refresh_xxx");
        when(operationChannelAccountMapper.selectOperationChannelAccountById(1L)).thenReturn(account);
        when(operationChannelAccountMapper.updateOperationChannelAccount(any(OperationChannelAccount.class))).thenReturn(1);

        int rows = operationChannelAccountService.refreshToken(1L, UPDATE_BY);

        assertEquals(1, rows);
        verify(operationChannelAccountMapper, times(1)).insertSyncLog(eq(1L), eq("token"), any(String.class), eq("1"), eq(null));
        verify(operationChannelAccountMapper, times(1)).updateOperationChannelAccount(any(OperationChannelAccount.class));
    }

    @Test
    void testDataPullInteractionSuccess()
    {
        OperationChannelAccount account = buildAuthorizedAccount();
        when(operationChannelAccountMapper.selectOperationChannelAccountById(1L)).thenReturn(account);
        when(operationInteractionRawMapper.selectByAccountAndInteractionId(anyLong(), any(String.class))).thenReturn(null);
        when(operationInteractionRawMapper.selectRecentInteractions(any(Date.class))).thenReturn(new ArrayList<>());
        when(operationInteractionRawMapper.insertOperationInteractionRaw(any(OperationInteractionRaw.class))).thenReturn(1);
        when(operationDataQualityReportMapper.selectByDateScopeAccount(any(Date.class), eq(SCOPE_INTERACTION), eq(1L))).thenReturn(null);

        int pullCount = operationChannelAccountService.syncChannelData(1L, SCOPE_INTERACTION, UPDATE_BY);

        assertEquals(35, pullCount);
        verify(operationChannelAccountMapper, times(1))
            .insertSyncLogDetail(eq(1L), eq(SCOPE_INTERACTION), any(String.class), eq("1"), eq(35), eq(0), eq(null));
    }

    @Test
    void testRetryMechanismFailAfterThreeTimes()
    {
        OperationChannelAccount account = buildAuthorizedAccount();
        when(operationChannelAccountMapper.selectOperationChannelAccountById(1L)).thenReturn(account);
        when(operationInteractionRawMapper.selectByAccountAndInteractionId(anyLong(), any(String.class))).thenReturn(null);
        when(operationInteractionRawMapper.selectRecentInteractions(any(Date.class))).thenReturn(List.of());
        when(operationInteractionRawMapper.insertOperationInteractionRaw(any(OperationInteractionRaw.class)))
            .thenThrow(new RuntimeException("mock network timeout"));

        ServiceException ex = assertThrows(ServiceException.class,
            () -> operationChannelAccountService.syncChannelData(1L, SCOPE_INTERACTION, UPDATE_BY));

        assertNotNull(ex.getMessage());
        verify(operationInteractionRawMapper, times(3)).insertOperationInteractionRaw(any(OperationInteractionRaw.class));
        verify(operationChannelAccountMapper, times(1))
            .insertSyncLogDetail(eq(1L), eq(SCOPE_INTERACTION), any(String.class), eq("2"), eq(0), eq(0), any(String.class));
    }

    @Test
    void testReconnectRecoverySuccess()
    {
        OperationChannelAccount broken = buildAuthorizedAccount();
        broken.setAuthStatus("2");
        broken.setRefreshToken("refresh_recover");
        when(operationChannelAccountMapper.selectOperationChannelAccountById(1L)).thenReturn(broken);
        when(operationChannelAccountMapper.updateOperationChannelAccount(any(OperationChannelAccount.class))).thenReturn(1);

        int rows = operationChannelAccountService.reconnectAccount(1L, UPDATE_BY);

        assertEquals(1, rows);
        verify(operationChannelAccountMapper, times(1)).insertSyncLog(eq(1L), eq("token"), any(String.class), eq("1"), eq(null));
    }

    private OperationChannelAccount buildAuthorizedAccount()
    {
        OperationChannelAccount account = new OperationChannelAccount();
        account.setId(1L);
        account.setChannelType("wechat_mp");
        account.setAccountName("test_account");
        account.setAuthStatus("1");
        account.setAccessToken("token_xxx");
        account.setTokenExpireTime(new Date(System.currentTimeMillis() + 24L * 3600 * 1000));
        return account;
    }
}
