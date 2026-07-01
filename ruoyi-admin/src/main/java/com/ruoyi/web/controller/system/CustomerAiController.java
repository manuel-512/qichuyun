package com.ruoyi.web.controller.system;

import java.util.List;
import com.alibaba.fastjson2.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.utils.ChineseTextSanitizer;
import com.ruoyi.system.domain.CustomerAiAnalysis;
import com.ruoyi.system.domain.CustomerAiLevelHistory;
import com.ruoyi.system.domain.CustomerAiProgress;
import com.ruoyi.system.service.ICustomerAiService;

/**
 * 客户AI智能分析Controller
 *
 * @author 伊甸
 * @date 2026-03-05
 */
@RestController
@RequestMapping("/system/customer/ai")
public class CustomerAiController extends BaseController
{
    @Autowired
    private ICustomerAiService customerAiService;

    @Autowired
    private com.ruoyi.system.config.AiLlmConfig aiLlmConfig;

    /**
     * LLM配置诊断接口
     */
    @PreAuthorize("@ss.hasPermi('system:customer:query')")
    @GetMapping("/llm/status")
    public AjaxResult getLlmStatus()
    {
        JSONObject status = new JSONObject();
        status.put("enabled", aiLlmConfig.isEnabled());
        status.put("available", aiLlmConfig.isAvailable());
        status.put("provider", aiLlmConfig.getProvider());
        status.put("model", aiLlmConfig.getModel());
        status.put("apiUrl", aiLlmConfig.getApiUrl());
        status.put("apiKeyConfigured", aiLlmConfig.getApiKey() != null && !aiLlmConfig.getApiKey().isEmpty());
        status.put("validationError", aiLlmConfig.getValidationError());
        return success(status);
    }

    /**
     * 获取客户AI分析结果（优先读缓存，无缓存自动分析）
     */
    @PreAuthorize("@ss.hasPermi('system:customer:query')")
    @GetMapping("/{customerId}")
    public AjaxResult getAnalysis(@PathVariable Long customerId)
    {
        CustomerAiAnalysis analysis = customerAiService.getAnalysis(customerId);
        return success(ChineseTextSanitizer.sanitizeObject(analysis));
    }

    @PreAuthorize("@ss.hasPermi('system:customer:query')")
    @GetMapping("/progress/{customerId}")
    public AjaxResult getAnalysisProgress(@PathVariable Long customerId)
    {
        CustomerAiProgress progress = customerAiService.getAnalysisProgress(customerId);
        return success(ChineseTextSanitizer.sanitizeObject(progress));
    }

    /**
     * 强制重新分析客户（忽略缓存，重新调用LLM或规则引擎）
     */
    @PreAuthorize("@ss.hasPermi('system:customer:query')")
    @PostMapping("/{customerId}")
    public AjaxResult reAnalyze(@PathVariable Long customerId)
    {
        CustomerAiAnalysis analysis = customerAiService.reAnalyze(customerId);
        return success(ChineseTextSanitizer.sanitizeObject(analysis));
    }

    /**
     * 获取每条跟进记录的独立AI分析（不依赖客户级分析）
     */
    @PreAuthorize("@ss.hasPermi('system:customer:query')")
    @GetMapping("/follows/{customerId}")
    public AjaxResult getFollowAnalyses(@PathVariable Long customerId)
    {
        List<JSONObject> analyses = customerAiService.analyzeFollowRecords(customerId);
        return success(ChineseTextSanitizer.sanitizeObject(analyses));
    }

    /**
     * 获取客户等级变化历史（用于等级轨迹显示）
     */
    @PreAuthorize("@ss.hasPermi('system:customer:query')")
    @GetMapping("/history/{customerId}")
    public AjaxResult getLevelHistory(@PathVariable Long customerId)
    {
        List<CustomerAiLevelHistory> history = customerAiService.getLevelHistory(customerId);
        return success(ChineseTextSanitizer.sanitizeObject(history));
    }
}
