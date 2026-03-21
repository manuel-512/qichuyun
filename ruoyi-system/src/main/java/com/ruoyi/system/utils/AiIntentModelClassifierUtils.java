package com.ruoyi.system.utils;

import java.math.BigDecimal;
import com.ruoyi.system.domain.OperationModelClassifyResult;

/**
 * 意向模型分类工具（5.1.3一期规则+轻模型口径）
 *
 * @author 阿然
 */
public class AiIntentModelClassifierUtils
{
    private AiIntentModelClassifierUtils()
    {
    }

    public static OperationModelClassifyResult classify(String text, String spamFlag)
    {
        OperationModelClassifyResult result = new OperationModelClassifyResult();
        String value = text == null ? "" : text;

        if ("1".equals(spamFlag) || isInvalid(value))
        {
            result.setCategory("invalid");
            result.setConfidence(new BigDecimal("0.95"));
            result.setInvalidFlag("1");
            result.setInvalidReason(getInvalidReason(value, spamFlag));
            return result;
        }

        if (containsAny(value, "报价", "预算", "租金", "价格", "多少钱", "费用"))
        {
            result.setCategory("compare");
            result.setConfidence(new BigDecimal("0.88"));
            result.setInvalidFlag("0");
            result.setInvalidReason("");
            return result;
        }

        if (containsAny(value, "面积", "落地", "签约", "入驻", "具体需求", "马上", "尽快"))
        {
            result.setCategory("clear_demand");
            result.setConfidence(new BigDecimal("0.90"));
            result.setInvalidFlag("0");
            result.setInvalidReason("");
            return result;
        }

        if (containsAny(value, "咨询", "了解", "请问", "怎么", "是否", "可以", "联系"))
        {
            result.setCategory("consult");
            result.setConfidence(new BigDecimal("0.82"));
            result.setInvalidFlag("0");
            result.setInvalidReason("");
            return result;
        }

        result.setCategory("consult");
        result.setConfidence(new BigDecimal("0.65"));
        result.setInvalidFlag("0");
        result.setInvalidReason("");
        return result;
    }

    private static boolean isInvalid(String value)
    {
        if (value == null)
        {
            return true;
        }
        String t = value.trim();
        if (t.isEmpty())
        {
            return true;
        }
        return t.length() <= 2;
    }

    private static String getInvalidReason(String value, String spamFlag)
    {
        if ("1".equals(spamFlag))
        {
            return "spam_risk";
        }
        if (value == null || value.trim().isEmpty())
        {
            return "empty_content";
        }
        if (value.trim().length() <= 2)
        {
            return "too_short";
        }
        return "low_quality";
    }

    private static boolean containsAny(String value, String... keywords)
    {
        if (value == null || value.isEmpty())
        {
            return false;
        }
        for (String keyword : keywords)
        {
            if (value.contains(keyword))
            {
                return true;
            }
        }
        return false;
    }
}
