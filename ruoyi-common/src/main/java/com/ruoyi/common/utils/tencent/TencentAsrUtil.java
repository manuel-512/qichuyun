package com.ruoyi.common.utils.tencent;

import com.tencentcloudapi.common.Credential;
import com.tencentcloudapi.common.profile.ClientProfile;
import com.tencentcloudapi.common.profile.HttpProfile;
import com.tencentcloudapi.asr.v20190614.AsrClient;
import com.tencentcloudapi.asr.v20190614.models.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class TencentAsrUtil {

    @Value("${tencent.asr.secret-id}")
    private String secretId;

    @Value("${tencent.asr.secret-key}")
    private String secretKey;

    public String recognizeSpeech(String audioUrl) throws Exception {
        Credential cred = new Credential(secretId, secretKey);
        HttpProfile httpProfile = new HttpProfile();
        httpProfile.setEndpoint("asr.tencentcloudapi.com");

        ClientProfile clientProfile = new ClientProfile();
        clientProfile.setHttpProfile(httpProfile);

        AsrClient client = new AsrClient(cred, "ap-guangzhou", clientProfile);

        CreateRecTaskRequest req = new CreateRecTaskRequest();
        req.setEngineModelType("16k_zh");
        req.setChannelNum(1L);
        req.setResTextFormat(0L);
        req.setSourceType(0L);
        req.setUrl(audioUrl);

        // 启用说话人分离
        req.setSpeakerDiarization(1L);
        req.setSpeakerNumber(2L);

        CreateRecTaskResponse resp = client.CreateRecTask(req);
        Long taskId = resp.getData().getTaskId();

        System.out.println("【测试】ASR任务已创建，TaskId: " + taskId + "，已启用说话人分离");

        // 轮询获取结果
        for (int i = 0; i < 60; i++) {
            Thread.sleep(2000);

            DescribeTaskStatusRequest statusReq = new DescribeTaskStatusRequest();
            statusReq.setTaskId(taskId);
            DescribeTaskStatusResponse statusResp = client.DescribeTaskStatus(statusReq);

            Long status = statusResp.getData().getStatus();
            if (status == 2L) {
                String result = statusResp.getData().getResult();

                System.out.println("【测试】识别完成");
                System.out.println("【测试】原始Result: " + result.substring(0, Math.min(200, result.length())));

                // 格式化转录文本
                String formattedText = formatTranscriptWithSpeakers(result);
                System.out.println("【测试】格式化后: " + formattedText.substring(0, Math.min(200, formattedText.length())));

                return formattedText;
            } else if (status == 3L) {
                throw new Exception("识别失败: " + statusResp.getData().getErrorMsg());
            }
        }

        throw new Exception("识别超时");
    }

    /**
     * 格式化转录文本，将说话人ID转换为角色标签
     */
    private String formatTranscriptWithSpeakers(String rawText) {
        if (rawText == null || !rawText.contains("[")) {
            return rawText;
        }

        StringBuilder formatted = new StringBuilder();
        String[] lines = rawText.split("\n");

        // 判断哪个ID是销售（通常第一个说话的是销售）
        Integer salesId = null;
        for (String line : lines) {
            if (line.trim().isEmpty()) continue;
            Integer speakerId = extractSpeakerId(line);
            if (speakerId != null) {
                salesId = speakerId;
                break;
            }
        }

        for (String line : lines) {
            if (line.trim().isEmpty()) continue;

            Integer speakerId = extractSpeakerId(line);
            String text = extractText(line);

            if (speakerId != null && text != null) {
                String role = speakerId.equals(salesId) ? "销售" : "客户";
                formatted.append("[").append(role).append("] ").append(text).append("\n");
            }
        }

        return formatted.toString().trim();
    }

    private Integer extractSpeakerId(String line) {
        try {
            int lastComma = line.lastIndexOf(',');
            int closeBracket = line.indexOf(']');
            if (lastComma > 0 && closeBracket > lastComma) {
                String idStr = line.substring(lastComma + 1, closeBracket).trim();
                return Integer.parseInt(idStr);
            }
        } catch (Exception e) {
            // ignore
        }
        return null;
    }

    private String extractText(String line) {
        int closeBracket = line.indexOf(']');
        if (closeBracket > 0 && closeBracket < line.length() - 1) {
            return line.substring(closeBracket + 1).trim();
        }
        return null;
    }
}
