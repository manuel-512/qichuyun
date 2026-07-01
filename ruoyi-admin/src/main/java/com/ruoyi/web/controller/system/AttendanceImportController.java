package com.ruoyi.web.controller.system;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.system.domain.AttendanceImportLog;
import com.ruoyi.system.service.IAttendanceImportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * 考勤表导入Controller
 *
 * @author ruoyi
 */
@Tag(name = "考勤表导入")
@RestController
@RequestMapping("/system/attendance/import")
public class AttendanceImportController extends BaseController
{
    @Autowired
    private IAttendanceImportService importService;

    /**
     * 导入考勤Excel
     */
    @Operation(summary = "导入考勤Excel")
    @PreAuthorize("@ss.hasPermi('system:attendance:import')")
    @Log(title = "考勤导入", businessType = BusinessType.IMPORT)
    @PostMapping("/data")
    public AjaxResult importData(MultipartFile file) throws Exception
    {
        Long operatorId = SecurityUtils.getUserId();
        String operatorName = SecurityUtils.getLoginUser().getUser().getNickName();
        AttendanceImportLog result = importService.importAttendanceExcel(
                file.getInputStream(), file.getOriginalFilename(), operatorId, operatorName);
        return success(result);
    }

    /**
     * 查询导入日志列表
     */
    @Operation(summary = "查询导入日志列表")
    @PreAuthorize("@ss.hasPermi('system:attendance:import')")
    @GetMapping("/log")
    public TableDataInfo logList(AttendanceImportLog log)
    {
        startPage();
        List<AttendanceImportLog> list = importService.selectImportLogList(log);
        return getDataTable(list);
    }
}
