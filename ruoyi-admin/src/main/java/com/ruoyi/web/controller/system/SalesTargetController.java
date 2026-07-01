package com.ruoyi.web.controller.system;

import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.system.service.ISalesTargetService;

/**
 * 销售目标Controller
 */
@RestController
@RequestMapping("/system/sales/target")
public class SalesTargetController extends BaseController
{
    @Autowired
    private ISalesTargetService salesTargetService;

    /**
     * 获取当前用户的目标完成率
     */
    @GetMapping("/completion")
    public AjaxResult getTargetCompletion()
    {
        Map<String, Object> data = salesTargetService.getTargetCompletion();
        return success(data);
    }
}
