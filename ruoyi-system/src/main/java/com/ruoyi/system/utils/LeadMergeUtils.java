package com.ruoyi.system.utils;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import com.ruoyi.common.utils.StringUtils;

/**
 * 线索归并工具
 *
 * @author 阿然
 */
public class LeadMergeUtils
{
    private static final Pattern PHONE_PATTERN = Pattern.compile("1\\d{10}");
    private static final Pattern WECHAT_PATTERN = Pattern.compile("(?iu)(?:微信|vx|v)[:：\\s]*([a-z0-9_-]{5,20})");
    private static final Pattern COMPANY_PATTERN = Pattern.compile("([\\u4e00-\\u9fa5A-Za-z0-9]{2,40}(?:公司|集团|科技|实业|制造|工业|有限责任公司|股份有限公司))");

    private LeadMergeUtils()
    {
    }

    public static String extractContactKey(String content)
    {
        if (StringUtils.isEmpty(content))
        {
            return null;
        }
        Matcher phoneMatcher = PHONE_PATTERN.matcher(content);
        if (phoneMatcher.find())
        {
            return "phone:" + phoneMatcher.group();
        }

        Matcher wechatMatcher = WECHAT_PATTERN.matcher(content);
        if (wechatMatcher.find())
        {
            return "wechat:" + wechatMatcher.group(1).toLowerCase();
        }
        return null;
    }

    public static String extractCompanyKey(String content)
    {
        if (StringUtils.isEmpty(content))
        {
            return null;
        }
        Matcher matcher = COMPANY_PATTERN.matcher(content);
        if (matcher.find())
        {
            return normalize(matcher.group(1));
        }
        return null;
    }

    public static boolean likelySameLead(String contentA, String contentB)
    {
        String contactA = extractContactKey(contentA);
        String contactB = extractContactKey(contentB);
        if (StringUtils.isNotEmpty(contactA) && contactA.equals(contactB))
        {
            return true;
        }

        String companyA = extractCompanyKey(contentA);
        String companyB = extractCompanyKey(contentB);
        return StringUtils.isNotEmpty(companyA) && companyA.equals(companyB);
    }

    private static String normalize(String text)
    {
        return text == null ? null : text.replaceAll("\\s+", "").toLowerCase();
    }
}
