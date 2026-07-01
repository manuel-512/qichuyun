package com.ruoyi.system.service.impl;

import java.util.HashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.system.domain.UserPushCid;
import com.ruoyi.system.service.IPushService;
import com.ruoyi.system.service.IUserPushCidService;

/**
 * 推送服务实现 - 调用 uniCloud 云函数发送推送（透传模式）
 * 
 * 云函数URL: https://fc-mp-e114833c-8fe9-48d4-ba6b-671d2b72b243.next.bspapp.com/send-push
 * APP的appId: __UNI__7A8E33D
 * 
 * @author ruoyi
 */
@Service
public class PushServiceImpl implements IPushService
{
    private static final Logger log = LoggerFactory.getLogger(PushServiceImpl.class);
    
    private static final String CLOUD_FUNCTION_URL = "https://fc-mp-e114833c-8fe9-48d4-ba6b-671d2b72b243.next.bspapp.com/send-push";

    @Autowired
    private IUserPushCidService userPushCidService;

    private RestTemplate restTemplate = new RestTemplate();

    @Override
    public boolean sendApprovalPush(Long userId, String title, String content, Map<String, Object> payload)
    {
        try
        {
            UserPushCid userCid = userPushCidService.getUserCid(userId);
            if (userCid == null || userCid.getCid() == null)
            {
                log.warn("[Push] 用户 {} 未绑定CID，跳过推送", userId);
                return false;
            }

            String cid = userCid.getCid();
            log.info("[Push] 发送审批通知给用户 {}，CID: {}", userId, cid);

            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("cids", new String[]{cid});
            requestBody.put("title", title);
            requestBody.put("content", content);
            requestBody.put("payload", payload);
            requestBody.put("request_id", System.currentTimeMillis() + "_" + userId);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            
            HttpEntity<String> entity = new HttpEntity<>(JSON.toJSONString(requestBody), headers);
            
            log.info("[Push] 调用云函数发送推送，请求体: {}", JSON.toJSONString(requestBody));
            
            ResponseEntity<String> response = restTemplate.postForEntity(
                CLOUD_FUNCTION_URL, 
                entity, 
                String.class
            );
            
            log.info("[Push] 云函数返回: {}", response.getBody());
            
            JSONObject result = JSONObject.parseObject(response.getBody());
            if (result != null && result.getIntValue("errCode") == 0)
            {
                log.info("[Push] 推送成功");
                return true;
            }
            else
            {
                log.error("[Push] 推送失败: {}", response.getBody());
                return false;
            }
        }
        catch (Exception e)
        {
            log.error("[Push] 发送推送异常: {}", e.getMessage(), e);
            return false;
        }
    }
}