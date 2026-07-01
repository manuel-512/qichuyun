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
import com.ruoyi.system.domain.CompanyLocation;
import com.ruoyi.system.service.ICompanyLocationService;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.core.page.TableDataInfo;

/**
 * 公司位置Controller
 * 
 * @author 伊甸
 * @date 2026-02-19
 */
@RestController
@RequestMapping("/system/location")
public class CompanyLocationController extends BaseController
{
    @Autowired
    private ICompanyLocationService companyLocationService;

    /**
     * 查询公司位置列表
     */
    @PreAuthorize("@ss.hasPermi('system:location:list')")
    @GetMapping("/list")
    public TableDataInfo list(CompanyLocation companyLocation)
    {
        startPage();
        List<CompanyLocation> list = companyLocationService.selectCompanyLocationList(companyLocation);
        return getDataTable(list);
    }

    /**
     * 获取启用的公司位置（用于打卡，无需权限）
     */
    @GetMapping("/getActive")
    public AjaxResult getActiveLocation()
    {
        CompanyLocation query = new CompanyLocation();
        query.setIsActive(1);
        List<CompanyLocation> list = companyLocationService.selectCompanyLocationList(query);
        return success(list.isEmpty() ? null : list.get(0));
    }

    /**
     * 导出公司位置列表
     */
    @PreAuthorize("@ss.hasPermi('system:location:export')")
    @Log(title = "公司位置", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, CompanyLocation companyLocation)
    {
        List<CompanyLocation> list = companyLocationService.selectCompanyLocationList(companyLocation);
        ExcelUtil<CompanyLocation> util = new ExcelUtil<CompanyLocation>(CompanyLocation.class);
        util.exportExcel(response, list, "公司位置数据");
    }

    /**
     * 获取公司位置详细信息
     */
    @PreAuthorize("@ss.hasPermi('system:location:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id)
    {
        return success(companyLocationService.selectCompanyLocationById(id));
    }

    /**
     * 新增公司位置
     */
    @PreAuthorize("@ss.hasPermi('system:location:add')")
    @Log(title = "公司位置", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody CompanyLocation companyLocation)
    {
        return toAjax(companyLocationService.insertCompanyLocation(companyLocation));
    }

    /**
     * 修改公司位置
     */
    @PreAuthorize("@ss.hasPermi('system:location:edit')")
    @Log(title = "公司位置", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody CompanyLocation companyLocation)
    {
        return toAjax(companyLocationService.updateCompanyLocation(companyLocation));
    }

    /**
     * 删除公司位置
     */
    @PreAuthorize("@ss.hasPermi('system:location:remove')")
    @Log(title = "公司位置", businessType = BusinessType.DELETE)
	@DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        return toAjax(companyLocationService.deleteCompanyLocationByIds(ids));
    }
}
