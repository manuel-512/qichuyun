package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.system.domain.AudioAnalysisRecord;
import org.springframework.web.multipart.MultipartFile;

/**
 * 录音AI分析Service接口
 */
public interface IAudioAnalysisService {

    public AudioAnalysisRecord selectAudioAnalysisRecordById(Long id);

    public List<AudioAnalysisRecord> selectAudioAnalysisRecordList(AudioAnalysisRecord audioAnalysisRecord);

    public AudioAnalysisRecord uploadAndAnalyze(MultipartFile file, Long customerId) throws Exception;

    public AudioAnalysisRecord uploadAndAnalyze(MultipartFile file, Long customerId, String asrLanguage) throws Exception;

    public int deleteAudioAnalysisRecordById(Long id);

    /**
     * 更新录音内容并触发AI分析
     * @param id 录音分析记录ID
     * @param content 通话内容（用于AI分析）
     * @return 更新后的记录
     */
    public AudioAnalysisRecord updateContentAndAnalyze(Long id, String content);

    /**
     * 同步通话记录到跟进记录
     * @param id 录音分析记录ID
     * @return 生成的跟进记录ID
     */
    public Long syncToFollowRecord(Long id) throws Exception;
}
