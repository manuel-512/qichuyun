package com.ruoyi.web.controller.system;

import java.util.Map;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.system.domain.BuildingInfo;
import com.ruoyi.system.domain.BuildingUnit;
import com.ruoyi.system.service.IBuildingInfoService;

/**
 * 销控管理Controller
 */
@RestController
@RequestMapping("/system/building")
public class BuildingInfoController extends BaseController
{
    @Autowired
    private IBuildingInfoService buildingInfoService;

    /**
     * 获取销控看板数据
     */
    @PreAuthorize("@ss.hasPermi('system:building:list')")
    @GetMapping("/board")
    public AjaxResult board()
    {
        return success(buildingInfoService.getBoardData());
    }

    /**
     * 获取楼栋详情
     */
    @PreAuthorize("@ss.hasPermi('system:building:query')")
    @GetMapping("/{buildingId}")
    public AjaxResult getInfo(@PathVariable Long buildingId)
    {
        return success(buildingInfoService.selectBuildingInfoById(buildingId));
    }

    /**
     * 修改单元状态
     */
    @PreAuthorize("@ss.hasPermi('system:building:edit')")
    @Log(title = "销控管理", businessType = BusinessType.UPDATE)
    @PutMapping("/unit")
    public AjaxResult editUnit(@RequestBody BuildingUnit buildingUnit)
    {
        return toAjax(buildingInfoService.updateBuildingUnit(buildingUnit));
    }

    /**
     * 修改楼栋属性
     */
    @PreAuthorize("@ss.hasPermi('system:building:edit')")
    @Log(title = "销控管理", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody BuildingInfo buildingInfo)
    {
        return toAjax(buildingInfoService.updateBuildingInfo(buildingInfo));
    }
}
