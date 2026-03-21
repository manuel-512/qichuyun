package com.ruoyi.system.service.impl;

import java.io.*;
import java.net.URL;
import java.nio.file.Files;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.aliyun.AliOssUtil;
import com.ruoyi.common.utils.tencent.TencentAsrUtil;
import com.ruoyi.common.utils.aliyun.AliAiUtil;
import com.ruoyi.common.utils.tencent.TencentCosUtil;
import com.ruoyi.system.mapper.AudioAnalysisMapper;
import com.ruoyi.system.domain.AudioAnalysisRecord;
import com.ruoyi.system.service.IAudioAnalysisService;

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
        AudioAnalysisRecord record = new AudioAnalysisRecord();
        record.setUserId(SecurityUtils.getUserId());
        record.setUserName(SecurityUtils.getUsername());
        record.setCustomerId(customerId);

        // 1. 上传到OSS
        String fileUrl = aliOssUtil.uploadFile(file.getOriginalFilename(), file.getInputStream());
        record.setFileUrl(fileUrl);

        // 2. 保存初始记录
        audioAnalysisMapper.insertAudioAnalysisRecord(record);

        // 3. 异步处理语音识别和AI分析
        processAsync(record.getId(), fileUrl);

        return record;
    }

    private void processAsync(Long recordId, String fileUrl) {
        new Thread(() -> {
            String convertedUrl = null;
            try {
                System.out.println("开始处理录音，recordId: " + recordId + ", fileUrl: " + fileUrl);

                // 转换音频格式
                convertedUrl = convertAudioToPcm(fileUrl);
                System.out.println("音频转换完成: " + convertedUrl);

                // 语音识别
                System.out.println("开始语音识别...");
                String transcript = tencentAsrUtil.recognizeSpeech(convertedUrl);
                System.out.println("语音识别完成，文本长度: " + (transcript != null ? transcript.length() : 0));

                // 生成摘要
                System.out.println("开始生成摘要...");
                String summary = aliAiUtil.summarizeText(transcript);
                System.out.println("摘要生成完成");

                // AI分析
                System.out.println("开始AI分析...");
                String analysis = aliAiUtil.analyzeCallContent(transcript);
                System.out.println("AI分析完成");

                // 更新记录
                AudioAnalysisRecord update = new AudioAnalysisRecord();
                update.setId(recordId);
                update.setTranscriptText(transcript);
                update.setSummary(summary);
                update.setAiAnalysis(analysis);
                audioAnalysisMapper.updateAudioAnalysisRecord(update);
                System.out.println("数据库更新完成");
            } catch (Exception e) {
                System.err.println("处理录音失败，recordId: " + recordId);
                e.printStackTrace();

                // 更新记录标记失败
                try {
                    AudioAnalysisRecord update = new AudioAnalysisRecord();
                    update.setId(recordId);
                    update.setTranscriptText("识别失败: " + e.getMessage());
                    audioAnalysisMapper.updateAudioAnalysisRecord(update);
                } catch (Exception ex) {
                    ex.printStackTrace();
                }
            }
        }).start();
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
}
