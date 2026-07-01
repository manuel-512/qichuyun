package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.AudioAnalysisRecord;

/**
 * 录音AI分析Mapper接口
 */
public interface AudioAnalysisMapper {

    public AudioAnalysisRecord selectAudioAnalysisRecordById(Long id);

    public AudioAnalysisRecord selectAudioAnalysisRecordByFollowId(Long followId);

    public List<AudioAnalysisRecord> selectAudioAnalysisRecordList(AudioAnalysisRecord audioAnalysisRecord);

    public int insertAudioAnalysisRecord(AudioAnalysisRecord audioAnalysisRecord);

    public int updateAudioAnalysisRecord(AudioAnalysisRecord audioAnalysisRecord);

    public int deleteAudioAnalysisRecordById(Long id);
}
