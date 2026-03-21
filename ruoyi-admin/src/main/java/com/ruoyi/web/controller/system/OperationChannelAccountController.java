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
import org.springframework.web.bind.annotation.RequestParam;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.system.domain.OperationChannelAccount;
import com.ruoyi.system.service.IOperationChannelAccountService;

/**
 * 渠道账号管理Controller
 *
 * @author 阿然
 */
@RestController
@RequestMapping("/system/operation/account")
public class OperationChannelAccountController extends BaseController
{
    @Autowired
    private IOperationChannelAccountService operationChannelAccountService;

    /**
     * 查询渠道账号列表
     */
    @PreAuthorize("@ss.hasPermi('operation:account:list')")
    @GetMapping("/list")
    public TableDataInfo list(OperationChannelAccount operationChannelAccount)
    {
        startPage();
        List<OperationChannelAccount> list = operationChannelAccountService.selectOperationChannelAccountList(operationChannelAccount);
        return getDataTable(list);
    }

    /**
     * 导出渠道账号列表
     */
    @PreAuthorize("@ss.hasPermi('operation:account:export')")
    @Log(title = "渠道账号管理", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, OperationChannelAccount operationChannelAccount)
    {
        List<OperationChannelAccount> list = operationChannelAccountService.selectOperationChannelAccountList(operationChannelAccount);
        ExcelUtil<OperationChannelAccount> util = new ExcelUtil<OperationChannelAccount>(OperationChannelAccount.class);
        util.exportExcel(response, list, "渠道账号数据");
    }

    /**
     * 获取渠道账号详细信息
     */
    @PreAuthorize("@ss.hasPermi('operation:account:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id)
    {
        return success(operationChannelAccountService.selectOperationChannelAccountById(id));
    }

    /**
     * 新增渠道账号
     */
    @PreAuthorize("@ss.hasPermi('operation:account:add')")
    @Log(title = "渠道账号管理", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody OperationChannelAccount operationChannelAccount)
    {
        operationChannelAccount.setCreateBy(getUsername());
        operationChannelAccount.setUpdateBy(getUsername());
        return toAjax(operationChannelAccountService.insertOperationChannelAccount(operationChannelAccount));
    }

    /**
     * 修改渠道账号
     */
    @PreAuthorize("@ss.hasPermi('operation:account:edit')")
    @Log(title = "渠道账号管理", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody OperationChannelAccount operationChannelAccount)
    {
        operationChannelAccount.setUpdateBy(getUsername());
        return toAjax(operationChannelAccountService.updateOperationChannelAccount(operationChannelAccount));
    }

    /**
     * 删除渠道账号
     */
    @PreAuthorize("@ss.hasPermi('operation:account:remove')")
    @Log(title = "渠道账号管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        return toAjax(operationChannelAccountService.deleteOperationChannelAccountByIds(ids));
    }

    /**
     * 手动刷新Token
     */
    @PreAuthorize("@ss.hasPermi('operation:account:edit')")
    @Log(title = "渠道账号管理", businessType = BusinessType.UPDATE)
    @PutMapping("/refreshToken/{id}")
    public AjaxResult refreshToken(@PathVariable Long id)
    {
        return toAjax(operationChannelAccountService.refreshToken(id, getUsername()));
    }

    /**
     * 手动重连账号
     */
    @PreAuthorize("@ss.hasPermi('operation:account:edit')")
    @Log(title = "渠道账号管理", businessType = BusinessType.UPDATE)
    @PutMapping("/reconnect/{id}")
    public AjaxResult reconnect(@PathVariable Long id)
    {
        return toAjax(operationChannelAccountService.reconnectAccount(id, getUsername()));
    }

    /**
     * 手动同步账号数据
     */
    @PreAuthorize("@ss.hasPermi('operation:account:edit')")
    @Log(title = "渠道账号管理", businessType = BusinessType.UPDATE)
    @PutMapping("/sync/{id}")
    public AjaxResult sync(@PathVariable Long id, @RequestParam(defaultValue = "interaction") String scope)
    {
        int pullCount = operationChannelAccountService.syncChannelData(id, scope, getUsername());
        return success("同步成功，拉取 " + pullCount + " 条");
    }

    /**
     * 批量同步全部已授权账号
     */
    @PreAuthorize("@ss.hasPermi('operation:account:edit')")
    @Log(title = "渠道账号管理", businessType = BusinessType.UPDATE)
    @PutMapping("/syncAll")
    public AjaxResult syncAll(@RequestParam(defaultValue = "interaction") String scope)
    {
        int successCount = operationChannelAccountService.syncAuthorizedAccountsByScope(scope);
        return success("批量同步完成，成功账号数：" + successCount);
    }

    /**
     * 按批次回溯重跑
     */
    @PreAuthorize("@ss.hasPermi('operation:account:edit')")
    @Log(title = "渠道账号管理", businessType = BusinessType.UPDATE)
    @PutMapping("/rerun")
    public AjaxResult rerunByBatch(@RequestParam String batchNo,
            @RequestParam(defaultValue = "interaction") String scope)
    {
        int rerunCount = operationChannelAccountService.rerunSyncByBatchNo(batchNo, scope, getUsername());
        return success("回溯重跑完成，触发账号数：" + rerunCount);
    }
}
