package com.ruoyi.system.service.impl;

import java.util.Date;
import java.util.List;
import org.springframework.stereotype.Service;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.common.utils.uuid.UUID;
import com.ruoyi.system.config.PublicityDouyinConfig;
import com.ruoyi.system.domain.AiLlmAnalysisResult;
import com.ruoyi.system.domain.publicity.CommentAnalysis;
import com.ruoyi.system.domain.publicity.DouyinAccount;
import com.ruoyi.system.domain.publicity.DouyinComment;
import com.ruoyi.system.domain.publicity.DouyinVideo;
import com.ruoyi.system.domain.publicity.IntelligentLead;
import com.ruoyi.system.mapper.CommentAnalysisMapper;
import com.ruoyi.system.mapper.DouyinAccountMapper;
import com.ruoyi.system.mapper.DouyinCommentMapper;
import com.ruoyi.system.mapper.DouyinVideoMapper;
import com.ruoyi.system.mapper.IntelligentLeadMapper;
import com.ruoyi.system.service.IAiLlmService;
import com.ruoyi.system.service.IDouyinCommentService;
import com.ruoyi.system.utils.douyin.DouyinOpenApiClient;

@Service
public class DouyinCommentServiceImpl implements IDouyinCommentService {

    private final DouyinAccountMapper accountMapper;
    private final DouyinCommentMapper commentMapper;
    private final DouyinVideoMapper videoMapper;
    private final CommentAnalysisMapper analysisMapper;
    private final IntelligentLeadMapper leadMapper;
    private final DouyinOpenApiClient douyinClient;
    private final PublicityDouyinConfig config;
    private final IAiLlmService aiLlmService;

    public DouyinCommentServiceImpl(DouyinAccountMapper accountMapper,
            DouyinCommentMapper commentMapper,
            DouyinVideoMapper videoMapper,
            CommentAnalysisMapper analysisMapper,
            IntelligentLeadMapper leadMapper,
            DouyinOpenApiClient douyinClient,
            PublicityDouyinConfig config,
            IAiLlmService aiLlmService) {
        this.accountMapper = accountMapper;
        this.commentMapper = commentMapper;
        this.videoMapper = videoMapper;
        this.analysisMapper = analysisMapper;
        this.leadMapper = leadMapper;
        this.douyinClient = douyinClient;
        this.config = config;
        this.aiLlmService = aiLlmService;
    }

    @Override
    public List<DouyinComment> selectDouyinCommentList(DouyinComment query) {
        return commentMapper.selectDouyinCommentList(query);
    }

    @Override
    public int syncComments(Long accountId, String videoId, Integer limit) {
        DouyinAccount account = accountMapper.selectDouyinAccountById(accountId);
        if (account == null) {
            throw new ServiceException("账号不存在");
        }
        ensureEnabled(account);

        String targetVideoId = videoId;
        if (StringUtils.isEmpty(targetVideoId)) {
            DouyinVideo latest = videoMapper.selectLatestVideoByAccount(account.getAccountId());
            if (latest != null) {
                targetVideoId = latest.getVideoId();
            }
        }
        if (StringUtils.isEmpty(targetVideoId)) {
            throw new ServiceException("未找到可同步的视频");
        }

        JSONObject data = douyinClient.getCommentList(account.getAccessToken(), account.getAccountId(),
                targetVideoId, 0L, limit != null ? limit : 50);
        JSONArray list = extractArray(data, "list", "comments", "items");
        if (list == null || list.isEmpty()) {
            return 0;
        }

        String operator = resolveOperator();
        int saved = 0;
        for (int i = 0; i < list.size(); i++) {
            JSONObject item = list.getJSONObject(i);
            DouyinComment comment = toComment(item, account.getAccountId(), targetVideoId, operator);
            if (comment == null) {
                continue;
            }
            DouyinComment existed = commentMapper.selectDouyinCommentByCommentId(comment.getCommentId());
            if (existed == null) {
                commentMapper.insertDouyinComment(comment);
                saved++;
            } else {
                comment.setUpdateBy(operator);
                commentMapper.updateDouyinComment(comment);
            }
            if (config.isAiEnabled()) {
                analyzeIfNeeded(comment, operator);
            }
        }
        return saved;
    }

    private void analyzeIfNeeded(DouyinComment comment, String operator) {
        if (comment == null || !aiLlmService.isAvailable()) {
            return;
        }
        if ("1".equals(comment.getIsAnalyzed())) {
            return;
        }
        AiLlmAnalysisResult result = aiLlmService.analyzeComment(comment.getCommentContent(), "douyin", comment.getUserName());
        if (result == null) {
            return;
        }
        CommentAnalysis analysis = new CommentAnalysis();
        analysis.setCommentId(comment.getCommentId());
        analysis.setIntentionScore(result.getIntentScore());
        analysis.setIntentionLevel(result.getIntentLevel());
        analysis.setSentiment(result.isSpam() ? "negative" : "neutral");
        analysis.setKeywords(result.getKeyDemands() != null ? result.getKeyDemands().toString() : null);
        analysis.setIntentionType(result.getCategory());
        analysis.setAiSummary(result.getSummary());
        analysis.setIsLead(result.getIntentScore() >= 80 ? "1" : "0");
        analysis.setAnalysisTime(new Date());
        analysis.setCreateBy(operator);
        analysis.setUpdateBy(operator);

        CommentAnalysis existed = analysisMapper.selectByCommentId(comment.getCommentId());
        if (existed == null) {
            analysisMapper.insertCommentAnalysis(analysis);
        } else {
            analysisMapper.updateCommentAnalysis(analysis);
        }

        if (result.getIntentScore() >= 80) {
            IntelligentLead lead = new IntelligentLead();
            lead.setLeadNo("DY" + UUID.randomUUID().toString().replace("-", "").substring(0, 12));
            lead.setCommentId(comment.getCommentId());
            lead.setVideoId(comment.getVideoId());
            lead.setUserId(comment.getUserId());
            lead.setUserName(comment.getUserName());
            lead.setUserAvatar(comment.getUserAvatar());
            lead.setIntentionScore(result.getIntentScore());
            lead.setIntentionType(result.getCategory());
            lead.setCommentContent(comment.getCommentContent());
            lead.setAiAnalysis(result.getSummary());
            lead.setLeadStatus("pending");
            lead.setCreateBy(operator);
            lead.setUpdateBy(operator);
            leadMapper.insertIntelligentLead(lead);
        }

        comment.setIsAnalyzed("1");
        comment.setUpdateBy(operator);
        commentMapper.updateDouyinComment(comment);
    }

    private DouyinComment toComment(JSONObject item, String accountId, String videoId, String operator) {
        String commentId = readString(item, "comment_id", "cid", "id");
        if (StringUtils.isEmpty(commentId)) {
            return null;
        }
        DouyinComment comment = new DouyinComment();
        comment.setCommentId(commentId);
        comment.setVideoId(videoId);
        comment.setAccountId(accountId);
        comment.setUserId(readString(item, "user_id", "uid", "open_id"));
        comment.setUserName(readUserField(item, "nickname", "name", "user_name"));
        comment.setUserAvatar(readUserField(item, "avatar", "avatar_thumb", "avatar_url"));
        comment.setCommentContent(readString(item, "content", "comment", "text"));
        comment.setParentCommentId(readString(item, "parent_comment_id", "reply_id", "reply_comment_id"));
        comment.setLikeCount(readInt(item, "digg_count", "like_count"));
        comment.setReplyCount(readInt(item, "reply_count", "reply_total"));

        Long ts = readLong(item, "create_time", "comment_time", "create_timestamp");
        if (ts != null) {
            comment.setCommentTime(new Date(ts * 1000L));
        }
        comment.setIsAnalyzed("0");
        comment.setCollectTime(new Date());
        comment.setCreateBy(operator);
        comment.setUpdateBy(operator);
        return comment;
    }

    private JSONArray extractArray(JSONObject data, String key1, String key2, String key3) {
        if (data == null) {
            return null;
        }
        JSONArray list = data.getJSONArray(key1);
        if (list == null) list = data.getJSONArray(key2);
        if (list == null) list = data.getJSONArray(key3);
        return list;
    }

    private void ensureEnabled(DouyinAccount account) {
        if (!config.isEnabled()) {
            throw new ServiceException("抖音配置未启用");
        }
        if (account == null || StringUtils.isEmpty(account.getAccessToken())) {
            throw new ServiceException("账号未授权");
        }
    }

    private String readString(JSONObject json, String key1, String key2, String key3) {
        if (json == null) {
            return null;
        }
        String v = json.getString(key1);
        if (StringUtils.isEmpty(v)) v = json.getString(key2);
        if (StringUtils.isEmpty(v)) v = json.getString(key3);
        return v;
    }

    private String readUserField(JSONObject json, String key1, String key2, String key3) {
        JSONObject user = json.getJSONObject("user");
        if (user != null) {
            String v = readString(user, key1, key2, key3);
            if (StringUtils.isNotEmpty(v)) {
                return v;
            }
        }
        return readString(json, key1, key2, key3);
    }

    private Integer readInt(JSONObject json, String key1, String key2) {
        if (json == null) return null;
        Integer v = json.getInteger(key1);
        if (v == null) v = json.getInteger(key2);
        return v;
    }

    private Long readLong(JSONObject json, String key1, String key2, String key3) {
        if (json == null) return null;
        Long v = json.getLong(key1);
        if (v == null) v = json.getLong(key2);
        if (v == null) v = json.getLong(key3);
        return v;
    }

    private String resolveOperator() {
        try {
            return SecurityUtils.getUsername();
        } catch (Exception ignored) {
            return "system";
        }
    }
}
