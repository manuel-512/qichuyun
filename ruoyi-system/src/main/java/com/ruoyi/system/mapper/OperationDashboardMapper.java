package com.ruoyi.system.mapper;

import java.util.Date;
import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.OperationChannelTrendItem;
import com.ruoyi.system.domain.OperationContentHotItem;
import com.ruoyi.system.domain.OperationChannelRoiItem;
import com.ruoyi.system.domain.OperationFunnelSummary;
import com.ruoyi.system.domain.OperationRealtimeLeadItem;
import com.ruoyi.system.domain.OperationStaffPerformanceItem;
import com.ruoyi.system.domain.OperationPeakHourItem;

/**
 * 运营驾驶舱统计Mapper
 *
 * @author 阿然
 */
public interface OperationDashboardMapper
{
    public Long sumImpressionByRange(@Param("startTime") Date startTime, @Param("endTime") Date endTime);

    public Long countInteractionsByRange(@Param("startTime") Date startTime, @Param("endTime") Date endTime);

    public Long countValidLeadsByRange(@Param("startTime") Date startTime, @Param("endTime") Date endTime);

    public Long countHighIntentLeadsByRange(@Param("startTime") Date startTime, @Param("endTime") Date endTime);

        public List<OperationChannelTrendItem> selectChannelTrend(@Param("startTime") Date startTime,
            @Param("endTime") Date endTime);

        public List<OperationContentHotItem> selectHotContents(@Param("startTime") Date startTime,
            @Param("endTime") Date endTime,
            @Param("limit") int limit);

        public List<OperationPeakHourItem> selectPeakHourStats(@Param("startTime") Date startTime,
            @Param("endTime") Date endTime);

        public OperationFunnelSummary selectFunnelSummary(@Param("startTime") Date startTime,
            @Param("endTime") Date endTime);

        public List<OperationChannelRoiItem> selectChannelRoiItems(@Param("startTime") Date startTime,
            @Param("endTime") Date endTime);

        public List<OperationRealtimeLeadItem> selectRealtimeLeads(@Param("startTime") Date startTime,
            @Param("endTime") Date endTime,
            @Param("limit") int limit);

        public Long countHighIntentPending(@Param("startTime") Date startTime,
            @Param("endTime") Date endTime);

        public Long countTimeoutPending(@Param("deadline") Date deadline);

        public List<OperationStaffPerformanceItem> selectStaffTimelinessRanking(@Param("startTime") Date startTime,
            @Param("endTime") Date endTime,
            @Param("limit") int limit);

        public List<OperationStaffPerformanceItem> selectStaffFollowupConversionRanking(@Param("startTime") Date startTime,
            @Param("endTime") Date endTime,
            @Param("limit") int limit);

        public List<OperationStaffPerformanceItem> selectStaffLeadContributionRanking(@Param("startTime") Date startTime,
            @Param("endTime") Date endTime,
            @Param("limit") int limit);
}
