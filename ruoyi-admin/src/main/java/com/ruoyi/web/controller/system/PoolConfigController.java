package com.ruoyi.web.controller.system;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.system.domain.PoolConfig;
import com.ruoyi.system.service.IPoolConfigService;

/**
 * 公海池规则配置Controller
 *
 * @author 阿然
 */
@RestController
@RequestMapping("/system/poolConfig")
public class PoolConfigController extends BaseController {

    @Autowired
    private IPoolConfigService poolConfigService;

    /**
     * 查询公海池规则配置列表
     */
    @PreAuthorize("@ss.hasPermi('system:poolConfig:list')")
    @GetMapping("/list")
    public AjaxResult list(PoolConfig poolConfig) {
        List<PoolConfig> list = poolConfigService.selectPoolConfigList(poolConfig);
        return success(list);
    }

    /**
     * 批量修改公海池规则配置
     */
    @PreAuthorize("@ss.hasPermi('system:poolConfig:edit')")
    @Log(title = "公海池规则配置", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody List<PoolConfig> configList) {
        return toAjax(poolConfigService.batchUpdatePoolConfig(configList));
    }
}
