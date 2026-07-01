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
import com.ruoyi.system.domain.CustomerFolder;
import com.ruoyi.system.service.ICustomerFolderService;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.core.page.TableDataInfo;

/**
 * 客户档案文件夹Controller
 * 
 * @author 伊甸
 * @date 2026-02-20
 */
@RestController
@RequestMapping("/system/folder")
public class CustomerFolderController extends BaseController
{
    @Autowired
    private ICustomerFolderService customerFolderService;

    /**
     * 查询客户档案文件夹列表
     */
    @PreAuthorize("@ss.hasPermi('system:folder:list')")
    @GetMapping("/list")
    public TableDataInfo list(CustomerFolder customerFolder)
    {
        startPage();
        List<CustomerFolder> list = customerFolderService.selectCustomerFolderList(customerFolder);
        return getDataTable(list);
    }

    /**
     * 导出客户档案文件夹列表
     */
    @PreAuthorize("@ss.hasPermi('system:folder:export')")
    @Log(title = "客户档案文件夹", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, CustomerFolder customerFolder)
    {
        List<CustomerFolder> list = customerFolderService.selectCustomerFolderList(customerFolder);
        ExcelUtil<CustomerFolder> util = new ExcelUtil<CustomerFolder>(CustomerFolder.class);
        util.exportExcel(response, list, "客户档案文件夹数据");
    }

    /**
     * 获取客户档案文件夹详细信息
     */
    @PreAuthorize("@ss.hasPermi('system:folder:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id)
    {
        return success(customerFolderService.selectCustomerFolderById(id));
    }

    /**
     * 新增客户档案文件夹
     */
    @PreAuthorize("@ss.hasPermi('system:folder:add')")
    @Log(title = "客户档案文件夹", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody CustomerFolder customerFolder)
    {
        return toAjax(customerFolderService.insertCustomerFolder(customerFolder));
    }

    /**
     * 修改客户档案文件夹
     */
    @PreAuthorize("@ss.hasPermi('system:folder:edit')")
    @Log(title = "客户档案文件夹", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody CustomerFolder customerFolder)
    {
        return toAjax(customerFolderService.updateCustomerFolder(customerFolder));
    }

    /**
     * 删除客户档案文件夹
     */
    @PreAuthorize("@ss.hasPermi('system:folder:remove')")
    @Log(title = "客户档案文件夹", businessType = BusinessType.DELETE)
	@DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        return toAjax(customerFolderService.deleteCustomerFolderByIds(ids));
    }
}
