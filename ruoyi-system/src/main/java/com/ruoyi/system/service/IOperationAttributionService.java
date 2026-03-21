package com.ruoyi.system.service;

import java.util.Map;

/**
 * 转化归因Service
 *
 * @author 阿然
 */
public interface IOperationAttributionService
{
    /**
     * 首触归因
     */
    public Map<String, Object> getFirstTouchAttribution(Integer months);

    /**
     * 末触归因
     */
    public Map<String, Object> getLastTouchAttribution(Integer months);

    /**
     * 多触点线性归因
     */
    public Map<String, Object> getMultiTouchAttribution(Integer months);

    /**
     * 渠道转化时长
     */
    public Map<String, Object> getChannelConversionDuration(Integer months);

    /**
     * 渠道成交贡献
     */
    public Map<String, Object> getChannelDealContribution(Integer months);

    /**
     * 人员转化效率
     */
    public Map<String, Object> getStaffConversionEfficiency(Integer months);

    /**
     * 周/月复盘模板
     */
    public Map<String, Object> getReviewTemplate();
}
