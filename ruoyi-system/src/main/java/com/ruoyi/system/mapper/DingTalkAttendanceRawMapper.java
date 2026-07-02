package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.DingTalkAttendanceRaw;

public interface DingTalkAttendanceRawMapper
{
    DingTalkAttendanceRaw selectById(Long id);

    DingTalkAttendanceRaw selectByRecordKey(String recordKey);

    List<DingTalkAttendanceRaw> selectList(DingTalkAttendanceRaw query);

    int insert(DingTalkAttendanceRaw record);

    int update(DingTalkAttendanceRaw record);

    int upsert(DingTalkAttendanceRaw record);

    int updateInterpretResult(DingTalkAttendanceRaw record);
}
