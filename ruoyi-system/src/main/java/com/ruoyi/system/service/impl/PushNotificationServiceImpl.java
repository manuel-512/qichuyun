package com.ruoyi.system.service.impl;

import cn.jiguang.common.resp.APIConnectionException;
import cn.jiguang.common.resp.APIRequestException;
import cn.jpush.api.JPushClient;
import cn.jpush.api.push.PushResult;
import cn.jpush.api.push.model.Platform;
import cn.jpush.api.push.model.PushPayload;
import cn.jpush.api.push.model.audience.Audience;
import cn.jpush.api.push.model.notification.AndroidNotification;
import cn.jpush.api.push.model.notification.IosNotification;
import cn.jpush.api.push.model.notification.Notification;
import com.ruoyi.common.config.JPushConfig;
import com.ruoyi.system.domain.UserPushCid;
import com.ruoyi.system.mapper.UserDeviceMapper;
import com.ruoyi.system.service.IPushNotificationService;
import com.ruoyi.system.service.IUserPushCidService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import javax.annotation.PostConstruct;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 推送通知Service实现（已迁移到个推直连方案）
 *
 * @author ruoyi
 */
@Service
public class PushNotificationServiceImpl implements IPushNotificationService
{
    private static final Logger log = LoggerFactory.getLogger(PushNotificationServiceImpl.class);

    @Autowired
    private UserDeviceMapper userDeviceMapper;

    @Autowired
    private JPushConfig jPushConfig;
    
    @Autowired
    private IUserPushCidService userPushCidService;
    
    @Autowired
    private com.ruoyi.system.service.IPushService pushService;

    private JPushClient jPushClient;

    @PostConstruct
    public void init() {
        if (jPushConfig.getEnabled() && jPushConfig.getAppKey() != null && !jPushConfig.getAppKey().isEmpty()
            && jPushConfig.getMasterSecret() != null && !jPushConfig.getMasterSecret().isEmpty()) {
            jPushClient = new JPushClient(jPushConfig.getMasterSecret(), jPushConfig.getAppKey());
            log.info("[推送] 个推配置已加载，enabled: {}, appKey: {}", jPushConfig.getEnabled(), jPushConfig.getAppKey());
        } else {
            log.info("[推送] 未启用或配置不完整（appKey或masterSecret为空）");
        }
    }

    @Override
    public void sendPushToUser(Long userId, String title, String content, String extras)
    {
        try {
            // 优先使用新的个推直连方案
            UserPushCid userCid = userPushCidService.getUserCid(userId);
            if (userCid != null && userCid.getCid() != null) {
                // 新方案：通过CID推送
                Map<String, Object> payload = new HashMap<>();
                if (extras != null) {
                    try {
                        payload = com.alibaba.fastjson2.JSON.parseObject(extras);
                    } catch (Exception e) {
                        log.warn("[推送] 解析extras失败: {}", e.getMessage());
                    }
                }
                boolean success = pushService.sendApprovalPush(userId, title, content, payload);
                log.info("[推送] 使用新方案发送，userId: {}, success: {}", userId, success);
                return;
            }

            // 兼容旧方案：使用极光
            if (!jPushConfig.getEnabled() || jPushClient == null) {
                log.info("[推送] 推送未配置，跳过");
                return;
            }

            List<String> tokens = userDeviceMapper.selectActiveTokensByUserId(userId);
            if (tokens == null || tokens.isEmpty()) {
                log.warn("[推送] 用户{}没有激活的设备", userId);
                return;
            }

            PushPayload payload = PushPayload.newBuilder()
                .setPlatform(Platform.android_ios())
                .setAudience(Audience.registrationId(tokens))
                .setNotification(Notification.newBuilder()
                    .setAlert(content)
                    .addPlatformNotification(AndroidNotification.newBuilder()
                        .setTitle(title)
                        .build())
                    .addPlatformNotification(IosNotification.newBuilder()
                        .setAlert(content)
                        .build())
                    .build())
                .build();

            PushResult result = jPushClient.sendPush(payload);
            log.info("[推送] 发送成功，用户ID:{}, 设备数:{}, msgId:{}", userId, tokens.size(), result.msg_id);
        } catch (APIConnectionException e) {
            log.error("[推送] 连接失败，用户ID:" + userId, e);
        } catch (APIRequestException e) {
            log.error("[推送] 请求失败，用户ID:" + userId + ", 错误码:" + e.getErrorCode(), e);
        } catch (Exception e) {
            log.error("[推送] 发送失败，用户ID:" + userId, e);
        }
    }

    @Override
    public void sendApprovalPush(Long approverId, String applicantName, String businessType)
    {
        String title = "待办提醒";
        String content = String.format("%s提交了%s申请，请及时审批", applicantName, getBusinessTypeName(businessType));
        String extras = String.format("{\"type\":\"%s\",\"action\":\"approval\"}", businessType);
        sendPushToUser(approverId, title, content, extras);
    }

    @Override
    public void sendApprovalResultPush(Long applicantId, String result, String businessType)
    {
        sendApprovalResultPush(applicantId, result, businessType, null, null);
    }

    @Override
    public void sendApprovalResultPush(Long applicantId, String result, String businessType, Long noticeId, Long businessId)
    {
        log.info("[推送] 开始发送审批结果通知，applicantId: {}, result: {}, businessType: {}, noticeId: {}", applicantId, result, businessType, noticeId);
        
        String title = "审批结果";
        String content = String.format("您的%s申请已%s", getBusinessTypeName(businessType), result);
        
        // 构建payload用于点击跳转
        Map<String, Object> payload = new HashMap<>();
        payload.put("type", "approval");
        payload.put("action", "result");
        payload.put("businessType", businessType);
        if (noticeId != null) {
            payload.put("noticeId", noticeId);
        }
        if (businessId != null) {
            payload.put("businessId", businessId);
        }
        
        log.info("[推送] 调用pushService.sendApprovalPush，applicantId: {}", applicantId);
        
        // 使用新方案发送
        try {
            boolean success = pushService.sendApprovalPush(applicantId, title, content, payload);
            log.info("[推送] 审批结果通知发送完成，applicantId: {}, success: {}", applicantId, success);
        } catch (Exception e) {
            log.error("[推送] 发送审批结果通知失败，applicantId: {}, error: {}", applicantId, e.getMessage(), e);
        }
    }

    private String getBusinessTypeName(String businessType) {
        switch (businessType) {
            case "leave": return "请假";
            case "makeup_clock": return "补卡";
            default: return "申请";
        }
    }
}
