package com.ruoyi.web.controller.system;

import java.util.List;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.system.domain.CustomerInfo;
import com.ruoyi.system.domain.dto.CustomerExportDTO;
import com.ruoyi.system.service.ICustomerInfoService;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.utils.poi.ExcelUtil;

/**
 * 客户信息Controller
 * @author 阿然
 */
@RestController
@RequestMapping("/system/customer")
public class CustomerInfoController extends BaseController {
    @Autowired
    private ICustomerInfoService customerInfoService;

    @PreAuthorize("@ss.hasPermi('system:customer:list')")
    @GetMapping("/list")
    public TableDataInfo list(CustomerInfo customerInfo) {
        startPage();
        List<CustomerInfo> list = customerInfoService.selectCustomerInfoList(customerInfo);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('system:customer:list')")
    @GetMapping("/statistics")
    public AjaxResult statistics() {
        return success(customerInfoService.getCustomerStatistics());
    }

    @PreAuthorize("@ss.hasPermi('system:customer:edit')")
    @Log(title = "认领客户", businessType = BusinessType.UPDATE)
    @PostMapping("/claim/{id}")
    public AjaxResult claimCustomer(@PathVariable Long id) {
        Long userId = getUserId();
        String userName = getUsername();
        return toAjax(customerInfoService.claimCustomer(id, userId, userName));
    }

    @PreAuthorize("@ss.hasPermi('system:customer:edit')")
    @Log(title = "释放客户", businessType = BusinessType.UPDATE)
    @PostMapping("/release/{id}")
    public AjaxResult releaseCustomer(@PathVariable Long id) {
        return toAjax(customerInfoService.releaseCustomerToPool(id));
    }

    @PreAuthorize("@ss.hasPermi('system:customer:edit')")
    @Log(title = "转移客户", businessType = BusinessType.UPDATE)
    @PostMapping("/transfer/{id}")
    public AjaxResult transferCustomer(@PathVariable Long id, @RequestParam Long targetUserId, @RequestParam String targetUserName) {
        return toAjax(customerInfoService.transferCustomer(id, targetUserId, targetUserName));
    }

    @PreAuthorize("@ss.hasRole('admin')")
    @Log(title = "管理员强制分配客户", businessType = BusinessType.UPDATE)
    @PostMapping("/adminAssign/{id}")
    public AjaxResult adminAssignCustomer(@PathVariable Long id, @RequestParam Long targetUserId, @RequestParam String targetUserName) {
        return toAjax(customerInfoService.adminAssignCustomer(id, targetUserId, targetUserName));
    }

    @PreAuthorize("@ss.hasPermi('system:customer:export')")
    @Log(title = "客户信息", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, CustomerInfo customerInfo) {
        List<CustomerExportDTO> list = customerInfoService.selectCustomerExportList(customerInfo);
        ExcelUtil<CustomerExportDTO> util = new ExcelUtil<>(CustomerExportDTO.class);
        util.exportExcel(response, list, "客户信息数据");
    }

    @PreAuthorize("@ss.hasPermi('system:customer:query')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable Long id) {
        return success(customerInfoService.selectCustomerInfoById(id));
    }

    @PreAuthorize("@ss.hasPermi('system:customer:add')")
    @Log(title = "客户信息", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody CustomerInfo customerInfo) {
        customerInfoService.insertCustomerInfo(customerInfo);
        return success(customerInfo.getId());
    }

    @PreAuthorize("@ss.hasPermi('system:customer:edit')")
    @Log(title = "客户信息", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody CustomerInfo customerInfo) {
        return toAjax(customerInfoService.updateCustomerInfo(customerInfo));
    }

    @PreAuthorize("@ss.hasPermi('system:customer:remove')")
    @Log(title = "客户信息", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids) {
        return toAjax(customerInfoService.deleteCustomerInfoByIds(ids));
    }

    @PostMapping("/importTemplate")
    public void importTemplate(HttpServletResponse response) {
        ExcelUtil<CustomerExportDTO> util = new ExcelUtil<>(CustomerExportDTO.class);
        util.importTemplateExcel(response, "客户信息");
    }

    @PreAuthorize("@ss.hasPermi('system:customer:import')")
    @Log(title = "客户信息", businessType = BusinessType.IMPORT)
    @PostMapping("/importData")
    public AjaxResult importData(MultipartFile file) throws Exception {
        ExcelUtil<CustomerExportDTO> util = new ExcelUtil<>(CustomerExportDTO.class);
        List<CustomerExportDTO> customerList = util.importExcel(file.getInputStream());
        String message = customerInfoService.importCustomerData(customerList);
        return success(message);
    }
}
