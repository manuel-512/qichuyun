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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.system.domain.CustomerFollowRecord;
import com.ruoyi.system.domain.dto.FollowRecordListDTO;
import com.ruoyi.system.service.ICustomerFollowRecordService;
import com.ruoyi.system.service.ICustomerInfoService;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.utils.file.FileUploadUtils;
import com.ruoyi.common.config.RuoYiConfig;
import org.springframework.web.multipart.MultipartFile;

/**
 * 客户跟进记录Controller
 *
 * @author 伊甸
 * @date 2026-02-20
 */
@RestController
@RequestMapping("/system/follow")
public class CustomerFollowRecordController extends BaseController
{
    @Autowired
    private ICustomerFollowRecordService customerFollowRecordService;

    @Autowired
    private ICustomerInfoService customerInfoService;

    /**
     * 查询客户跟进记录列表
     */
    @PreAuthorize("@ss.hasPermi('system:follow:list')")
    @GetMapping("/list")
    public TableDataInfo list(CustomerFollowRecord customerFollowRecord)
    {
        startPage();
        List<CustomerFollowRecord> list = customerFollowRecordService.selectCustomerFollowRecordList(customerFollowRecord);
        return getDataTable(list);
    }

    /**
     * 导出客户跟进记录列表
     */
    @PreAuthorize("@ss.hasPermi('system:follow:export')")
    @Log(title = "客户跟进记录", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, CustomerFollowRecord customerFollowRecord)
    {
        List<CustomerFollowRecord> list = customerFollowRecordService.selectCustomerFollowRecordList(customerFollowRecord);
        ExcelUtil<CustomerFollowRecord> util = new ExcelUtil<CustomerFollowRecord>(CustomerFollowRecord.class);
        util.exportExcel(response, list, "客户跟进记录数据");
    }

    /**
     * 查询客户趋势数据（每日新增客户量 + 每日维护更新率）
     */
    @PreAuthorize("@ss.hasPermi('system:follow:list')")
    @GetMapping("/trend")
    public AjaxResult trend(@RequestParam(defaultValue = "30") int days)
    {
        java.util.Map<String, Object> result = new java.util.HashMap<>();
        result.put("dailyNewCustomer", customerInfoService.selectDailyNewCustomerCount(days));
        result.put("dailyMaintenanceRate", customerFollowRecordService.selectDailyMaintenanceRate(days));
        result.put("intentionDistribution", customerInfoService.selectIntentionDistribution());
        result.put("monthlyConversionRate", customerInfoService.selectMonthlyConversionRate(12));
        return success(result);
    }

    /**
     * 获取客户跟进记录详细信息
     */
    @PreAuthorize("@ss.hasPermi('system:follow:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id)
    {
        return success(customerFollowRecordService.selectCustomerFollowRecordById(id));
    }

    /**
     * 新增客户跟进记录
     */
    @PreAuthorize("@ss.hasPermi('system:follow:add')")
    @Log(title = "客户跟进记录", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody CustomerFollowRecord customerFollowRecord)
    {
        return toAjax(customerFollowRecordService.insertCustomerFollowRecord(customerFollowRecord));
    }

    /**
     * 修改客户跟进记录
     */
    @PreAuthorize("@ss.hasPermi('system:follow:edit')")
    @Log(title = "客户跟进记录", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody CustomerFollowRecord customerFollowRecord)
    {
        return toAjax(customerFollowRecordService.updateCustomerFollowRecord(customerFollowRecord));
    }

    /**
     * 删除客户跟进记录
     */
    @PreAuthorize("@ss.hasPermi('system:follow:remove')")
    @Log(title = "客户跟进记录", businessType = BusinessType.DELETE)
	@DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        return toAjax(customerFollowRecordService.deleteCustomerFollowRecordByIds(ids));
    }

    /**
     * 上传跟进记录附件
     */
    @PreAuthorize("@ss.hasPermi('system:follow:add')")
    @Log(title = "上传跟进记录附件", businessType = BusinessType.INSERT)
    @PostMapping("/upload")
    public AjaxResult uploadAttachment(MultipartFile file) throws Exception {
        if (file.isEmpty()) {
            return error("上传文件不能为空");
        }

        String filePath = FileUploadUtils.upload(RuoYiConfig.getUploadPath(), file);
        return success(filePath);
    }

    /**
     * 查询最新跟进记录列表（每个客户的最新一条记录）
     */
    @PreAuthorize("@ss.hasPermi('system:follow:list')")
    @GetMapping("/latestList")
    public TableDataInfo latestList(CustomerFollowRecord customerFollowRecord)
    {
        startPage();
        List<FollowRecordListDTO> list = customerFollowRecordService.selectLatestFollowRecordList(customerFollowRecord);
        return getDataTable(list);
    }

    /**
     * 根据客户ID查询所有跟进记录
     */
    @PreAuthorize("@ss.hasPermi('system:follow:list')")
    @GetMapping("/customer/{customerId}")
    public TableDataInfo customerRecords(@PathVariable("customerId") Long customerId)
    {
        // 按客户拉全量跟进，不做分页（避免 APP/Web 弹窗只显示第一页）
        List<FollowRecordListDTO> list = customerFollowRecordService.selectFollowRecordListByCustomerId(customerId);
        return getDataTable(list);
    }

    /**
     * 查询跟进记录统计数据
     */
    @PreAuthorize("@ss.hasPermi('system:follow:list')")
    @GetMapping("/statistics")
    public AjaxResult statistics()
    {
        return success(customerFollowRecordService.selectFollowStatistics());
    }

}
