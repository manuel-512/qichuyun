package com.ruoyi.system.mapper;

import java.util.Date;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Param;

/**
 * 转化归因Mapper
 *
 * @author 阿然
 */
public interface OperationAttributionMapper
{
    /**
     * 查询成交回流触点事件
     */
    public List<Map<String, Object>> selectDealTouchEvents(@Param("startTime") Date startTime,
        @Param("endTime") Date endTime);

    /**
     * 查询渠道转化时长
     */
    public List<Map<String, Object>> selectChannelConversionDuration(@Param("startTime") Date startTime,
        @Param("endTime") Date endTime);

    /**
     * 查询渠道成交贡献
     */
    public List<Map<String, Object>> selectChannelDealContribution(@Param("startTime") Date startTime,
        @Param("endTime") Date endTime);

    /**
     * 查询人员转化效率
     */
    public List<Map<String, Object>> selectStaffConversionEfficiency(@Param("startTime") Date startTime,
        @Param("endTime") Date endTime);

    /**
     * 查询按日成交统计
     */
    public List<Map<String, Object>> selectDailyDealStats(@Param("startTime") Date startTime,
        @Param("endTime") Date endTime);
}
