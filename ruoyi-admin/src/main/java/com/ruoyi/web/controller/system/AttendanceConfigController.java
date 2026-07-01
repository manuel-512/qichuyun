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
import com.ruoyi.common.annotation.Anonymous;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.system.domain.AttendanceConfig;
import com.ruoyi.system.service.IAttendanceConfigService;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.core.page.TableDataInfo;

/**
 * 考勤规则配置Controller
 * 
 * @author 伊甸
 * @date 2026-02-20
 */
@RestController
@RequestMapping("/system/attendanceConfig")
public class AttendanceConfigController extends BaseController
{
    @Autowired
    private IAttendanceConfigService attendanceConfigService;

    /**
     * 查询考勤规则配置列表
     */
    @PreAuthorize("@ss.hasPermi('system:attendanceConfig:list')")
    @GetMapping("/list")
    public TableDataInfo list(AttendanceConfig attendanceConfig)
    {
        List<AttendanceConfig> list = attendanceConfigService.selectAttendanceConfigList(attendanceConfig);
        return getDataTable(list);
    }

    /**
     * 获取考勤配置（用于打卡,无需权限）
     */
    @Anonymous
    @GetMapping("/clockConfig")
    public AjaxResult getConfig()
    {
        List<AttendanceConfig> list = attendanceConfigService.selectAttendanceConfigList(new AttendanceConfig());
        return success(list);
    }

    /**
     * 导出考勤规则配置列表
     */
    @PreAuthorize("@ss.hasPermi('system:attendanceConfig:export')")
    @Log(title = "考勤规则配置", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, AttendanceConfig attendanceConfig)
    {
        List<AttendanceConfig> list = attendanceConfigService.selectAttendanceConfigList(attendanceConfig);
        ExcelUtil<AttendanceConfig> util = new ExcelUtil<AttendanceConfig>(AttendanceConfig.class);
        util.exportExcel(response, list, "考勤规则配置数据");
    }

    /**
     * 获取考勤规则配置详细信息
     */
    @PreAuthorize("@ss.hasPermi('system:attendanceConfig:query')")
    @GetMapping(value = "/{id:\\d+}")
    public AjaxResult getInfo(@PathVariable("id") Long id)
    {
        return success(attendanceConfigService.selectAttendanceConfigById(id));
    }

    /**
     * 新增考勤规则配置
     */
    @PreAuthorize("@ss.hasPermi('system:attendanceConfig:add')")
    @Log(title = "考勤规则配置", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody AttendanceConfig attendanceConfig)
    {
        return toAjax(attendanceConfigService.insertAttendanceConfig(attendanceConfig));
    }

    /**
     * 修改考勤规则配置
     */
    @PreAuthorize("@ss.hasPermi('system:attendanceConfig:edit')")
    @Log(title = "考勤规则配置", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody AttendanceConfig attendanceConfig)
    {
        return toAjax(attendanceConfigService.updateAttendanceConfig(attendanceConfig));
    }

    /**
     * 删除考勤规则配置
     */
    @PreAuthorize("@ss.hasPermi('system:attendanceConfig:remove')")
    @Log(title = "考勤规则配置", businessType = BusinessType.DELETE)
	@DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        return toAjax(attendanceConfigService.deleteAttendanceConfigByIds(ids));
    }

    /**
     * 根据配置键获取配置值
     */
    @PreAuthorize("@ss.hasPermi('system:attendanceConfig:query')")
    @GetMapping("/configKey/{configKey}")
    public AjaxResult getConfigByKey(@PathVariable String configKey)
    {
        return success(attendanceConfigService.getConfigValueByKey(configKey));
    }

    /**
     * 根据配置键更新配置值
     */
    @PreAuthorize("@ss.hasPermi('system:attendanceConfig:edit')")
    @Log(title = "考勤规则配置", businessType = BusinessType.UPDATE)
    @PutMapping("/configKey/{configKey}")
    public AjaxResult updateConfigByKey(@PathVariable String configKey, @RequestBody String configValue)
    {
        return toAjax(attendanceConfigService.updateConfigByKey(configKey, configValue));
    }
}
