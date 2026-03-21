package com.ruoyi.system.service;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import com.ruoyi.system.domain.OperationDashboardOverview;
import com.ruoyi.system.mapper.OperationAttributionMapper;
import com.ruoyi.system.mapper.OperationDashboardMapper;
import com.ruoyi.system.service.impl.OperationAttributionServiceImpl;
import com.ruoyi.system.service.impl.OperationDashboardServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * 正式验收测试（8.3.2）
 */
@ExtendWith(MockitoExtension.class)
class OperationFormalAcceptanceTest
{
    @Mock
    private OperationDashboardMapper operationDashboardMapper;

    @Mock
    private OperationAttributionMapper operationAttributionMapper;

    @InjectMocks
    private OperationDashboardServiceImpl operationDashboardService;

    @InjectMocks
    private OperationAttributionServiceImpl operationAttributionService;

    @Test
    void testManagementDashboardAcceptance()
    {
        when(operationDashboardMapper.sumImpressionByRange(any(), any())).thenReturn(1000L);
        when(operationDashboardMapper.countInteractionsByRange(any(), any())).thenReturn(300L);
        when(operationDashboardMapper.countValidLeadsByRange(any(), any())).thenReturn(90L);
        when(operationDashboardMapper.countHighIntentLeadsByRange(any(), any())).thenReturn(36L, 24L);

        OperationDashboardOverview overview = operationDashboardService.getOverview();

        assertNotNull(overview);
        assertEquals(1000L, overview.getTodayImpression());
        assertEquals(300L, overview.getInteractionTotal());
        assertEquals(90L, overview.getLeadTotal());
        assertEquals(36L, overview.getHighIntentLeadTotal());
        assertEquals(new BigDecimal("40.00"), overview.getConversionRate());
    }

    @Test
    void testMetricCaliberAcceptance()
    {
        Map<String, Object> rowA = new LinkedHashMap<>();
        rowA.put("channelType", "wechat_mp");
        rowA.put("dealCount", 2L);
        rowA.put("dealAmount", new BigDecimal("200.00"));

        Map<String, Object> rowB = new LinkedHashMap<>();
        rowB.put("channelType", "douyin");
        rowB.put("dealCount", 1L);
        rowB.put("dealAmount", new BigDecimal("100.00"));

        when(operationAttributionMapper.selectChannelDealContribution(any(), any())).thenReturn(List.of(rowA, rowB));

        Map<String, Object> data = operationAttributionService.getChannelDealContribution(1);

        assertEquals(3L, data.get("totalDealCount"));
        assertEquals(new BigDecimal("300.00"), data.get("totalDealAmount"));

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> items = (List<Map<String, Object>>) data.get("items");
        assertEquals(2, items.size());
        assertEquals(new BigDecimal("66.67"), items.get(0).get("dealCountContributionRate"));
        assertEquals(new BigDecimal("33.33"), items.get(1).get("dealCountContributionRate"));
        assertEquals(new BigDecimal("66.67"), items.get(0).get("dealAmountContributionRate"));
        assertEquals(new BigDecimal("33.33"), items.get(1).get("dealAmountContributionRate"));
    }
}
