package com.ruoyi.web.controller.system;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.system.domain.AudioAnalysisRecord;
import com.ruoyi.system.service.IAudioAnalysisService;
import com.ruoyi.system.service.helper.CustomerVisibilityHelper;

/**
 * 录音AI分析Controller
 */
@RestController
@RequestMapping("/system/audioAnalysis")
public class AudioAnalysisController extends BaseController {

    @Autowired
    private IAudioAnalysisService audioAnalysisService;

    @Autowired
    private CustomerVisibilityHelper customerVisibilityHelper;

    /** 列表：与客户详情「通话记录」一致，具备客户查/改或录音列表权限均可拉取；非全局角色须指定且仅能查询本人可见客户 */
    @PreAuthorize("@ss.hasAnyPermi('system:audioAnalysis:list,system:customer:query,system:customer:edit')")
    @GetMapping("/list")
    public TableDataInfo list(AudioAnalysisRecord audioAnalysisRecord) {
        Long cid = audioAnalysisRecord.getCustomerId();
        if (!customerVisibilityHelper.hasGlobalCustomerDataScope()) {
            if (cid == null || !customerVisibilityHelper.canAccessCustomerId(cid)) {
                return getDataTable(Collections.emptyList());
            }
        }
        startPage();
        List<AudioAnalysisRecord> list = audioAnalysisService.selectAudioAnalysisRecordList(audioAnalysisRecord);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('system:audioAnalysis:query')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id) {
        return success(audioAnalysisService.selectAudioAnalysisRecordById(id));
    }

    /**
     * 录音上传：与前台权限矩阵一致——除单独的「通话录音新增」权限外，
     * 具备客户查询/编辑的招商等角色也可上传，具体能否落到某客户由 CustomerVisibilityHelper 校验。
     */
    @PreAuthorize("@ss.hasAnyPermi('system:audioAnalysis:add,system:customer:edit,system:customer:query')")
    @PostMapping("/upload")
    public AjaxResult upload(@RequestParam("file") MultipartFile file,
                            @RequestParam(value = "customerId", required = false) Long customerId,
                            @RequestParam(value = "asrLanguage", required = false) String asrLanguage) {
        try {
            AudioAnalysisRecord record = audioAnalysisService.uploadAndAnalyze(file, customerId, asrLanguage);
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

    /**
     * 更新通话内容并触发AI分析
     */
    @PreAuthorize("@ss.hasAnyPermi('system:audioAnalysis:add,system:customer:edit')")
    @PutMapping("/content/{id}")
    public AjaxResult updateContent(@PathVariable Long id, @RequestBody Map<String, String> body) {
        String content = body != null ? body.get("content") : null;
        try {
            AudioAnalysisRecord record = audioAnalysisService.updateContentAndAnalyze(id, content);
            return success(record);
        } catch (Exception e) {
            return error("处理失败: " + e.getMessage());
        }
    }

    /**
     * 同步通话记录到跟进记录
     */
    @PreAuthorize("@ss.hasAnyPermi('system:audioAnalysis:add,system:customer:edit')")
    @PostMapping("/syncToFollow/{id}")
    public AjaxResult syncToFollow(@PathVariable Long id) {
        try {
            Long followId = audioAnalysisService.syncToFollowRecord(id);
            return success(followId);
        } catch (Exception e) {
            return error("同步失败：" + e.getMessage());
        }
    }
}
