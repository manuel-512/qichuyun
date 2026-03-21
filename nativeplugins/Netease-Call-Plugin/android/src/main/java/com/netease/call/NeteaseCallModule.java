package com.netease.call;

import io.dcloud.feature.uniapp.annotation.UniJSMethod;
import io.dcloud.feature.uniapp.bridge.UniJSCallback;
import io.dcloud.feature.uniapp.common.UniModule;
import com.alibaba.fastjson.JSONObject;

/**
 * 网易云信通话录音插件
 */
public class NeteaseCallModule extends UniModule {

    /**
     * 初始化通话SDK
     */
    @UniJSMethod(uiThread = false)
    public void initCallKit(JSONObject options, UniJSCallback callback) {
        // TODO: 初始化网易云信SDK
        if (callback != null) {
            JSONObject result = new JSONObject();
            result.put("success", true);
            result.put("message", "初始化成功");
            callback.invoke(result);
        }
    }

    /**
     * 发起通话
     */
    @UniJSMethod(uiThread = false)
    public void makeCall(JSONObject options, UniJSCallback callback) {
        // TODO: 发起通话并开启录音
        String phoneNumber = options.getString("phoneNumber");
        String customerId = options.getString("customerId");

        if (callback != null) {
            JSONObject result = new JSONObject();
            result.put("success", true);
            result.put("callId", "test_call_id");
            result.put("customerId", customerId);
            callback.invoke(result);
        }
    }
}
