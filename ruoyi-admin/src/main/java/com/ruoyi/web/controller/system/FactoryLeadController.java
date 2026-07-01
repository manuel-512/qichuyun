package com.ruoyi.web.controller.system;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.system.domain.FactoryLead;
import com.ruoyi.system.domain.FactoryLeadProfile;
import com.ruoyi.system.domain.FactoryLeadTask;
import com.ruoyi.system.domain.dto.FactoryLeadProfileParseRequest;
import com.ruoyi.system.domain.dto.FactoryLeadScanRequest;
import com.ruoyi.system.service.IFactoryLeadService;

/**
 * AI厂房获客Controller
 */
@RestController
@RequestMapping("/system/factory-leads")
public class FactoryLeadController extends BaseController
{
    @Autowired
    private IFactoryLeadService factoryLeadService;

    @PreAuthorize("@ss.hasPermi('system:factoryLead:list') or @ss.hasPermi('system:customer:list')")
    @GetMapping("/tasks")
    public TableDataInfo tasks(FactoryLeadTask task)
    {
        startPage();
        List<FactoryLeadTask> list = factoryLeadService.selectTaskList(task);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('system:factoryLead:list') or @ss.hasPermi('system:customer:list')")
    @GetMapping("/task/{id}")
    public AjaxResult task(@PathVariable Long id)
    {
        return success(factoryLeadService.selectTaskById(id));
    }

    @PreAuthorize("@ss.hasPermi('system:factoryLead:list') or @ss.hasPermi('system:customer:list')")
    @GetMapping("/list")
    public TableDataInfo list(FactoryLead lead)
    {
        startPage();
        List<FactoryLead> list = factoryLeadService.selectLeadList(lead);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('system:factoryLead:scan') or @ss.hasPermi('system:customer:list')")
    @Log(title = "AI厂房获客筛选", businessType = BusinessType.INSERT)
    @PostMapping("/scan")
    public AjaxResult scan(@RequestBody FactoryLeadScanRequest request)
    {
        return success(factoryLeadService.scan(request, getUserId(), getUsername()));
    }

    @PreAuthorize("@ss.hasPermi('system:factoryLead:query') or @ss.hasPermi('system:customer:query')")
    @Log(title = "AI厂房线索分析", businessType = BusinessType.UPDATE)
    @PostMapping("/analyze/{id}")
    public AjaxResult analyze(@PathVariable Long id)
    {
        return success(factoryLeadService.analyzeLead(id));
    }

    @PreAuthorize("@ss.hasPermi('system:factoryLead:edit') or @ss.hasPermi('system:customer:edit')")
    @Log(title = "AI厂房线索跟进", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult update(@RequestBody FactoryLead lead)
    {
        return toAjax(factoryLeadService.updateLead(lead));
    }

    @PreAuthorize("@ss.hasPermi('system:factoryLead:query') or @ss.hasPermi('system:customer:query')")
    @GetMapping("/address-tips")
    public AjaxResult addressTips(@RequestParam String keyword)
    {
        return success(factoryLeadService.searchAddressTips(keyword));
    }

    @PreAuthorize("@ss.hasPermi('system:factoryLead:query') or @ss.hasPermi('system:customer:query')")
    @GetMapping("/profile/{leadId}")
    public AjaxResult profile(@PathVariable Long leadId)
    {
        return success(factoryLeadService.selectProfileByLeadId(leadId));
    }

    @PreAuthorize("@ss.hasPermi('system:factoryLead:edit') or @ss.hasPermi('system:customer:edit')")
    @Log(title = "AI厂房企业画像解析", businessType = BusinessType.UPDATE)
    @PostMapping("/profile/parse")
    public AjaxResult parseProfile(@RequestBody FactoryLeadProfileParseRequest request)
    {
        return success(factoryLeadService.parseProfile(request));
    }

    @PreAuthorize("@ss.hasPermi('system:factoryLead:edit') or @ss.hasPermi('system:customer:edit')")
    @Log(title = "AI厂房企业画像保存", businessType = BusinessType.UPDATE)
    @PutMapping("/profile")
    public AjaxResult saveProfile(@RequestBody FactoryLeadProfile profile)
    {
        return success(factoryLeadService.saveProfile(profile));
    }
}
