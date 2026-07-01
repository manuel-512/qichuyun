package com.ruoyi.system.service.impl;

import java.io.*;
import java.net.URL;
import java.nio.file.Files;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.common.utils.aliyun.AliOssUtil;
import com.ruoyi.common.utils.tencent.TencentAsrUtil;
import com.ruoyi.common.utils.aliyun.AliAiUtil;
import com.ruoyi.common.utils.tencent.TencentCosUtil;
import com.ruoyi.system.mapper.AudioAnalysisMapper;
import com.ruoyi.system.domain.AudioAnalysisRecord;
import com.ruoyi.system.domain.CustomerFollowAiAnalysis;
import com.ruoyi.system.domain.CustomerFollowRecord;
import com.ruoyi.system.mapper.CustomerFollowRecordMapper;
import com.ruoyi.system.mapper.CustomerFollowAiAnalysisMapper;
import com.ruoyi.system.service.IAudioAnalysisService;
import com.ruoyi.system.service.helper.CustomerVisibilityHelper;
import com.ruoyi.system.utils.FollowAiAnalysisCopyUtils;

/**
 * 录音AI分析Service实现
 */
@Service
public class AudioAnalysisServiceImpl implements IAudioAnalysisService {

    @Autowired
    private AudioAnalysisMapper audioAnalysisMapper;

    @Autowired
    private AliOssUtil aliOssUtil;

    @Autowired
    private TencentCosUtil tencentCosUtil;

    @Autowired
    private TencentAsrUtil tencentAsrUtil;

    @Autowired
    private AliAiUtil aliAiUtil;

    @Autowired
    private CustomerVisibilityHelper customerVisibilityHelper;

    @Autowired
    private CustomerFollowRecordMapper customerFollowRecordMapper;

    @Autowired
    private CustomerFollowAiAnalysisMapper customerFollowAiAnalysisMapper;

    @Value("${server.public-url:http://localhost:8080}")
    private String serverPublicUrl;

    @Override
    public AudioAnalysisRecord selectAudioAnalysisRecordById(Long id) {
        return audioAnalysisMapper.selectAudioAnalysisRecordById(id);
    }

    @Override
    public List<AudioAnalysisRecord> selectAudioAnalysisRecordList(AudioAnalysisRecord audioAnalysisRecord) {
        return audioAnalysisMapper.selectAudioAnalysisRecordList(audioAnalysisRecord);
    }

    @Override
    public AudioAnalysisRecord uploadAndAnalyze(MultipartFile file, Long customerId) throws Exception {
        return uploadAndAnalyze(file, customerId, null);
    }

    @Override
    public AudioAnalysisRecord uploadAndAnalyze(MultipartFile file, Long customerId, String asrLanguage) throws Exception {
        if (customerId == null) {
            throw new ServiceException("请指定所属客户后再上传录音");
        }
        if (!customerVisibilityHelper.canAccessCustomerId(customerId)) {
            throw new ServiceException("没有权限为该客户上传通话录音（仅可为本人可见范围内的客户上传）");
        }

        AudioAnalysisRecord record = new AudioAnalysisRecord();
        record.setUserId(SecurityUtils.getUserId());
        record.setUserName(SecurityUtils.getUsername());
        record.setCustomerId(customerId);
        record.setStatus("pending");
        record.setProgress(0);

        // 1. 上传到OSS
        String fileUrl = aliOssUtil.uploadFile(file.getOriginalFilename(), file.getInputStream());
        record.setFileUrl(fileUrl);

        // 2. 保存初始记录
        audioAnalysisMapper.insertAudioAnalysisRecord(record);

        // 3. 异步处理语音识别和AI分析
        processAsync(record.getId(), fileUrl, asrLanguage);

        return record;
    }

    private void processAsync(Long recordId, String fileUrl, String asrLanguage) {
        new Thread(() -> {
            String convertedUrl = null;
            try {
                System.out.println("开始处理录音，recordId: " + recordId + ", fileUrl: " + fileUrl);

                // 更新状态：转换音频
                updateStatus(recordId, "converting", 20, null);

                // 转换音频格式
                convertedUrl = convertAudioToPcm(fileUrl);
                System.out.println("音频转换完成: " + convertedUrl);

                // 更新状态：语音识别
                updateStatus(recordId, "recognizing", 50, null);

                // 语音识别
                System.out.println("开始语音识别...");
                String transcript = tencentAsrUtil.recognizeSpeech(convertedUrl, asrLanguage);
                System.out.println("语音识别完成，文本长度: " + (transcript != null ? transcript.length() : 0));

                // 更新状态：AI分析
                updateStatus(recordId, "analyzing", 80, null);

                // 生成摘要
                System.out.println("开始生成摘要...");
                String summary = aliAiUtil.summarizeText(transcript);
                System.out.println("摘要生成完成");

                // AI分析
                System.out.println("开始AI分析...");
                String analysis = aliAiUtil.analyzeCallContent(transcript);
                System.out.println("AI分析完成");

                // 更新记录：完成
                AudioAnalysisRecord update = new AudioAnalysisRecord();
                update.setId(recordId);
                update.setTranscriptText(transcript);
                update.setSummary(summary);
                update.setAiAnalysis(analysis);
                update.setStatus("completed");
                update.setProgress(100);
                audioAnalysisMapper.updateAudioAnalysisRecord(update);
                System.out.println("数据库更新完成");
            } catch (Exception e) {
                System.err.println("处理录音失败，recordId: " + recordId);
                e.printStackTrace();

                // 更新记录标记失败
                try {
                    AudioAnalysisRecord update = new AudioAnalysisRecord();
                    update.setId(recordId);
                    update.setStatus("failed");
                    update.setProgress(0);
                    update.setErrorMessage(e.getMessage());
                    update.setTranscriptText("识别失败: " + e.getMessage());
                    audioAnalysisMapper.updateAudioAnalysisRecord(update);
                } catch (Exception ex) {
                    ex.printStackTrace();
                }
            }
        }).start();
    }

    /**
     * 更新处理状态
     */
    private void updateStatus(Long recordId, String status, Integer progress, String errorMessage) {
        try {
            AudioAnalysisRecord update = new AudioAnalysisRecord();
            update.setId(recordId);
            update.setStatus(status);
            update.setProgress(progress);
            update.setErrorMessage(errorMessage);
            audioAnalysisMapper.updateAudioAnalysisRecord(update);
        } catch (Exception e) {
            System.err.println("更新状态失败: " + e.getMessage());
        }
    }

    private String convertAudioToPcm(String fileUrl) throws Exception {
        File tempInput = null;
        File tempOutput = null;
        try {
            // 下载原始文件
            tempInput = File.createTempFile("audio_input_", ".m4a");
            try (InputStream in = new URL(fileUrl).openStream();
                 FileOutputStream out = new FileOutputStream(tempInput)) {
                byte[] buffer = new byte[8192];
                int bytesRead;
                while ((bytesRead = in.read(buffer)) != -1) {
                    out.write(buffer, 0, bytesRead);
                }
            }

            // 转换为WAV
            tempOutput = File.createTempFile("audio_output_", ".wav");
            ProcessBuilder pb = new ProcessBuilder(
                "ffmpeg", "-i", tempInput.getAbsolutePath(),
                "-ar", "16000", "-ac", "1",
                "-y", tempOutput.getAbsolutePath()
            );
            pb.redirectErrorStream(true);
            Process process = pb.start();

            StringBuilder output = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    output.append(line).append("\n");
                }
            }

            int exitCode = process.waitFor();
            if (exitCode != 0) {
                System.err.println("FFmpeg输出: " + output.toString());
                throw new Exception("FFmpeg转换失败，退出码: " + exitCode);
            }

            // 上传转换后的文件到腾讯云COS
            String wavUrl = tencentCosUtil.uploadFile("temp_" + System.currentTimeMillis() + ".wav",
                new FileInputStream(tempOutput));

            // 直接返回COS URL（腾讯云COS没有force-download限制）
            return wavUrl;
        } finally {
            if (tempInput != null) tempInput.delete();
            if (tempOutput != null) tempOutput.delete();
        }
    }

    @Override
    public int deleteAudioAnalysisRecordById(Long id) {
        return audioAnalysisMapper.deleteAudioAnalysisRecordById(id);
    }

    @Override
    public AudioAnalysisRecord updateContentAndAnalyze(Long id, String content) {
        AudioAnalysisRecord record = audioAnalysisMapper.selectAudioAnalysisRecordById(id);
        if (record == null) {
            throw new ServiceException("录音记录不存在");
        }
        if (!customerVisibilityHelper.canAccessCustomerId(record.getCustomerId())) {
            throw new ServiceException("无权限修改该客户的录音记录");
        }
        if (StringUtils.isBlank(content)) {
            throw new ServiceException("通话内容不能为空");
        }

        AudioAnalysisRecord update = new AudioAnalysisRecord();
        update.setId(id);
        update.setSummary(content);
        update.setStatus("completed");
        update.setProgress(100);
        update.setErrorMessage(null);
        try {
            String analysis = aliAiUtil.analyzeCallContent(content);
            update.setAiAnalysis(analysis);
        } catch (Exception e) {
            update.setStatus("failed");
            update.setErrorMessage("AI分析失败: " + e.getMessage());
        }
        audioAnalysisMapper.updateAudioAnalysisRecord(update);

        return audioAnalysisMapper.selectAudioAnalysisRecordById(id);
    }

    @Override
    public Long syncToFollowRecord(Long id) throws Exception {
        AudioAnalysisRecord record = audioAnalysisMapper.selectAudioAnalysisRecordById(id);
        if (record == null) {
            throw new ServiceException("录音记录不存在");
        }
        if (record.getSummary() == null && record.getTranscriptText() == null) {
            throw new ServiceException("录音分析未完成，无法同步");
        }
        if (Boolean.TRUE.equals(record.getSyncedToFollow())) {
            throw new ServiceException("该录音已同步到跟进记录");
        }

        CustomerFollowRecord followRecord = new CustomerFollowRecord();
        followRecord.setCustomerId(record.getCustomerId());
        followRecord.setFollowType(0); // 0=电话
        followRecord.setFollowContent(record.getTranscriptText());
        followRecord.setCustomerSituation(record.getSummary());
        followRecord.setAttachmentUrl(record.getFileUrl());
        followRecord.setFollowBy(record.getUserId());
        followRecord.setFollowerSnapshot(record.getUserName());
        followRecord.setFollowTime(record.getCreateTime());

        customerFollowRecordMapper.insertCustomerFollowRecord(followRecord);

        copyAudioAiAnalysisToFollow(record, followRecord.getId());

        record.setSyncedToFollow(true);
        record.setSyncedFollowId(followRecord.getId());
        audioAnalysisMapper.updateAudioAnalysisRecord(record);

        return followRecord.getId();
    }

    private void copyAudioAiAnalysisToFollow(AudioAnalysisRecord record, Long followId) {
        CustomerFollowAiAnalysis analysis = FollowAiAnalysisCopyUtils.fromAudioAnalysis(followId, record.getAiAnalysis());
        if (analysis == null) {
            return;
        }
        CustomerFollowAiAnalysis existing = customerFollowAiAnalysisMapper.selectByFollowId(followId);
        if (existing != null) {
            customerFollowAiAnalysisMapper.updateByFollowId(analysis);
        } else {
            customerFollowAiAnalysisMapper.insertAnalysis(analysis);
        }
    }
}
