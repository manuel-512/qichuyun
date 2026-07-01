package com.ruoyi.web.controller.system;

import java.util.List;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.system.domain.SalesControlBuilding;
import com.ruoyi.system.domain.SalesControlChangeLog;
import com.ruoyi.system.domain.SalesControlImportBatch;
import com.ruoyi.system.domain.SalesControlSpace;
import com.ruoyi.system.domain.dto.SalesControlCommitRequest;
import com.ruoyi.system.domain.dto.SalesControlImportPreview;
import com.ruoyi.system.service.ISalesControlService;

@RestController
@RequestMapping("/system/sales-control")
public class SalesControlController extends BaseController
{
    @Autowired
    private ISalesControlService salesControlService;

    @PreAuthorize("@ss.hasSalesControlView()")
    @GetMapping("/board")
    public AjaxResult board()
    {
        return success(salesControlService.getBoardData());
    }

    @PreAuthorize("@ss.hasSalesControlEdit()")
    @Log(title = "销控导入预览", businessType = BusinessType.IMPORT)
    @PostMapping("/import/preview")
    public AjaxResult preview(MultipartFile file) throws Exception
    {
        SalesControlImportPreview preview = salesControlService.previewExcel(file.getInputStream(), file.getOriginalFilename());
        return success(preview);
    }

    @PreAuthorize("@ss.hasSalesControlEdit()")
    @Log(title = "销控确认导入", businessType = BusinessType.IMPORT)
    @PostMapping("/import/commit")
    public AjaxResult commit(@RequestBody SalesControlCommitRequest request)
    {
        Long operatorId = SecurityUtils.getUserId();
        String operatorName = SecurityUtils.getLoginUser().getUser().getNickName();
        return success(salesControlService.commitPreview(request.getToken(), request.getFileName(), operatorId, operatorName));
    }

    @PreAuthorize("@ss.hasSalesControlView()")
    @GetMapping("/import/history")
    public TableDataInfo history(SalesControlImportBatch batch)
    {
        startPage();
        List<SalesControlImportBatch> list = salesControlService.selectImportBatchList(batch);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasSalesControlView()")
    @GetMapping("/changes")
    public TableDataInfo changes(SalesControlChangeLog changeLog)
    {
        startPage();
        List<SalesControlChangeLog> list = salesControlService.selectChangeLogList(changeLog);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasSalesControlEdit()")
    @Log(title = "销控楼栋", businessType = BusinessType.UPDATE)
    @PutMapping("/building")
    public AjaxResult updateBuilding(@RequestBody SalesControlBuilding building)
    {
        return toAjax(salesControlService.updateBuilding(building));
    }

    @PreAuthorize("@ss.hasSalesControlEdit()")
    @Log(title = "销控房源", businessType = BusinessType.UPDATE)
    @PutMapping("/space")
    public AjaxResult updateSpace(@RequestBody SalesControlSpace space)
    {
        return toAjax(salesControlService.updateSpace(space));
    }

    @PreAuthorize("@ss.hasSalesControlView()")
    @Log(title = "销控导出", businessType = BusinessType.EXPORT)
    @RequestMapping(value = "/export", method = { RequestMethod.GET, RequestMethod.POST })
    public void export(HttpServletResponse response) throws Exception
    {
        salesControlService.exportBoard(response);
    }
}
