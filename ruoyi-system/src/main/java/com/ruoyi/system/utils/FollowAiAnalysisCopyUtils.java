package com.ruoyi.system.utils;

import java.util.Date;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.system.domain.CustomerFollowAiAnalysis;

/**
 * 跟进记录AI分析复用工具。
 */
public class FollowAiAnalysisCopyUtils
{
    private FollowAiAnalysisCopyUtils()
    {
    }

    public static CustomerFollowAiAnalysis fromAudioAnalysis(Long followId, String aiAnalysisText)
    {
        if (followId == null || aiAnalysisText == null || aiAnalysisText.trim().isEmpty())
        {
            return null;
        }
        try
        {
            JSONObject raw = JSON.parseObject(aiAnalysisText);
            if (raw == null || raw.isEmpty())
            {
                return null;
            }
            Integer score = raw.getInteger("score");
            if (score == null) score = raw.getInteger("intentScore");
            if (score == null) score = raw.getInteger("intenScore");
            if (score == null)
            {
                return null;
            }

            CustomerFollowAiAnalysis analysis = new CustomerFollowAiAnalysis();
            analysis.setFollowId(followId);
            analysis.setScore(Math.max(0, Math.min(100, score)));
            analysis.setStage(firstNotBlank(raw.getString("stage"), raw.getString("currentStage")));
            analysis.setEmotion(firstNotBlank(raw.getString("emotion"), raw.getString("sentiment")));
            analysis.setKeyInfo(toJsonText(firstNotNull(raw.get("key_info"), raw.get("keyInfo"))));
            analysis.setNextAction(toJsonText(firstNotNull(raw.get("next_action"), raw.get("nextAction"))));
            analysis.setSuggestion(firstNotBlank(raw.getString("suggestion"), raw.getString("advice")));
            analysis.setFromLlm(true);
            analysis.setAnalyzedAt(new Date());
            return analysis;
        }
        catch (Exception e)
        {
            return null;
        }
    }

    private static Object firstNotNull(Object first, Object second)
    {
        return first != null ? first : second;
    }

    private static String firstNotBlank(String first, String second)
    {
        if (first != null && !first.trim().isEmpty())
        {
            return first;
        }
        if (second != null && !second.trim().isEmpty())
        {
            return second;
        }
        return null;
    }

    private static String toJsonText(Object value)
    {
        if (value == null)
        {
            return null;
        }
        if (value instanceof String)
        {
            return (String) value;
        }
        return JSON.toJSONString(value);
    }
}
