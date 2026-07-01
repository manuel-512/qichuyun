package com.ruoyi.web.controller.system;

import java.util.List;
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
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.system.domain.CustomerCallRecord;
import com.ruoyi.system.service.ICustomerCallRecordService;

/**
 * 客户通话记录Controller
 *
 * @author ruoyi
 * @date 2026-03-06
 */
@RestController
@RequestMapping("/system/customer/call")
public class CustomerCallRecordController extends BaseController
{
    @Autowired
    private ICustomerCallRecordService customerCallRecordService;

    /**
     * 查询客户通话记录列表
     */
    @PreAuthorize("@ss.hasPermi('system:customer:query')")
    @GetMapping("/list")
    public TableDataInfo list(CustomerCallRecord customerCallRecord)
    {
        startPage();
        List<CustomerCallRecord> list = customerCallRecordService.selectCustomerCallRecordList(customerCallRecord);
        return getDataTable(list);
    }

    /**
     * 获取客户通话记录详细信息
     */
    @PreAuthorize("@ss.hasPermi('system:customer:query')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id)
    {
        return success(customerCallRecordService.selectCustomerCallRecordById(id));
    }

    /**
     * 新增客户通话记录
     */
    @PreAuthorize("@ss.hasPermi('system:customer:add')")
    @PostMapping
    public AjaxResult add(@RequestBody CustomerCallRecord customerCallRecord)
    {
        return toAjax(customerCallRecordService.insertCustomerCallRecord(customerCallRecord));
    }

    /**
     * 修改客户通话记录
     */
    @PreAuthorize("@ss.hasPermi('system:customer:edit')")
    @PutMapping
    public AjaxResult edit(@RequestBody CustomerCallRecord customerCallRecord)
    {
        return toAjax(customerCallRecordService.updateCustomerCallRecord(customerCallRecord));
    }

    /**
     * 删除客户通话记录
     */
    @PreAuthorize("@ss.hasPermi('system:customer:remove')")
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        return toAjax(customerCallRecordService.deleteCustomerCallRecordByIds(ids));
    }

    /**
     * AI分析通话内容
     */
    @PreAuthorize("@ss.hasPermi('system:customer:query')")
    @PostMapping("/analyze/{id}")
    public AjaxResult analyze(@PathVariable Long id)
    {
        CustomerCallRecord record = customerCallRecordService.analyzeCallContent(id);
        return success(record);
    }
}
