package com.ruoyi.system.utils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import com.ruoyi.system.domain.OperationIntentScoreResult;

/**
 * 意向评分工具（5.1.4）
 *
 * @author 阿然
 */
public class AiIntentScoringUtils
{
    private AiIntentScoringUtils()
    {
    }

    public static OperationIntentScoreResult score(String modelCategory, String ruleTags, String contactFlag, String spamFlag)
    {
        return score(modelCategory, ruleTags, contactFlag, spamFlag, null);
    }

    public static OperationIntentScoreResult score(String modelCategory,
        String ruleTags,
        String contactFlag,
        String spamFlag,
        Map<String, Integer> weights)
    {
        int score = weight(weights, "base", 40);
        List<String> reasons = new ArrayList<>();

        if ("1".equals(contactFlag))
        {
            score += weight(weights, "contact", 20);
            reasons.add("contact_detected");
        }

        score += scoreByRuleTags(ruleTags, reasons, weights);
        score += scoreByModelCategory(modelCategory, reasons, weights);

        if ("1".equals(spamFlag))
        {
            score -= weight(weights, "spam_risk", 35);
            reasons.add("spam_risk");
        }

        score = clampScore(score);
        String level = calcLevel(score);

        OperationIntentScoreResult result = new OperationIntentScoreResult();
        result.setIntentScore(score);
        result.setIntentLevel(level);
        result.setReasonTags(String.join("|", reasons));
        return result;
    }

    private static int scoreByRuleTags(String ruleTags, List<String> reasons, Map<String, Integer> weights)
    {
        int delta = 0;
        String tags = ruleTags == null ? "" : ruleTags;
        if (tags.contains("intent:"))
        {
            delta += weight(weights, "intent_keyword", 12);
            reasons.add("intent_keyword");
        }
        if (tags.contains("budget:"))
        {
            delta += weight(weights, "budget_keyword", 14);
            reasons.add("budget_keyword");
        }
        if (tags.contains("procurement:"))
        {
            delta += weight(weights, "procurement_keyword", 14);
            reasons.add("procurement_keyword");
        }
        return delta;
    }

    private static int scoreByModelCategory(String modelCategory, List<String> reasons, Map<String, Integer> weights)
    {
        String category = modelCategory == null ? "" : modelCategory;
        if ("clear_demand".equals(category))
        {
            reasons.add("model_clear_demand");
            return weight(weights, "model_clear_demand", 16);
        }
        if ("compare".equals(category))
        {
            reasons.add("model_compare");
            return weight(weights, "model_compare", 10);
        }
        if ("consult".equals(category))
        {
            reasons.add("model_consult");
            return weight(weights, "model_consult", 6);
        }
        if ("invalid".equals(category))
        {
            reasons.add("model_invalid");
            return -weight(weights, "model_invalid", 30);
        }
        return 0;
    }

    private static int weight(Map<String, Integer> weights, String key, int defaultValue)
    {
        if (weights == null || key == null)
        {
            return defaultValue;
        }
        Integer value = weights.get(key);
        return value == null ? defaultValue : value;
    }

    private static int clampScore(int score)
    {
        if (score < 0)
        {
            return 0;
        }
        if (score > 100)
        {
            return 100;
        }
        return score;
    }

    private static String calcLevel(int score)
    {
        if (score >= 80)
        {
            return "A";
        }
        if (score >= 60)
        {
            return "B";
        }
        return "C";
    }
}
