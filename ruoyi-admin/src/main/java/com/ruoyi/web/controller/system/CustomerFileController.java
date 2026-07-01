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
import com.ruoyi.system.domain.CustomerFile;
import com.ruoyi.system.service.ICustomerFileService;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.core.page.TableDataInfo;

/**
 * 客户档案文件Controller
 *
 * @author 伊甸
 * @date 2026-02-20
 */
@RestController
@RequestMapping("/system/file")
public class CustomerFileController extends BaseController
{
    @Autowired
    private ICustomerFileService customerFileService;

    /**
     * 查询客户档案文件列表
     */
    @PreAuthorize("@ss.hasPermi('system:file:list')")
    @GetMapping("/list")
    public TableDataInfo list(CustomerFile customerFile)
    {
        startPage();
        List<CustomerFile> list = customerFileService.selectCustomerFileList(customerFile);
        return getDataTable(list);
    }

    /**
     * 导出客户档案文件列表
     */
    @PreAuthorize("@ss.hasPermi('system:file:export')")
    @Log(title = "客户档案文件", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, CustomerFile customerFile)
    {
        List<CustomerFile> list = customerFileService.selectCustomerFileList(customerFile);
        ExcelUtil<CustomerFile> util = new ExcelUtil<CustomerFile>(CustomerFile.class);
        util.exportExcel(response, list, "客户档案文件数据");
    }

    /**
     * 获取客户档案文件详细信息
     */
    @PreAuthorize("@ss.hasPermi('system:file:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id)
    {
        return success(customerFileService.selectCustomerFileById(id));
    }

    /**
     * 新增客户档案文件
     */
    @PreAuthorize("@ss.hasPermi('system:file:add')")
    @Log(title = "客户档案文件", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody CustomerFile customerFile)
    {
        return toAjax(customerFileService.insertCustomerFile(customerFile));
    }

    /**
     * 修改客户档案文件
     */
    @PreAuthorize("@ss.hasPermi('system:file:edit')")
    @Log(title = "客户档案文件", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody CustomerFile customerFile)
    {
        return toAjax(customerFileService.updateCustomerFile(customerFile));
    }

    /**
     * 删除客户档案文件
     */
    @PreAuthorize("@ss.hasPermi('system:file:remove')")
    @Log(title = "客户档案文件", businessType = BusinessType.DELETE)
	@DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        return toAjax(customerFileService.deleteCustomerFileByIds(ids));
    }
}
