package com.ruoyi.system.utils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * AI评论预处理工具
 *
 * @author 阿然
 */
public class AiTextPreprocessUtils
{
    private static final Pattern URL_PATTERN = Pattern.compile("https?://\\S+|www\\.\\S+");
    private static final Pattern PHONE_PATTERN = Pattern.compile("1[3-9]\\d{9}");
    private static final Pattern WECHAT_PATTERN = Pattern.compile("[a-zA-Z][-_a-zA-Z0-9]{5,19}");
    private static final Pattern COMPANY_PATTERN = Pattern.compile("[\\u4e00-\\u9fa5A-Za-z0-9]{2,30}(公司|集团|科技|实业|制造|产业|控股)");

    private static final List<String> INDUSTRY_KEYWORDS = Arrays.asList(
        "厂房", "园区", "招商", "仓储", "办公", "租金", "面积", "制造", "物流", "生产", "产业", "入驻");

    private AiTextPreprocessUtils()
    {
    }

    public static String cleanText(String input)
    {
        if (input == null)
        {
            return "";
        }
        String text = URL_PATTERN.matcher(input).replaceAll(" ");
        text = text.replaceAll("[\\p{So}\\p{Cn}]", " ");
        text = text.replaceAll("[\\r\\n\\t]+", " ");
        text = text.replaceAll("[!！?？,，.。;；:：~`@#￥%…&*（）()【】\\[\\]{}<>《》|\\\\/]+", " ");
        text = text.replaceAll("\\s+", " ").trim();
        return text;
    }

    public static String detectLanguage(String text)
    {
        if (text == null || text.isEmpty())
        {
            return "unknown";
        }
        int zh = 0;
        int en = 0;
        for (char c : text.toCharArray())
        {
            if (String.valueOf(c).matches("[\\u4e00-\\u9fa5]"))
            {
                zh++;
            }
            else if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z'))
            {
                en++;
            }
        }
        if (zh > 0 && en > 0)
        {
            return "mixed";
        }
        if (zh > 0)
        {
            return "zh";
        }
        if (en > 0)
        {
            return "en";
        }
        return "unknown";
    }

    public static String extractEntityTags(String text)
    {
        Set<String> tags = new LinkedHashSet<>();
        collectByPattern(tags, "phone", PHONE_PATTERN, text);
        collectByPattern(tags, "wechat", WECHAT_PATTERN, text);
        collectByPattern(tags, "company", COMPANY_PATTERN, text);
        return String.join("|", tags);
    }

    public static String extractIndustryTags(String text)
    {
        List<String> tags = new ArrayList<>();
        if (text == null)
        {
            return "";
        }
        for (String keyword : INDUSTRY_KEYWORDS)
        {
            if (text.contains(keyword))
            {
                tags.add(keyword);
            }
        }
        return String.join("|", tags);
    }

    private static void collectByPattern(Set<String> tags, String prefix, Pattern pattern, String text)
    {
        if (text == null || text.isEmpty())
        {
            return;
        }
        Matcher matcher = pattern.matcher(text);
        while (matcher.find())
        {
            tags.add(prefix + ":" + matcher.group());
        }
    }
}
