package com.ruoyi.web.controller.system;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.system.domain.AudioAnalysisRecord;
import com.ruoyi.system.service.IAudioAnalysisService;

/**
 * 录音AI分析Controller
 */
@RestController
@RequestMapping("/system/audioAnalysis")
public class AudioAnalysisController extends BaseController {

    @Autowired
    private IAudioAnalysisService audioAnalysisService;

    @PreAuthorize("@ss.hasPermi('system:audioAnalysis:list')")
    @GetMapping("/list")
    public TableDataInfo list(AudioAnalysisRecord audioAnalysisRecord) {
        startPage();
        List<AudioAnalysisRecord> list = audioAnalysisService.selectAudioAnalysisRecordList(audioAnalysisRecord);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('system:audioAnalysis:query')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id) {
        return success(audioAnalysisService.selectAudioAnalysisRecordById(id));
    }

    @PreAuthorize("@ss.hasPermi('system:audioAnalysis:add')")
    @PostMapping("/upload")
    public AjaxResult upload(@RequestParam("file") MultipartFile file,
                            @RequestParam(value = "customerId", required = false) Long customerId) {
        try {
            AudioAnalysisRecord record = audioAnalysisService.uploadAndAnalyze(file, customerId);
            return success(record);
        } catch (Exception e) {
            return error("上传失败：" + e.getMessage());
        }
    }

    @PreAuthorize("@ss.hasPermi('system:audioAnalysis:remove')")
    @DeleteMapping("/{id}")
    public AjaxResult remove(@PathVariable Long id) {
        return toAjax(audioAnalysisService.deleteAudioAnalysisRecordById(id));
    }
}
