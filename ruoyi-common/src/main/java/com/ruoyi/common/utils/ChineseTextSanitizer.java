package com.ruoyi.common.utils;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.Map;

/**
 * Repairs common mojibake produced when UTF-8 Chinese text is misread as GBK/GB18030.
 */
public final class ChineseTextSanitizer
{
    private static final String SUSPICIOUS_CHARS = "锟鏂闂璇缁鍒閫鐢妗瑙勭瓑銆鈥€";

    private ChineseTextSanitizer()
    {
    }

    public static <T> T sanitizeObject(T value)
    {
        sanitizeObject(value, 0);
        return value;
    }

    @SuppressWarnings("unchecked")
    private static void sanitizeObject(Object value, int depth)
    {
        if (value == null || depth > 5)
        {
            return;
        }
        if (value instanceof String)
        {
            return;
        }
        if (value instanceof Map)
        {
            Map<Object, Object> map = (Map<Object, Object>) value;
            for (Map.Entry<Object, Object> entry : map.entrySet())
            {
                Object raw = entry.getValue();
                if (raw instanceof String)
                {
                    entry.setValue(sanitize((String) raw));
                }
                else
                {
                    sanitizeObject(raw, depth + 1);
                }
            }
            return;
        }
        if (value instanceof Collection)
        {
            for (Object item : (Collection<?>) value)
            {
                sanitizeObject(item, depth + 1);
            }
            return;
        }
        if (value.getClass().isArray())
        {
            Object[] array = (Object[]) value;
            for (Object item : array)
            {
                sanitizeObject(item, depth + 1);
            }
            return;
        }
        if (isLeafType(value.getClass()))
        {
            return;
        }

        Class<?> current = value.getClass();
        while (current != null && current != Object.class)
        {
            Field[] fields = current.getDeclaredFields();
            for (Field field : fields)
            {
                if (Modifier.isStatic(field.getModifiers()) || field.isSynthetic())
                {
                    continue;
                }
                field.setAccessible(true);
                try
                {
                    Object raw = field.get(value);
                    if (raw instanceof String)
                    {
                        field.set(value, sanitize((String) raw));
                    }
                    else
                    {
                        sanitizeObject(raw, depth + 1);
                    }
                }
                catch (IllegalAccessException ignored)
                {
                }
            }
            current = current.getSuperclass();
        }
    }

    public static String sanitize(String value)
    {
        if (StringUtils.isEmpty(value))
        {
            return value;
        }
        String best = value;
        int bestScore = score(value);
        String candidate = value;
        for (int i = 0; i < 2; i++)
        {
            candidate = reinterpretGbkAsUtf8(candidate);
            int candidateScore = score(candidate);
            if (candidateScore > bestScore + 2)
            {
                best = candidate;
                bestScore = candidateScore;
            }
        }
        return best;
    }

    private static boolean isLeafType(Class<?> type)
    {
        return type.isPrimitive()
            || Number.class.isAssignableFrom(type)
            || Boolean.class.isAssignableFrom(type)
            || Character.class.isAssignableFrom(type)
            || java.util.Date.class.isAssignableFrom(type)
            || type.isEnum()
            || type.getName().startsWith("java.time.");
    }

    private static String reinterpretGbkAsUtf8(String value)
    {
        try
        {
            return new String(value.getBytes("GB18030"), StandardCharsets.UTF_8);
        }
        catch (Exception ignored)
        {
            return value;
        }
    }

    private static int score(String value)
    {
        int chinese = 0;
        int suspicious = 0;
        int replacement = 0;
        for (int i = 0; i < value.length(); i++)
        {
            char ch = value.charAt(i);
            if (ch >= 0x4E00 && ch <= 0x9FFF)
            {
                chinese++;
            }
            if (SUSPICIOUS_CHARS.indexOf(ch) >= 0)
            {
                suspicious++;
            }
            if (ch == '\uFFFD' || ch == '?')
            {
                replacement++;
            }
        }
        return chinese * 2 - suspicious * 3 - replacement * 4;
    }
}
