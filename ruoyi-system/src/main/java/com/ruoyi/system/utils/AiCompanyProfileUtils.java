package com.ruoyi.system.utils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 企业画像识别工具
 *
 * @author 阿然
 */
public final class AiCompanyProfileUtils
{
	private static final Pattern COMPANY_PATTERN = Pattern.compile("([\\u4e00-\\u9fa5A-Za-z0-9（）()·\\-]{2,60}(?:公司|集团|科技|制造|实业|贸易|有限公司|股份有限公司))");

	private static final List<String> REGION_HINTS = Arrays.asList(
		"北京", "上海", "广州", "深圳", "杭州", "苏州", "南京", "天津", "重庆", "成都", "武汉", "西安", "青岛", "宁波");

	private static final List<String> INDUSTRY_HINTS = Arrays.asList(
		"汽车", "制造", "机械", "电子", "半导体", "新能源", "化工", "医药", "包装", "物流", "供应链", "工业", "设备");

	private AiCompanyProfileUtils()
	{
	}

	public static List<String> extractCompanyNames(String text)
	{
		if (text == null || text.isEmpty())
		{
			return new ArrayList<>();
		}
		Matcher matcher = COMPANY_PATTERN.matcher(text);
		Set<String> result = new LinkedHashSet<>();
		while (matcher.find())
		{
			String raw = matcher.group(1);
			if (raw != null)
			{
				String value = normalizeCompanyName(raw);
				if (value.length() >= 4 && !isGenericCompanyName(value))
				{
					result.add(value);
				}
			}
		}
		return new ArrayList<>(result);
	}

	public static String normalizeCompanyName(String companyName)
	{
		if (companyName == null)
		{
			return "";
		}
		return companyName.replace("，", "")
			.replace(",", "")
			.replace("。", "")
			.replace(";", "")
			.replace("；", "")
			.replace("“", "")
			.replace("”", "")
			.replace("'", "")
			.replace("\"", "")
			.trim();
	}

	public static String detectRegionHint(String text)
	{
		if (text == null || text.isEmpty())
		{
			return null;
		}
		for (String region : REGION_HINTS)
		{
			if (text.contains(region))
			{
				return region;
			}
		}
		return null;
	}

	public static String detectIndustryHint(String text, String predefinedTags)
	{
		if (predefinedTags != null && !predefinedTags.isEmpty())
		{
			String[] arr = predefinedTags.split(",");
			if (arr.length > 0 && arr[0] != null && !arr[0].isEmpty())
			{
				return arr[0].trim();
			}
		}

		if (text == null || text.isEmpty())
		{
			return null;
		}
		for (String tag : INDUSTRY_HINTS)
		{
			if (text.contains(tag))
			{
				return tag;
			}
		}
		return null;
	}

	public static String calcDisambiguationStatus(String companyName, String regionHint)
	{
		if (companyName == null || companyName.isEmpty())
		{
			return "0";
		}
		if (isGenericCompanyName(companyName))
		{
			return "2";
		}
		if (regionHint != null && !regionHint.isEmpty())
		{
			return "1";
		}
		if (companyName.length() >= 8)
		{
			return "1";
		}
		return "0";
	}

	public static BigDecimal calcConfidence(String companyName, String regionHint, String industryHint)
	{
		double base = 0.55;
		if (companyName != null && companyName.length() >= 8)
		{
			base += 0.15;
		}
		if (regionHint != null && !regionHint.isEmpty())
		{
			base += 0.15;
		}
		if (industryHint != null && !industryHint.isEmpty())
		{
			base += 0.15;
		}
		if (base > 0.99)
		{
			base = 0.99;
		}
		return BigDecimal.valueOf(base).setScale(2, RoundingMode.HALF_UP);
	}

	private static boolean isGenericCompanyName(String name)
	{
		return "我们公司".equals(name) || "贵公司".equals(name) || "本公司".equals(name) || "你们公司".equals(name);
	}
}
