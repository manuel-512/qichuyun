package com.ruoyi.system.service.platform;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * 多平台适配器工厂
 * 根据渠道类型获取对应的平台API适配器
 *
 * @author 阿然
 */
@Component
public class PlatformAdapterFactory
{
    private final Map<String, PlatformApiAdapter> adapterMap = new HashMap<>();

    public PlatformAdapterFactory(List<PlatformApiAdapter> adapters)
    {
        for (PlatformApiAdapter adapter : adapters)
        {
            adapterMap.put(adapter.getChannelType(), adapter);
        }
    }

    /**
     * 根据渠道类型获取适配器
     *
     * @param channelType 渠道类型（wechat_mp/wechat_video/douyin）
     * @return 适配器实例，不存在时返回null
     */
    public PlatformApiAdapter getAdapter(String channelType)
    {
        if (channelType == null)
        {
            return null;
        }
        // 微信视频号暂时复用公众号适配器（视频号API能力较有限，可后续独立扩展）
        if ("wechat_video".equals(channelType))
        {
            PlatformApiAdapter videoAdapter = adapterMap.get("wechat_video");
            return videoAdapter != null ? videoAdapter : adapterMap.get("wechat_mp");
        }
        return adapterMap.get(channelType);
    }

    /**
     * 判断是否有某渠道的适配器
     */
    public boolean hasAdapter(String channelType)
    {
        return getAdapter(channelType) != null;
    }

    /**
     * 获取所有支持的渠道类型
     */
    public java.util.Set<String> getSupportedChannelTypes()
    {
        return adapterMap.keySet();
    }
}
