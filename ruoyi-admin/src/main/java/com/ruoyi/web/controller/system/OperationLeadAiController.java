package com.ruoyi.web.controller.system;

import org.springframework.security.access.prepost.PreAuthorize;
import java.util.HashMap;
import java.util.Map;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.system.domain.OperationAiRuleWeight;
import com.ruoyi.system.domain.OperationLeadDealFeedbackRequest;
import com.ruoyi.system.domain.OperationLeadStateChangeRequest;
import com.ruoyi.system.domain.OperationLeadPhoneFollowRequest;
import com.ruoyi.system.domain.OperationReviewBatchRequest;
import com.ruoyi.system.service.IOperationGrayAccessService;
import com.ruoyi.system.service.IOperationLeadAiService;

/**
 * AI意向线索（一期预处理）Controller
 *
 * @author 阿然
 */
@RestController
@RequestMapping("/system/operation/lead")
public class OperationLeadAiController extends BaseController
{
    private final IOperationLeadAiService operationLeadAiService;
    private final IOperationGrayAccessService operationGrayAccessService;

    public OperationLeadAiController(IOperationLeadAiService operationLeadAiService,
        IOperationGrayAccessService operationGrayAccessService)
    {
        this.operationLeadAiService = operationLeadAiService;
        this.operationGrayAccessService = operationGrayAccessService;
    }

    @ModelAttribute
    public void checkGrayAccess()
    {
        operationGrayAccessService.checkAccess(SecurityUtils.getUsername());
    }

    /**
     * 一键AI全流程分析（预处理→规则→模型→评分）
     */
    @PreAuthorize("@ss.hasPermi('operation:lead:query')")
    @PostMapping("/fullAnalysis/run")
    public AjaxResult runFullAnalysis(@RequestParam(defaultValue = "200") Integer limit)
    {
        return success(operationLeadAiService.runFullAnalysis(limit));
    }

    /**
     * 手动执行预处理
     */
    @PreAuthorize("@ss.hasPermi('operation:lead:query')")
    @PostMapping("/preprocess/run")
    public AjaxResult runPreprocess(@RequestParam(defaultValue = "100") Integer limit)
    {
        return success(operationLeadAiService.runPreprocess(limit));
    }

    /**
     * 查询最近预处理结果
     */
    @PreAuthorize("@ss.hasPermi('operation:lead:query')")
    @GetMapping("/preprocess/list")
    public AjaxResult listPreprocessed(@RequestParam(defaultValue = "50") Integer limit)
    {
        return success(operationLeadAiService.listRecentPreprocessed(limit));
    }

    /**
     * 手动执行规则引擎
     */
    @PreAuthorize("@ss.hasPermi('operation:lead:query')")
    @PostMapping("/rule/run")
    public AjaxResult runRuleEngine(@RequestParam(defaultValue = "100") Integer limit)
    {
        return success(operationLeadAiService.runRuleEngine(limit));
    }

    /**
     * 查询最近规则结果
     */
    @PreAuthorize("@ss.hasPermi('operation:lead:query')")
    @GetMapping("/rule/list")
    public AjaxResult listRuleResults(@RequestParam(defaultValue = "50") Integer limit)
    {
        return success(operationLeadAiService.listRecentRuleResults(limit));
    }

    /**
     * 手动执行模型分类
     */
    @PreAuthorize("@ss.hasPermi('operation:lead:query')")
    @PostMapping("/model/run")
    public AjaxResult runModel(@RequestParam(defaultValue = "100") Integer limit)
    {
        return success(operationLeadAiService.runModelClassify(limit));
    }

    /**
     * 查询最近模型分类结果
     */
    @PreAuthorize("@ss.hasPermi('operation:lead:query')")
    @GetMapping("/model/list")
    public AjaxResult listModelResults(@RequestParam(defaultValue = "50") Integer limit)
    {
        return success(operationLeadAiService.listRecentModelResults(limit));
    }

    /**
     * 手动执行评分
     */
    @PreAuthorize("@ss.hasPermi('operation:lead:query')")
    @PostMapping("/score/run")
    public AjaxResult runScore(@RequestParam(defaultValue = "100") Integer limit)
    {
        return success(operationLeadAiService.runScoring(limit));
    }

    /**
     * 查询最近评分结果
     */
    @PreAuthorize("@ss.hasPermi('operation:lead:query')")
    @GetMapping("/score/list")
    public AjaxResult listScores(@RequestParam(defaultValue = "50") Integer limit)
    {
        return success(operationLeadAiService.listRecentScores(limit));
    }

    /**
     * 待复核队列
     */
    @PreAuthorize("@ss.hasPermi('operation:lead:query')")
    @GetMapping("/review/queue")
    public AjaxResult reviewQueue(@RequestParam(defaultValue = "50") Integer limit)
    {
        return success(operationLeadAiService.listReviewQueue(limit));
    }

    /**
     * 单条通过
     */
    @PreAuthorize("@ss.hasPermi('operation:lead:query')")
    @PostMapping("/review/pass")
    public AjaxResult reviewPass(@RequestParam Long id)
    {
        String userName = SecurityUtils.getUsername();
        return toAjax(operationLeadAiService.reviewOne(id, "pass", "人工通过", userName));
    }

    /**
     * 单条驳回
     */
    @PreAuthorize("@ss.hasPermi('operation:lead:query')")
    @PostMapping("/review/reject")
    public AjaxResult reviewReject(@RequestParam Long id, @RequestParam(defaultValue = "人工驳回") String reviewNote)
    {
        String userName = SecurityUtils.getUsername();
        return toAjax(operationLeadAiService.reviewOne(id, "reject", reviewNote, userName));
    }

    /**
     * 批量复核
     */
    @PreAuthorize("@ss.hasPermi('operation:lead:query')")
    @PostMapping("/review/batch")
    public AjaxResult reviewBatch(@RequestBody OperationReviewBatchRequest request)
    {
        String userName = SecurityUtils.getUsername();
        return success(operationLeadAiService.batchReview(request.getIds(), request.getReviewResult(), request.getReviewNote(), userName));
    }

    /**
     * 最近复核结果
     */
    @PreAuthorize("@ss.hasPermi('operation:lead:query')")
    @GetMapping("/review/list")
    public AjaxResult reviewedList(@RequestParam(defaultValue = "50") Integer limit)
    {
        return success(operationLeadAiService.listRecentReviewed(limit));
    }

    /**
     * 规则权重列表
     */
    @PreAuthorize("@ss.hasPermi('operation:lead:query')")
    @GetMapping("/feedback/weights")
    public AjaxResult feedbackWeights()
    {
        return success(operationLeadAiService.listRuleWeights());
    }

    /**
     * 保存规则权重
     */
    @PreAuthorize("@ss.hasPermi('operation:lead:query')")
    @PostMapping("/feedback/weight/save")
    public AjaxResult saveWeight(@RequestBody OperationAiRuleWeight weight)
    {
        return toAjax(operationLeadAiService.saveRuleWeight(weight));
    }

    /**
     * 训练样本回填
     */
    @PreAuthorize("@ss.hasPermi('operation:lead:query')")
    @PostMapping("/feedback/sample/backfill")
    public AjaxResult backfillSample(@RequestParam(defaultValue = "200") Integer limit)
    {
        return toAjax(operationLeadAiService.backfillFeedbackSamples(limit));
    }

    /**
     * 训练样本统计
     */
    @PreAuthorize("@ss.hasPermi('operation:lead:query')")
    @GetMapping("/feedback/sample/stats")
    public AjaxResult sampleStats()
    {
        Map<String, Object> data = new HashMap<>();
        data.put("sampleCount", operationLeadAiService.countFeedbackSamples());
        return success(data);
    }

    /**
     * AI效果评估概览
     */
    @PreAuthorize("@ss.hasPermi('operation:lead:query')")
    @GetMapping("/effect/overview")
    public AjaxResult effectOverview()
    {
        return success(operationLeadAiService.getAiEffectOverview());
    }

    /**
     * AI效果评估趋势
     */
    @PreAuthorize("@ss.hasPermi('operation:lead:query')")
    @GetMapping("/effect/trend")
    public AjaxResult effectTrend(@RequestParam(defaultValue = "6") Integer months)
    {
        return success(operationLeadAiService.listAiEffectTrend(months));
    }

    /**
     * 最近线索状态
     */
    @PreAuthorize("@ss.hasPermi('operation:lead:query')")
    @GetMapping("/state/list")
    public AjaxResult leadStateList(@RequestParam(defaultValue = "50") Integer limit)
    {
        return success(operationLeadAiService.listRecentLeadStates(limit));
    }

    /**
     * 线索状态流转
     */
    @PreAuthorize("@ss.hasPermi('operation:lead:query')")
    @PostMapping("/state/change")
    public AjaxResult leadStateChange(@RequestBody OperationLeadStateChangeRequest request)
    {
        String userName = SecurityUtils.getUsername();
        return toAjax(operationLeadAiService.changeLeadState(
            request.getId(), request.getTargetState(), request.getReason(), request.getEvidence(), userName));
    }

    /**
     * SLA预警概览
     */
    @PreAuthorize("@ss.hasPermi('operation:lead:query')")
    @GetMapping("/sla/overview")
    public AjaxResult slaOverview(@RequestParam(required = false) Integer firstFollowHours,
        @RequestParam(required = false) Integer continuousHours)
    {
        return success(operationLeadAiService.getLeadSlaOverview(firstFollowHours, continuousHours));
    }

    /**
     * SLA预警列表
     */
    @PreAuthorize("@ss.hasPermi('operation:lead:query')")
    @GetMapping("/sla/warnings")
    public AjaxResult slaWarnings(@RequestParam(required = false) Integer firstFollowHours,
        @RequestParam(required = false) Integer continuousHours,
        @RequestParam(defaultValue = "50") Integer limit)
    {
        return success(operationLeadAiService.listLeadSlaWarnings(firstFollowHours, continuousHours, limit));
    }

    /**
     * 电话跟进闭环提交
     */
    @PreAuthorize("@ss.hasPermi('operation:lead:query')")
    @PostMapping("/follow/phone/submit")
    public AjaxResult submitPhoneFollow(@RequestBody OperationLeadPhoneFollowRequest request)
    {
        String userName = SecurityUtils.getUsername();
        return toAjax(operationLeadAiService.submitPhoneFollow(request.getId(), request.getPhoneFollowResult(),
            request.getPhoneFailReason(), request.getNextFollowTime(), userName));
    }

    /**
     * 最近电话跟进记录
     */
    @PreAuthorize("@ss.hasPermi('operation:lead:query')")
    @GetMapping("/follow/phone/list")
    public AjaxResult listPhoneFollow(@RequestParam(defaultValue = "50") Integer limit)
    {
        return success(operationLeadAiService.listRecentPhoneFollow(limit));
    }

    /**
     * 成交回流提交
     */
    @PreAuthorize("@ss.hasPermi('operation:lead:query')")
    @PostMapping("/deal/feedback/submit")
    public AjaxResult submitDealFeedback(@RequestBody OperationLeadDealFeedbackRequest request)
    {
        String userName = SecurityUtils.getUsername();
        return toAjax(operationLeadAiService.submitDealFeedback(request.getId(), request.getCustomerId(),
            request.getDealTime(), request.getDealAmount(), request.getDealRemark(), userName));
    }

    /**
     * 最近成交回流记录
     */
    @PreAuthorize("@ss.hasPermi('operation:lead:query')")
    @GetMapping("/deal/feedback/list")
    public AjaxResult listDealFeedback(@RequestParam(defaultValue = "50") Integer limit)
    {
        return success(operationLeadAiService.listRecentDealFeedback(limit));
    }

}
