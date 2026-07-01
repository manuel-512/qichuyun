package com.ruoyi.web.controller.system;

import java.util.List;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.system.domain.LegalHolidayConfig;
import com.ruoyi.system.domain.LegalHolidayMonthlyQuota;
import com.ruoyi.system.service.ILegalHolidayConfigService;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.core.page.TableDataInfo;

/**
 * 法定节假日Controller
 * 
 * @author ruoyi
 * @date 2026-02-19
 */
@RestController
@RequestMapping("/system/holiday")
public class LegalHolidayConfigController extends BaseController
{
    @Autowired
    private ILegalHolidayConfigService legalHolidayConfigService;

    /**
     * 查询法定节假日列表
     */
    @PreAuthorize("@ss.hasPermi('system:holiday:list')")
    @GetMapping("/list")
    public TableDataInfo list(LegalHolidayConfig legalHolidayConfig)
    {
        startPage();
        List<LegalHolidayConfig> list = legalHolidayConfigService.selectLegalHolidayConfigList(legalHolidayConfig);
        return getDataTable(list);
    }

    /**
     * 导出法定节假日列表
     */
    @PreAuthorize("@ss.hasPermi('system:holiday:export')")
    @Log(title = "法定节假日", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, LegalHolidayConfig legalHolidayConfig)
    {
        List<LegalHolidayConfig> list = legalHolidayConfigService.selectLegalHolidayConfigList(legalHolidayConfig);
        ExcelUtil<LegalHolidayConfig> util = new ExcelUtil<LegalHolidayConfig>(LegalHolidayConfig.class);
        util.exportExcel(response, list, "法定节假日数据");
    }

    /**
     * 获取法定节假日详细信息
     */
    @PreAuthorize("@ss.hasPermi('system:holiday:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id)
    {
        return success(legalHolidayConfigService.selectLegalHolidayConfigById(id));
    }

    /**
     * 新增法定节假日
     */
    @PreAuthorize("@ss.hasPermi('system:holiday:add')")
    @Log(title = "法定节假日", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody LegalHolidayConfig legalHolidayConfig)
    {
        return toAjax(legalHolidayConfigService.insertLegalHolidayConfig(legalHolidayConfig));
    }

    /**
     * 修改法定节假日
     */
    @PreAuthorize("@ss.hasPermi('system:holiday:edit')")
    @Log(title = "法定节假日", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody LegalHolidayConfig legalHolidayConfig)
    {
        return toAjax(legalHolidayConfigService.updateLegalHolidayConfig(legalHolidayConfig));
    }

    /**
     * 删除法定节假日
     */
    @PreAuthorize("@ss.hasPermi('system:holiday:remove')")
    @Log(title = "法定节假日", businessType = BusinessType.DELETE)
	@DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        return toAjax(legalHolidayConfigService.deleteLegalHolidayConfigByIds(ids));
    }

    /**
     * 从天行API同步节假日
     */
    @PreAuthorize("@ss.hasPermi('system:holiday:sync')")
    @Log(title = "同步节假日", businessType = BusinessType.OTHER)
    @PostMapping("/sync/{year}")
    public AjaxResult syncFromApi(@PathVariable int year)
    {
        int count = legalHolidayConfigService.syncHolidaysFromApi(year);
        return success("同步完成，共同步" + count + "条节假日数据");
    }

    /**
     * 从YAML配置加载节假日
     */
    @PreAuthorize("@ss.hasPermi('system:holiday:sync')")
    @Log(title = "加载节假日", businessType = BusinessType.OTHER)
    @PostMapping("/load/{year}")
    public AjaxResult loadFromYaml(@PathVariable int year)
    {
        int count = legalHolidayConfigService.loadHolidaysFromYaml(year);
        return success("加载完成，共加载" + count + "条节假日数据");
    }

    /**
     * 获取公司月度法定节假日额度
     */
    @PreAuthorize("@ss.hasPermi('system:holiday:list')")
    @GetMapping("/monthQuota/{year}")
    public AjaxResult monthQuota(@PathVariable int year)
    {
        return success(legalHolidayConfigService.selectMonthlyQuotaByYear(year));
    }

    /**
     * 修改公司月度法定节假日额度
     */
    @PreAuthorize("@ss.hasPermi('system:holiday:edit')")
    @Log(title = "公司节假日额度", businessType = BusinessType.UPDATE)
    @PutMapping("/monthQuota")
    public AjaxResult updateMonthQuota(@RequestBody LegalHolidayMonthlyQuota quota)
    {
        return toAjax(legalHolidayConfigService.updateMonthlyQuota(quota));
    }

    /**
     * 重置自增ID
     */
    @PreAuthorize("@ss.hasPermi('system:holiday:remove')")
    @Log(title = "重置ID", businessType = BusinessType.OTHER)
    @PostMapping("/resetId")
    public AjaxResult resetId()
    {
        legalHolidayConfigService.resetAutoIncrement();
        return success("ID已重置");
    }
}
