package com.ruoyi.common.utils;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 星座计算工具。
 */
public class ConstellationUtils {
    private static final Pattern BIRTH_DATE_PATTERN = Pattern.compile(
        "^(\\d{4})\\s*(?:[-/.年])\\s*(\\d{1,2})\\s*(?:[-/.月])\\s*(\\d{1,2})\\s*(?:日)?(?:\\s+.*)?$"
    );

    private ConstellationUtils() {
    }

    public static String resolve(String birthDate) {
        int[] monthDay = parseMonthDay(birthDate);
        if (monthDay == null) {
            return null;
        }
        return resolve(monthDay[0], monthDay[1]);
    }

    private static int[] parseMonthDay(String birthDate) {
        if (StringUtils.isEmpty(birthDate)) {
            return null;
        }

        Matcher matcher = BIRTH_DATE_PATTERN.matcher(birthDate.trim());
        if (!matcher.matches()) {
            return null;
        }

        int year = Integer.parseInt(matcher.group(1));
        int month = Integer.parseInt(matcher.group(2));
        int day = Integer.parseInt(matcher.group(3));

        try {
            LocalDate.of(year, month, day);
            return new int[] { month, day };
        } catch (DateTimeException e) {
            return null;
        }
    }

    private static String resolve(int month, int day) {
        int monthDay = month * 100 + day;
        if (monthDay >= 120 && monthDay <= 218) return "水瓶座";
        if (monthDay >= 219 && monthDay <= 320) return "双鱼座";
        if (monthDay >= 321 && monthDay <= 419) return "白羊座";
        if (monthDay >= 420 && monthDay <= 520) return "金牛座";
        if (monthDay >= 521 && monthDay <= 621) return "双子座";
        if (monthDay >= 622 && monthDay <= 722) return "巨蟹座";
        if (monthDay >= 723 && monthDay <= 822) return "狮子座";
        if (monthDay >= 823 && monthDay <= 922) return "处女座";
        if (monthDay >= 923 && monthDay <= 1023) return "天秤座";
        if (monthDay >= 1024 && monthDay <= 1122) return "天蝎座";
        if (monthDay >= 1123 && monthDay <= 1221) return "射手座";
        return "摩羯座";
    }
}
