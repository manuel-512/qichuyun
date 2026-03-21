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

    public int deleteAudioAnalysisRecordById(Long id);
}
