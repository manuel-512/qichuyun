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
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.system.domain.ParkEntryMaterial;
import com.ruoyi.system.domain.ParkEntryOrder;
import com.ruoyi.system.domain.ParkEntryStep;
import com.ruoyi.system.service.IParkEntryService;

/**
 * 成交档案Controller
 */
@RestController
@RequestMapping("/system/parkEntry")
public class ParkEntryController extends BaseController
{
    @Autowired
    private IParkEntryService parkEntryService;

    @PreAuthorize("@ss.hasParkEntryAccess()")
    @GetMapping("/list")
    public TableDataInfo list(ParkEntryOrder order)
    {
        startPage();
        List<ParkEntryOrder> list = parkEntryService.selectOrderList(order);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasParkEntryAccess()")
    @GetMapping("/statistics")
    public AjaxResult statistics(ParkEntryOrder order)
    {
        return success(parkEntryService.selectStatistics(order));
    }

    @PreAuthorize("@ss.hasParkEntryAccess()")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable Long id)
    {
        return success(parkEntryService.selectOrderById(id));
    }

    @PreAuthorize("@ss.hasParkEntryCreate()")
    @Log(title = "成交档案", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody ParkEntryOrder order)
    {
        order.setCreateBy(getUsername());
        parkEntryService.insertOrder(order, getUserId(), getDisplayName());
        return success(order.getId());
    }

    @PreAuthorize("@ss.hasParkEntryOperate()")
    @Log(title = "成交档案", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody ParkEntryOrder order)
    {
        order.setUpdateBy(getUsername());
        return toAjax(parkEntryService.updateOrder(order, getUserId(), getDisplayName()));
    }

    @PreAuthorize("@ss.hasRole('admin')")
    @Log(title = "成交档案", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        return toAjax(parkEntryService.deleteOrderByIds(ids));
    }

    @PreAuthorize("@ss.hasParkEntryAccess()")
    @Log(title = "成交档案", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, ParkEntryOrder order)
    {
        List<ParkEntryOrder> list = parkEntryService.selectOrderList(order);
        ExcelUtil<ParkEntryOrder> util = new ExcelUtil<>(ParkEntryOrder.class);
        util.exportExcel(response, list, "成交档案数据");
    }

    @PreAuthorize("@ss.hasParkEntryOperate()")
    @Log(title = "成交节点", businessType = BusinessType.UPDATE)
    @PostMapping("/step/save")
    public AjaxResult saveStep(@RequestBody ParkEntryStep step)
    {
        step.setUpdateBy(getUsername());
        return toAjax(parkEntryService.saveStep(step, getUserId(), getDisplayName()));
    }

    @PreAuthorize("@ss.hasParkEntryOperate()")
    @Log(title = "成交节点", businessType = BusinessType.UPDATE)
    @PostMapping("/step/complete")
    public AjaxResult completeStep(@RequestBody ParkEntryStep step)
    {
        step.setUpdateBy(getUsername());
        return toAjax(parkEntryService.completeStep(step, getUserId(), getDisplayName()));
    }

    @PreAuthorize("@ss.hasParkEntryOperate()")
    @Log(title = "成交节点", businessType = BusinessType.UPDATE)
    @PostMapping("/step/reject")
    public AjaxResult rejectStep(@RequestBody ParkEntryStep step)
    {
        step.setUpdateBy(getUsername());
        return toAjax(parkEntryService.rejectStep(step, getUserId(), getDisplayName()));
    }

    @PreAuthorize("@ss.hasParkEntryOperate()")
    @Log(title = "成交材料", businessType = BusinessType.UPDATE)
    @PostMapping("/material/save")
    public AjaxResult saveMaterial(@RequestBody ParkEntryMaterial material)
    {
        material.setUpdateBy(getUsername());
        return toAjax(parkEntryService.saveMaterial(material, getUserId(), getDisplayName()));
    }

    private String getDisplayName()
    {
        String nickName = getLoginUser().getUser() == null ? null : getLoginUser().getUser().getNickName();
        return nickName == null || nickName.isBlank() ? getUsername() : nickName;
    }
}
