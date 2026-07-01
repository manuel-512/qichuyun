package com.ruoyi.web.controller.system;

import java.util.List;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.system.domain.EmployeeContract;
import com.ruoyi.system.domain.EmployeeProfile;
import com.ruoyi.system.service.IEmployeeContractService;
import com.ruoyi.system.service.IEmployeeProfileService;

/**
 * 员工档案Controller
 */
@RestController
@RequestMapping("/system/employee")
public class EmployeeProfileController extends BaseController
{
    @Autowired
    private IEmployeeProfileService employeeProfileService;

    @Autowired
    private IEmployeeContractService employeeContractService;

    @PreAuthorize("@ss.hasEmployeeProfileAccess()")
    @GetMapping("/list")
    public TableDataInfo list(EmployeeProfile employeeProfile)
    {
        startPage();
        List<EmployeeProfile> list = employeeProfileService.selectEmployeeProfileList(employeeProfile);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasEmployeeProfileAccess()")
    @Log(title = "员工档案", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, EmployeeProfile employeeProfile)
    {
        List<EmployeeProfile> list = employeeProfileService.selectEmployeeProfileList(employeeProfile);
        ExcelUtil<EmployeeProfile> util = new ExcelUtil<>(EmployeeProfile.class);
        util.exportExcel(response, list, "员工档案数据");
    }

    @PreAuthorize("@ss.hasEmployeeProfileAccess()")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id)
    {
        AjaxResult ajax = success(employeeProfileService.selectEmployeeProfileById(id));
        ajax.put("contracts", employeeContractService.selectEmployeeContractListByEmployeeId(id));
        return ajax;
    }

    @PreAuthorize("@ss.hasEmployeeProfileAccess()")
    @Log(title = "员工档案", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody EmployeeProfile employeeProfile)
    {
        employeeProfile.setCreateBy(getUsername());
        return toAjax(employeeProfileService.insertEmployeeProfile(employeeProfile));
    }

    @PreAuthorize("@ss.hasEmployeeProfileAccess()")
    @Log(title = "员工档案", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody EmployeeProfile employeeProfile)
    {
        employeeProfile.setUpdateBy(getUsername());
        return toAjax(employeeProfileService.updateEmployeeProfile(employeeProfile));
    }

    @PreAuthorize("@ss.hasEmployeeProfileAccess()")
    @Log(title = "员工档案", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        return toAjax(employeeProfileService.deleteEmployeeProfileByIds(ids));
    }

    @PreAuthorize("@ss.hasEmployeeProfileAccess()")
    @GetMapping("/{employeeId}/contracts")
    public AjaxResult contracts(@PathVariable("employeeId") Long employeeId)
    {
        return success(employeeContractService.selectEmployeeContractListByEmployeeId(employeeId));
    }

    @PreAuthorize("@ss.hasEmployeeProfileAccess()")
    @Log(title = "劳动合同", businessType = BusinessType.INSERT)
    @PostMapping("/contract")
    public AjaxResult addContract(@RequestBody EmployeeContract employeeContract)
    {
        employeeContract.setCreateBy(getUsername());
        if (employeeContract.getReminderUserId() == null)
        {
            employeeContract.setReminderUserId(getUserId());
            employeeContract.setReminderUserName(getUsername());
        }
        return toAjax(employeeContractService.insertEmployeeContract(employeeContract));
    }

    @PreAuthorize("@ss.hasEmployeeProfileAccess()")
    @Log(title = "劳动合同", businessType = BusinessType.UPDATE)
    @PutMapping("/contract")
    public AjaxResult editContract(@RequestBody EmployeeContract employeeContract)
    {
        employeeContract.setUpdateBy(getUsername());
        return toAjax(employeeContractService.updateEmployeeContract(employeeContract));
    }

    @PreAuthorize("@ss.hasEmployeeProfileAccess()")
    @Log(title = "劳动合同", businessType = BusinessType.DELETE)
    @DeleteMapping("/contract/{ids}")
    public AjaxResult removeContract(@PathVariable Long[] ids)
    {
        return toAjax(employeeContractService.deleteEmployeeContractByIds(ids));
    }

    @PreAuthorize("@ss.hasEmployeeProfileAccess()")
    @Log(title = "上传劳动合同", businessType = BusinessType.INSERT)
    @PostMapping("/contract/upload")
    public AjaxResult uploadContract(@RequestParam("employeeId") Long employeeId, @RequestParam("file") MultipartFile file) throws Exception
    {
        return success(employeeContractService.uploadContract(employeeId, file, getUserId(), getUsername()));
    }

    @PreAuthorize("@ss.hasEmployeeProfileAccess()")
    @Log(title = "提取劳动合同", businessType = BusinessType.UPDATE)
    @PostMapping("/contract/{id}/extract")
    public AjaxResult extractContract(@PathVariable("id") Long id)
    {
        return success(employeeContractService.extractContract(id));
    }

    @PreAuthorize("@ss.hasEmployeeProfileAccess()")
    @Log(title = "确认劳动合同提取结果", businessType = BusinessType.UPDATE)
    @PostMapping("/contract/confirm")
    public AjaxResult confirmContract(@RequestBody EmployeeContract employeeContract)
    {
        employeeContract.setUpdateBy(getUsername());
        return success(employeeContractService.confirmExtractedContract(employeeContract));
    }

    @PreAuthorize("@ss.hasEmployeeProfileAccess()")
    @PostMapping("/contract/remind")
    public AjaxResult remindContracts()
    {
        return success(employeeContractService.executeExpiryReminder());
    }
}
