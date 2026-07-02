package com.ruoyi.system.service.agent;

/**
 * Agent流式事件回调。
 */
public interface AgentStreamCallback
{
    void onEvent(String eventName, Object data);
}
