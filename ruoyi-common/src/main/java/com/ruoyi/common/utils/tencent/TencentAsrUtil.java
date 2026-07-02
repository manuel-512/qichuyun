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

    @Value("${tencent.asr.region:ap-guangzhou}")
    private String region;

    @Value("${tencent.asr.endpoint:asr.tencentcloudapi.com}")
    private String endpoint;

    @Value("${tencent.asr.engine-model-type:16k_zh}")
    private String defaultEngineModelType;

    @Value("${tencent.asr.models.mandarin:16k_zh}")
    private String mandarinEngineModelType;

    @Value("${tencent.asr.models.dialect:16k_zh_dialect}")
    private String dialectEngineModelType;

    @Value("${tencent.asr.models.cantonese:16k_ca}")
    private String cantoneseEngineModelType;

    @Value("${tencent.asr.models.english:16k_en}")
    private String englishEngineModelType;

    @Value("${tencent.asr.channel-num:1}")
    private Long channelNum;

    @Value("${tencent.asr.res-text-format:0}")
    private Long resTextFormat;

    @Value("${tencent.asr.source-type:0}")
    private Long sourceType;

    @Value("${tencent.asr.speaker-diarization:true}")
    private Boolean speakerDiarization;

    @Value("${tencent.asr.speaker-number:2}")
    private Long speakerNumber;

    @Value("${tencent.asr.polling-interval-ms:2000}")
    private Long pollingIntervalMs;

    @Value("${tencent.asr.max-polling-count:60}")
    private Integer maxPollingCount;

    public String recognizeSpeech(String audioUrl) throws Exception {
        return recognizeSpeech(audioUrl, null);
    }

    public String recognizeSpeech(String audioUrl, String asrLanguage) throws Exception {
        String engineModelType = resolveEngineModelType(asrLanguage);
        Credential cred = new Credential(secretId, secretKey);
        HttpProfile httpProfile = new HttpProfile();
        httpProfile.setEndpoint(endpoint);

        ClientProfile clientProfile = new ClientProfile();
        clientProfile.setHttpProfile(httpProfile);

        AsrClient client = new AsrClient(cred, region, clientProfile);

        CreateRecTaskRequest req = new CreateRecTaskRequest();
        req.setEngineModelType(engineModelType);
        req.setChannelNum(channelNum);
        req.setResTextFormat(resTextFormat);
        req.setSourceType(sourceType);
        req.setUrl(audioUrl);

        if (Boolean.TRUE.equals(speakerDiarization)) {
            req.setSpeakerDiarization(1L);
            req.setSpeakerNumber(speakerNumber);
        }

        CreateRecTaskResponse resp = client.CreateRecTask(req);
        Long taskId = resp.getData().getTaskId();

        System.out.println("【ASR】任务已创建，TaskId: " + taskId + "，engineModelType: " + engineModelType);

        // 轮询获取结果
        for (int i = 0; i < maxPollingCount; i++) {
            Thread.sleep(pollingIntervalMs);

            DescribeTaskStatusRequest statusReq = new DescribeTaskStatusRequest();
            statusReq.setTaskId(taskId);
            DescribeTaskStatusResponse statusResp = client.DescribeTaskStatus(statusReq);

            Long status = statusResp.getData().getStatus();
            if (status == 2L) {
                String result = statusResp.getData().getResult();

                System.out.println("【ASR】识别完成");
                System.out.println("【ASR】原始Result: " + preview(result));

                // 格式化转录文本
                String formattedText = formatTranscriptWithSpeakers(result);
                System.out.println("【ASR】格式化后: " + preview(formattedText));

                return formattedText;
            } else if (status == 3L) {
                throw new Exception("识别失败: " + statusResp.getData().getErrorMsg());
            }
        }

        throw new Exception("识别超时");
    }

    private String resolveEngineModelType(String asrLanguage) {
        String language = asrLanguage == null ? "" : asrLanguage.trim();
        if (language.isEmpty() || "auto".equalsIgnoreCase(language) || "default".equalsIgnoreCase(language)) {
            return defaultEngineModelType;
        }
        if ("mandarin".equalsIgnoreCase(language) || "zh".equalsIgnoreCase(language)
                || "putonghua".equalsIgnoreCase(language) || "普通话".equals(language)) {
            return mandarinEngineModelType;
        }
        if ("dialect".equalsIgnoreCase(language) || "fangyan".equalsIgnoreCase(language) || "方言".equals(language)) {
            return dialectEngineModelType;
        }
        if ("cantonese".equalsIgnoreCase(language) || "yue".equalsIgnoreCase(language)
                || "粤语".equals(language) || "广东话".equals(language)) {
            return cantoneseEngineModelType;
        }
        if ("english".equalsIgnoreCase(language) || "en".equalsIgnoreCase(language) || "英语".equals(language)) {
            return englishEngineModelType;
        }
        if (language.matches("[A-Za-z0-9_-]{3,64}")) {
            return language;
        }
        return defaultEngineModelType;
    }

    private String preview(String text) {
        if (text == null) {
            return "";
        }
        return text.substring(0, Math.min(200, text.length()));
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
