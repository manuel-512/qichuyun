package com.ruoyi.common.utils;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 日期提取工具类
 * 从文本中智能识别并提取日期信息
 *
 * @author 阿然
 */
public class DateExtractUtil {

    /**
     * 支持的日期格式正则表达式
     */
    private static final List<DatePattern> DATE_PATTERNS = Arrays.asList(
        // 2026/2/11 或 2026/02/11
        new DatePattern("\\d{4}/\\d{1,2}/\\d{1,2}", "yyyy/M/d"),
        // 2026-2-11 或 2026-02-11
        new DatePattern("\\d{4}-\\d{1,2}-\\d{1,2}", "yyyy-M-d"),
        // 2026.2.11 或 2026.02.11
        new DatePattern("\\d{4}\\.\\d{1,2}\\.\\d{1,2}", "yyyy.M.d"),
        // 2026年2月11日
        new DatePattern("\\d{4}年\\d{1,2}月\\d{1,2}日", "yyyy年M月d日"),
        // 2026年2月11号
        new DatePattern("\\d{4}年\\d{1,2}月\\d{1,2}号", "yyyy年M月d号")
    );

    /**
     * 从文本中提取所有日期(包括绝对日期和相对日期)
     *
     * @param text 文本内容
     * @return 提取到的日期列表,按时间顺序排序
     */
    public static List<Date> extractDates(String text) {
        if (text == null || text.trim().isEmpty()) {
            return Collections.emptyList();
        }

        List<Date> dates = new ArrayList<>();

        // 提取绝对日期
        for (DatePattern pattern : DATE_PATTERNS) {
            Pattern regex = Pattern.compile(pattern.regex);
            Matcher matcher = regex.matcher(text);

            while (matcher.find()) {
                String dateStr = matcher.group();
                try {
                    SimpleDateFormat sdf = new SimpleDateFormat(pattern.format);
                    sdf.setLenient(false);
                    Date date = sdf.parse(dateStr);
                    dates.add(date);
                } catch (ParseException e) {
                    // 解析失败,跳过这个日期
                }
            }
        }

        // 提取相对日期
        Date relativeDate = extractRelativeDate(text);
        if (relativeDate != null) {
            dates.add(relativeDate);
        }

        // 按时间排序
        Collections.sort(dates);

        return dates;
    }

    /**
     * 从文本中提取最新的日期
     *
     * @param text 文本内容
     * @return 最新的日期,如果没有找到则返回null
     */
    public static Date extractLatestDate(String text) {
        List<Date> dates = extractDates(text);
        if (dates.isEmpty()) {
            return null;
        }
        return dates.get(dates.size() - 1);
    }

    /**
     * 从文本中提取相对日期
     */
    private static Date extractRelativeDate(String text) {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);

        // 今天、明天、后天
        if (text.contains("今天")) {
            return cal.getTime();
        }
        if (text.contains("明天")) {
            cal.add(Calendar.DAY_OF_MONTH, 1);
            return cal.getTime();
        }
        if (text.contains("后天")) {
            cal.add(Calendar.DAY_OF_MONTH, 2);
            return cal.getTime();
        }
        if (text.contains("大后天")) {
            cal.add(Calendar.DAY_OF_MONTH, 3);
            return cal.getTime();
        }

        // 本周X
        Pattern thisWeekPattern = Pattern.compile("本周([一二三四五六日天])");
        Matcher thisWeekMatcher = thisWeekPattern.matcher(text);
        if (thisWeekMatcher.find()) {
            String dayStr = thisWeekMatcher.group(1);
            int targetDay = getDayOfWeek(dayStr);
            int currentDay = cal.get(Calendar.DAY_OF_WEEK);
            int diff = targetDay - currentDay;
            cal.add(Calendar.DAY_OF_MONTH, diff);
            return cal.getTime();
        }

        // 下周X
        Pattern nextWeekPattern = Pattern.compile("下周([一二三四五六日天])");
        Matcher nextWeekMatcher = nextWeekPattern.matcher(text);
        if (nextWeekMatcher.find()) {
            String dayStr = nextWeekMatcher.group(1);
            int targetDay = getDayOfWeek(dayStr);
            int currentDay = cal.get(Calendar.DAY_OF_WEEK);
            int diff = targetDay - currentDay + 7;
            cal.add(Calendar.DAY_OF_MONTH, diff);
            return cal.getTime();
        }

        // X天后
        Pattern daysLaterPattern = Pattern.compile("(\\d+)天后");
        Matcher daysLaterMatcher = daysLaterPattern.matcher(text);
        if (daysLaterMatcher.find()) {
            int days = Integer.parseInt(daysLaterMatcher.group(1));
            cal.add(Calendar.DAY_OF_MONTH, days);
            return cal.getTime();
        }

        return null;
    }

    /**
     * 将中文星期转换为Calendar的DAY_OF_WEEK值
     */
    private static int getDayOfWeek(String dayStr) {
        switch (dayStr) {
            case "一": return Calendar.MONDAY;
            case "二": return Calendar.TUESDAY;
            case "三": return Calendar.WEDNESDAY;
            case "四": return Calendar.THURSDAY;
            case "五": return Calendar.FRIDAY;
            case "六": return Calendar.SATURDAY;
            case "日":
            case "天": return Calendar.SUNDAY;
            default: return Calendar.MONDAY;
        }
    }

    /**
     * 日期模式类
     */
    private static class DatePattern {
        String regex;
        String format;

        DatePattern(String regex, String format) {
            this.regex = regex;
            this.format = format;
        }
    }
}
