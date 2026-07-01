package com.ruoyi.web.mapper;

import com.ruoyi.web.domain.CallRecord;
import org.apache.ibatis.annotations.Mapper;
import java.util.List;

@Mapper
public interface CallRecordMapper {

    List<CallRecord> selectCallRecordList(CallRecord callRecord);

    CallRecord selectCallRecordById(Long id);

    int insertCallRecord(CallRecord callRecord);

    int updateCallRecord(CallRecord callRecord);

    int deleteCallRecordById(Long id);
}
