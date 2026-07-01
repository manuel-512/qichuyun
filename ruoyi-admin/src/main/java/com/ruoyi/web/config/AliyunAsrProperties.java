package com.ruoyi.web.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 阿里云智能语音配置
 */
@Component
@ConfigurationProperties(prefix = "aliyun.asr")
public class AliyunAsrProperties {

    /** AccessKey ID */
    private String accessKeyId;

    /** AccessKey Secret */
    private String accessKeySecret;

    /** AppKey */
    private String appKey;

    /** 是否启用双通道识别 */
    private Boolean enableDualChannel;

    /** 采样率 */
    private Integer sampleRate;

    /** 音频格式 */
    private String format;

    public String getAccessKeyId() {
        return accessKeyId;
    }

    public void setAccessKeyId(String accessKeyId) {
        this.accessKeyId = accessKeyId;
    }

    public String getAccessKeySecret() {
        return accessKeySecret;
    }

    public void setAccessKeySecret(String accessKeySecret) {
        this.accessKeySecret = accessKeySecret;
    }

    public String getAppKey() {
        return appKey;
    }

    public void setAppKey(String appKey) {
        this.appKey = appKey;
    }

    public Boolean getEnableDualChannel() {
        return enableDualChannel;
    }

    public void setEnableDualChannel(Boolean enableDualChannel) {
        this.enableDualChannel = enableDualChannel;
    }

    public Integer getSampleRate() {
        return sampleRate;
    }

    public void setSampleRate(Integer sampleRate) {
        this.sampleRate = sampleRate;
    }

    public String getFormat() {
        return format;
    }

    public void setFormat(String format) {
        this.format = format;
    }
}
