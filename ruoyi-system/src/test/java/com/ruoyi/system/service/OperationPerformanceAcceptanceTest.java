package com.ruoyi.system.service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import com.ruoyi.system.domain.OperationChannelAccount;
import com.ruoyi.system.mapper.OperationChannelAccountMapper;
import com.ruoyi.system.mapper.OperationContentPostMapper;
import com.ruoyi.system.mapper.OperationDashboardMapper;
import com.ruoyi.system.mapper.OperationDataQualityReportMapper;
import com.ruoyi.system.mapper.OperationInteractionRawMapper;
import com.ruoyi.system.service.impl.OperationChannelAccountServiceImpl;
import com.ruoyi.system.service.impl.OperationDashboardServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 性能与吞吐验收测试（8.2.1）
 */
@ExtendWith(MockitoExtension.class)
class OperationPerformanceAcceptanceTest
{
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

    @Mock
    private OperationDashboardMapper operationDashboardMapper;

    @InjectMocks
    private OperationChannelAccountServiceImpl operationChannelAccountService;

    @InjectMocks
    private OperationDashboardServiceImpl operationDashboardService;

    @Test
    void testHighPeakCommentIngestionThroughput()
    {
        List<OperationChannelAccount> accountList = buildAuthorizedAccounts(120);
        when(operationChannelAccountMapper.selectOperationChannelAccountList(any(OperationChannelAccount.class)))
            .thenReturn(accountList);
        when(operationChannelAccountMapper.selectOperationChannelAccountById(anyLong()))
            .thenAnswer(invocation -> buildAuthorizedAccount(invocation.getArgument(0)));
        when(operationInteractionRawMapper.selectByAccountAndInteractionId(anyLong(), any(String.class))).thenReturn(null);
        when(operationInteractionRawMapper.selectRecentInteractions(any(Date.class))).thenReturn(Collections.emptyList());
        when(operationInteractionRawMapper.insertOperationInteractionRaw(any())).thenReturn(1);
        when(operationDataQualityReportMapper.selectByDateScopeAccount(any(Date.class), eq(SCOPE_INTERACTION), anyLong()))
            .thenReturn(null);

        long start = System.nanoTime();
        int success = operationChannelAccountService.syncAuthorizedAccountsByScope(SCOPE_INTERACTION);
        long costMs = (System.nanoTime() - start) / 1_000_000;

        assertEquals(120, success);
        assertTrue(costMs < 5000, "高峰评论入库吞吐回归耗时过高: " + costMs + "ms");
        verify(operationChannelAccountMapper, times(120)).insertSyncLogDetail(
            anyLong(), eq(SCOPE_INTERACTION), any(String.class), eq("1"), eq(35), eq(0), eq(null));
    }

    @Test
    void testDashboardQueryResponseTime()
    {
        when(operationDashboardMapper.sumImpressionByRange(any(Date.class), any(Date.class))).thenReturn(1000L);
        when(operationDashboardMapper.countInteractionsByRange(any(Date.class), any(Date.class))).thenReturn(300L);
        when(operationDashboardMapper.countValidLeadsByRange(any(Date.class), any(Date.class))).thenReturn(90L);
        when(operationDashboardMapper.countHighIntentLeadsByRange(any(Date.class), any(Date.class))).thenReturn(36L);
        when(operationDashboardMapper.selectChannelTrend(any(Date.class), any(Date.class))).thenReturn(Collections.emptyList());
        when(operationDashboardMapper.selectHotContents(any(Date.class), any(Date.class), any(Integer.class)))
            .thenReturn(Collections.emptyList());
        when(operationDashboardMapper.selectPeakHourStats(any(Date.class), any(Date.class)))
            .thenReturn(Collections.emptyList());

        long start = System.nanoTime();
        assertNotNull(operationDashboardService.getOverview());
        assertNotNull(operationDashboardService.getChannelTrend());
        assertNotNull(operationDashboardService.getHotContents(10));
        assertNotNull(operationDashboardService.getPeakHourStats());
        long costMs = (System.nanoTime() - start) / 1_000_000;

        assertTrue(costMs < 1500, "看板查询响应时间回归耗时过高: " + costMs + "ms");
    }

    private List<OperationChannelAccount> buildAuthorizedAccounts(int size)
    {
        List<OperationChannelAccount> list = new ArrayList<>();
        for (int i = 1; i <= size; i++)
        {
            list.add(buildAuthorizedAccount((long) i));
        }
        return list;
    }

    private OperationChannelAccount buildAuthorizedAccount(Long id)
    {
        OperationChannelAccount account = new OperationChannelAccount();
        account.setId(id);
        account.setChannelType("wechat_mp");
        account.setAccountName("account_" + id);
        account.setAuthStatus("1");
        account.setRefreshToken("refresh_" + id);
        account.setAccessToken("token_" + id);
        account.setTokenExpireTime(new Date(System.currentTimeMillis() + 24L * 3600 * 1000));
        return account;
    }
}
