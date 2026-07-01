package com.ruoyi.common.utils.aliyun;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import okhttp3.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.net.URL;
import java.util.Base64;

/**
 * 阿里云语音识别工具类
 */
@Component
public class AliAsrUtil {

    @Value("${aliyun.ai.apiKey}")
    private String apiKey;

    @Autowired
    private AliOssUtil aliOssUtil;

    private static final OkHttpClient httpClient = new OkHttpClient.Builder()
        .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
        .readTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
        .writeTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
        .build();

    /**
     * 语音识别
     */
    public String recognizeSpeech(String fileUrl) throws Exception {
        return recognizeByFileUrl(fileUrl);
    }

    /**
     * 通过文件URL进行识别
     */
    private String recognizeByFileUrl(String fileUrl) throws Exception {
        try {
            System.out.println("使用公开URL识别: " + fileUrl);

            JSONObject input = new JSONObject();
            input.put("file_urls", new String[]{fileUrl});

            JSONObject parameters = new JSONObject();
            parameters.put("result_format", "text");

            JSONObject params = new JSONObject();
            params.put("model", "qwen3-asr-flash-filetrans");
            params.put("input", input);
            params.put("parameters", parameters);

            RequestBody body = RequestBody.create(
                params.toJSONString(),
                MediaType.parse("application/json; charset=utf-8")
            );

            String url = "https://dashscope.aliyuncs.com/api/v1/services/audio/asr/transcription";

            Request request = new Request.Builder()
                .url(url)
                .post(body)
                .addHeader("Content-Type", "application/json")
                .addHeader("Authorization", "Bearer " + apiKey)
                .addHeader("X-DashScope-Async", "enable")
                .build();

            try (Response response = httpClient.newCall(request).execute()) {
                String result = response.body().string();
                System.out.println("提交响应: " + result);

                JSONObject resultJson = JSON.parseObject(result);
                if (resultJson.containsKey("output")) {
                    String taskId = resultJson.getJSONObject("output").getString("task_id");
                    return pollResult(taskId);
                } else {
                    throw new Exception("提交失败: " + result);
                }
            }
        } catch (Exception e) {
            System.err.println("语音识别异常: " + e.getMessage());
            e.printStackTrace();
            throw e;
        }
    }

    /**
     * 轮询获取识别结果
     */
    private String pollResult(String taskId) throws Exception {
        String queryUrl = "https://dashscope.aliyuncs.com/api/v1/tasks/" + taskId;

        for (int i = 0; i < 60; i++) {
            Thread.sleep(2000);

            Request request = new Request.Builder()
                .url(queryUrl)
                .get()
                .addHeader("Authorization", "Bearer " + apiKey)
                .build();

            try (Response response = httpClient.newCall(request).execute()) {
                String result = response.body().string();
                System.out.println("第" + (i+1) + "次轮询: " + result);
                JSONObject resultJson = JSON.parseObject(result);

                JSONObject output = resultJson.getJSONObject("output");
                String taskStatus = output.getString("task_status");

                if ("SUCCEEDED".equals(taskStatus)) {
                    System.out.println("识别完成");
                    return output.getString("text");
                } else if ("FAILED".equals(taskStatus)) {
                    throw new Exception("识别失败: " + output.getString("message"));
                }
            }
        }

        throw new Exception("识别超时");
    }
}
