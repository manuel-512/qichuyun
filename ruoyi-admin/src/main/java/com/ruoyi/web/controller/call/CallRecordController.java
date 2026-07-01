package com.ruoyi.web.controller.call;

import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.web.domain.CallRecord;
import com.ruoyi.web.service.CallRecordService;
import com.ruoyi.web.service.CallAiAnalysisService;
import com.alibaba.fastjson.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import java.util.Date;
import java.util.List;

@RestController
@RequestMapping("/api/call")
public class CallRecordController extends BaseController {

    @Autowired
    private CallRecordService callRecordService;

    @Autowired
    private CallAiAnalysisService aiAnalysisService;

    @GetMapping("/list")
    public TableDataInfo list(CallRecord callRecord) {
        startPage();
        List<CallRecord> list = callRecordService.selectCallRecordList(callRecord);
        return getDataTable(list);
    }

    @PostMapping
    public AjaxResult add(@RequestBody CallRecord callRecord) {
        if (callRecord.getCallDuration() == null || callRecord.getCallDuration() <= 0) {
            return AjaxResult.error("只能记录已接通的通话，通话时长必须大于0秒");
        }
        callRecord.setCallTime(new Date());
        callRecord.setAsrStatus(0);
        callRecordService.insertCallRecord(callRecord);
        return AjaxResult.success(callRecord);
    }

    @PutMapping
    public AjaxResult edit(@RequestBody CallRecord callRecord) {
        callRecordService.updateCallRecord(callRecord);
        return AjaxResult.success();
    }

    @PostMapping("/analyze/{id}")
    public AjaxResult analyze(@PathVariable Long id) {
        CallRecord record = callRecordService.selectCallRecordById(id);
        if (record == null) {
            return AjaxResult.error("通话记录不存在");
        }

        JSONObject analysis = aiAnalysisService.analyzeCall(record.getCallContent());
        record.setAiAnalysis(analysis.toJSONString());
        callRecordService.updateCallRecord(record);

        return AjaxResult.success(analysis);
    }
}
