package com.ruoyi.system.service;

import com.ruoyi.system.domain.OperationIntentScoreResult;
import com.ruoyi.system.domain.OperationModelClassifyResult;
import com.ruoyi.system.utils.AiIntentModelClassifierUtils;
import com.ruoyi.system.utils.AiIntentRuleEngineUtils;
import com.ruoyi.system.utils.AiIntentScoringUtils;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * AI识别准确性测试（8.1.2）
 * 覆盖：高意向识别准确性、误判样本基础校验
 */
class OperationLeadAiRecognitionUtilsTest
{
    @Test
    void testHighIntentRecognitionAccuracy()
    {
        String text = "我们近期有入驻需求，预算和报价请发下，方便电话联系对接方案";

        String ruleTags = AiIntentRuleEngineUtils.buildRuleTags(text);
        String contactFlag = AiIntentRuleEngineUtils.detectContactFlag("", text);
        String spamFlag = AiIntentRuleEngineUtils.detectSpamFlag(text);
        OperationModelClassifyResult model = AiIntentModelClassifierUtils.classify(text, spamFlag);
        OperationIntentScoreResult score = AiIntentScoringUtils.score(model.getCategory(), ruleTags, contactFlag, spamFlag);

        assertEquals("0", spamFlag);
        assertEquals("1", contactFlag);
        assertTrue(ruleTags.contains("intent:"));
        assertTrue(ruleTags.contains("budget:"));
        assertTrue(ruleTags.contains("procurement:"));
        assertTrue(score.getIntentScore() >= 80, "高意向样本分数应>=80");
        assertEquals("A", score.getIntentLevel());
    }

    @Test
    void testMisjudgeSampleCheckForSpamLikeText()
    {
        String text = "兼职刷单返利，加群私聊送福利";

        String ruleTags = AiIntentRuleEngineUtils.buildRuleTags(text);
        String contactFlag = AiIntentRuleEngineUtils.detectContactFlag("", text);
        String spamFlag = AiIntentRuleEngineUtils.detectSpamFlag(text);
        OperationModelClassifyResult model = AiIntentModelClassifierUtils.classify(text, spamFlag);
        OperationIntentScoreResult score = AiIntentScoringUtils.score(model.getCategory(), ruleTags, contactFlag, spamFlag);

        assertEquals("1", spamFlag);
        assertEquals("invalid", model.getCategory());
        assertEquals("1", model.getInvalidFlag());
        assertTrue(score.getIntentScore() <= 30, "疑似垃圾样本意向分应保持低分");
        assertEquals("C", score.getIntentLevel());
    }
}
