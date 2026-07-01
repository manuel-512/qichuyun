package com.ruoyi.web.service;

import com.ruoyi.web.domain.CallRecord;
import com.ruoyi.web.mapper.CallRecordMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class CallRecordService {

    @Autowired
    private CallRecordMapper callRecordMapper;

    public List<CallRecord> selectCallRecordList(CallRecord callRecord) {
        return callRecordMapper.selectCallRecordList(callRecord);
    }

    public CallRecord selectCallRecordById(Long id) {
        return callRecordMapper.selectCallRecordById(id);
    }

    public int insertCallRecord(CallRecord callRecord) {
        return callRecordMapper.insertCallRecord(callRecord);
    }

    public int updateCallRecord(CallRecord callRecord) {
        return callRecordMapper.updateCallRecord(callRecord);
    }

    public int deleteCallRecordById(Long id) {
        return callRecordMapper.deleteCallRecordById(id);
    }
}
