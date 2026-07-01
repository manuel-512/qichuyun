package com.ruoyi.system.utils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * AI意向规则引擎工具（5.1.2）
 *
 * @author 阿然
 */
public class AiIntentRuleEngineUtils
{
    private static final List<String> BUDGET_WORDS = Arrays.asList("预算", "报价", "多少钱", "价格", "费用", "成本", "租金");
    private static final List<String> PROCUREMENT_WORDS = Arrays.asList("采购", "招标", "供应商", "合作", "对接", "方案", "合同");
    private static final List<String> INTENT_WORDS = Arrays.asList("想了解", "有需求", "咨询", "联系", "电话", "面谈", "尽快", "落地");
    private static final List<String> SPAM_WORDS = Arrays.asList("兼职", "刷单", "返利", "贷款", "加群", "关注送", "私聊送", "代开发票");

    private AiIntentRuleEngineUtils()
    {
    }

    public static String buildRuleTags(String text)
    {
        List<String> tags = new ArrayList<>();
        addCategoryTags(tags, text, BUDGET_WORDS, "budget");
        addCategoryTags(tags, text, PROCUREMENT_WORDS, "procurement");
        addCategoryTags(tags, text, INTENT_WORDS, "intent");
        if (isSpam(text))
        {
            tags.add("spam:risk");
        }
        return String.join("|", tags);
    }

    public static String detectContactFlag(String entityTags, String text)
    {
        String et = entityTags == null ? "" : entityTags;
        String t = text == null ? "" : text;
        boolean hasPhoneOrWechat = et.contains("phone:") || et.contains("wechat:");
        boolean hasContactWord = t.contains("联系") || t.contains("电话") || t.contains("微信");
        return (hasPhoneOrWechat || hasContactWord) ? "1" : "0";
    }

    public static String detectSpamFlag(String text)
    {
        return isSpam(text) ? "1" : "0";
    }

    private static boolean isSpam(String text)
    {
        if (text == null || text.isEmpty())
        {
            return false;
        }
        for (String word : SPAM_WORDS)
        {
            if (text.contains(word))
            {
                return true;
            }
        }
        return false;
    }

    private static void addCategoryTags(List<String> tags, String text, List<String> words, String category)
    {
        if (text == null || text.isEmpty())
        {
            return;
        }
        for (String word : words)
        {
            if (text.contains(word))
            {
                tags.add(category + ":" + word);
            }
        }
    }
}
