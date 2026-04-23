package com.ruoyi.web.controller.publicity;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.system.domain.publicity.IntelligentLead;
import com.ruoyi.system.service.IIntelligentLeadService;
import com.ruoyi.system.service.IDouyinCommentService;

@RestController
@RequestMapping("/publicity/douyin/lead")
public class IntelligentLeadController extends BaseController {

    @Autowired
    private IIntelligentLeadService leadService;
    
    @Autowired
    private IDouyinCommentService commentService;

    @PreAuthorize("@ss.hasPermi('publicity:douyin:lead:list')")
    @GetMapping("/list")
    public TableDataInfo list(IntelligentLead query) {
        startPage();
        List<IntelligentLead> list = leadService.selectIntelligentLeadList(query);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('publicity:douyin:lead:query')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id) {
        return AjaxResult.success(leadService.selectIntelligentLeadById(id));
    }

    @PreAuthorize("@ss.hasPermi('publicity:douyin:lead:assign')")
    @PutMapping("/assign")
    public AjaxResult assign(@RequestBody IntelligentLead lead) {
        lead.setAssignTo(lead.getAssignTo());
        lead.setAssignTime(new java.util.Date());
        lead.setUpdateBy(SecurityUtils.getUsername());
        return toAjax(leadService.updateIntelligentLead(lead));
    }

    @PreAuthorize("@ss.hasPermi('publicity:douyin:lead:remove')")
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids) {
        return toAjax(leadService.deleteIntelligentLeadByIds(ids));
    }

    @PreAuthorize("@ss.hasPermi('publicity:douyin:lead:update')")
    @PutMapping
    public AjaxResult edit(@RequestBody IntelligentLead lead) {
        lead.setUpdateBy(SecurityUtils.getUsername());
        return toAjax(leadService.updateIntelligentLead(lead));
    }

    @PreAuthorize("@ss.hasPermi('publicity:douyin:lead:list')")
    @GetMapping("/statistics")
    public AjaxResult statistics() {
        int pending = leadService.countByStatus("pending");
        int processing = leadService.countByStatus("processing");
        int converted = leadService.countByStatus("converted");
        int total = pending + processing + converted;
        return AjaxResult.success().put("pending", pending)
            .put("processing", processing).put("converted", converted).put("total", total);
    }

    @PreAuthorize("@ss.hasPermi('publicity:douyin:lead:follow')")
    @PostMapping("/follow")
    public AjaxResult addFollow(@RequestBody com.ruoyi.system.domain.publicity.IntelligentLeadFollow follow) {
        follow.setFollowUser(SecurityUtils.getUsername());
        return toAjax(leadService.addFollowRecord(follow));
    }

    @PreAuthorize("@ss.hasPermi('publicity:douyin:lead:query')")
    @GetMapping("/follow/{leadId}")
    public AjaxResult getFollows(@PathVariable Long leadId) {
        return AjaxResult.success(leadService.getFollowRecords(leadId));
    }
    
    @PreAuthorize("@ss.hasPermi('publicity:douyin:lead:analyze')")
    @PostMapping("/analyze")
    public AjaxResult analyze() {
        int count = leadService.analyzeAndGenerateLeads();
        return AjaxResult.success(count);
    }
}
