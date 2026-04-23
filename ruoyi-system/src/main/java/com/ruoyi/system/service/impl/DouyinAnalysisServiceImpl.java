package com.ruoyi.system.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Date;
import java.util.List;
import org.springframework.stereotype.Service;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.system.config.PublicityDouyinConfig;
import com.ruoyi.system.domain.publicity.ConversionFunnel;
import com.ruoyi.system.domain.publicity.DouyinAccount;
import com.ruoyi.system.domain.publicity.DouyinAccountSnapshot;
import com.ruoyi.system.domain.publicity.DouyinAnalysisOverview;
import com.ruoyi.system.domain.publicity.DouyinVideo;
import com.ruoyi.system.mapper.CommentAnalysisMapper;
import com.ruoyi.system.mapper.ConversionFunnelMapper;
import com.ruoyi.system.mapper.DouyinAccountMapper;
import com.ruoyi.system.mapper.DouyinAccountSnapshotMapper;
import com.ruoyi.system.mapper.DouyinCommentMapper;
import com.ruoyi.system.mapper.DouyinVideoMapper;
import com.ruoyi.system.mapper.IntelligentLeadMapper;
import com.ruoyi.system.service.IDouyinAnalysisService;
import com.ruoyi.system.utils.douyin.DouyinOpenApiClient;

@Service
public class DouyinAnalysisServiceImpl implements IDouyinAnalysisService {

    private final DouyinAccountMapper accountMapper;
    private final DouyinAccountSnapshotMapper snapshotMapper;
    private final DouyinVideoMapper videoMapper;
    private final DouyinCommentMapper commentMapper;
    private final CommentAnalysisMapper analysisMapper;
    private final IntelligentLeadMapper leadMapper;
    private final ConversionFunnelMapper funnelMapper;
    private final DouyinOpenApiClient douyinClient;
    private final PublicityDouyinConfig config;

    public DouyinAnalysisServiceImpl(DouyinAccountMapper accountMapper,
            DouyinAccountSnapshotMapper snapshotMapper,
            DouyinVideoMapper videoMapper,
            DouyinCommentMapper commentMapper,
            CommentAnalysisMapper analysisMapper,
            IntelligentLeadMapper leadMapper,
            ConversionFunnelMapper funnelMapper,
            DouyinOpenApiClient douyinClient,
            PublicityDouyinConfig config) {
        this.accountMapper = accountMapper;
        this.snapshotMapper = snapshotMapper;
        this.videoMapper = videoMapper;
        this.commentMapper = commentMapper;
        this.analysisMapper = analysisMapper;
        this.leadMapper = leadMapper;
        this.funnelMapper = funnelMapper;
        this.douyinClient = douyinClient;
        this.config = config;
    }

    @Override
    public DouyinAnalysisOverview getOverview(Long accountId) {
        DouyinAccount account = accountMapper.selectDouyinAccountById(accountId);
        if (account == null) {
            throw new ServiceException("账号不存在");
        }
        DouyinAnalysisOverview overview = new DouyinAnalysisOverview();
        overview.setAccount(account);
        List<DouyinAccountSnapshot> snapshots = snapshotMapper.selectRecentSnapshots(account.getAccountId(), 14);
        overview.setSnapshots(snapshots);

        DouyinVideo query = new DouyinVideo();
        query.setAccountId(account.getAccountId());
        List<DouyinVideo> videos = videoMapper.selectDouyinVideoList(query);
        overview.setVideos(videos);
        return overview;
    }

    @Override
    public ConversionFunnel getConversion(Long accountId, Date beginDate, Date endDate) {
        DouyinAccount account = accountMapper.selectDouyinAccountById(accountId);
        if (account == null) {
            throw new ServiceException("账号不存在");
        }
        List<ConversionFunnel> list = funnelMapper.selectByAccountAndDateRange(account.getAccountId(), beginDate, endDate);
        if (list != null && !list.isEmpty()) {
            return list.get(0);
        }
        return rebuildConversion(accountId);
    }

    @Override
    public ConversionFunnel rebuildConversion(Long accountId) {
        DouyinAccount account = accountMapper.selectDouyinAccountById(accountId);
        if (account == null) {
            throw new ServiceException("账号不存在");
        }
        String accId = account.getAccountId();
        long viewCount = safeLong(videoMapper.sumPlayCount(accId));
        long interactionCount = safeLong(videoMapper.sumInteractionCount(accId));
        int commentCount = commentMapper.countByAccount(accId);
        int highIntent = analysisMapper.countHighIntention(accId);
        int leadCount = leadMapper.countByStatusAndAccount(null, accId);
        int convertedCount = leadMapper.countByStatusAndAccount("converted", accId);

        ConversionFunnel funnel = new ConversionFunnel();
        funnel.setAccountId(accId);
        funnel.setStatDate(new java.sql.Date(System.currentTimeMillis()));
        funnel.setViewCount(viewCount);
        funnel.setInteractionCount(interactionCount);
        funnel.setCommentCount(commentCount);
        funnel.setHighIntentionCount(highIntent);
        funnel.setLeadCount(leadCount);
        funnel.setConvertedCount(convertedCount);

        funnel.setViewToInteractionRate(rate(interactionCount, viewCount));
        funnel.setInteractionToCommentRate(rate(commentCount, interactionCount));
        funnel.setCommentToLeadRate(rate(leadCount, commentCount));
        funnel.setLeadToConvertedRate(rate(convertedCount, leadCount));
        funnel.setOverallConversionRate(rate(convertedCount, viewCount));

        funnelMapper.upsertConversionFunnel(funnel);
        return funnel;
    }

    @Override
    public DouyinAnalysisOverview syncAll(Long accountId) {
        DouyinAccount account = accountMapper.selectDouyinAccountById(accountId);
        if (account == null) {
            throw new ServiceException("账号不存在");
        }
        ensureEnabled(account);
        syncVideos(account);
        rebuildConversion(accountId);
        return getOverview(accountId);
    }

    private void syncVideos(DouyinAccount account) {
        JSONObject data = douyinClient.getVideoList(account.getAccessToken(), account.getAccountId(), 0L, 20);
        JSONArray items = extractArray(data, "list", "item_list", "items");
        if (items == null) {
            return;
        }
        String operator = resolveOperator();
        for (int i = 0; i < items.size(); i++) {
            JSONObject item = items.getJSONObject(i);
            DouyinVideo video = new DouyinVideo();
            video.setVideoId(readString(item, "video_id", "item_id", "aweme_id"));
            if (StringUtils.isEmpty(video.getVideoId())) {
                continue;
            }
            video.setAccountId(account.getAccountId());
            video.setTitle(readString(item, "title", "desc", "video_title"));
            video.setCoverUrl(readString(item, "cover", "cover_url", "cover_image"));
            video.setVideoUrl(readString(item, "video_url", "play_url", "share_url"));

            JSONObject stats = item.getJSONObject("statistics");
            if (stats == null) {
                stats = item.getJSONObject("stat");
            }
            if (stats != null) {
                video.setPlayCount(readLong(stats, "play_count", "play_cnt", "play"));
                video.setLikeCount(readLong(stats, "digg_count", "like_count", "favorited_count"));
                video.setCommentCount(readInt(stats, "comment_count", "comment_cnt"));
                video.setShareCount(readInt(stats, "share_count", "share_cnt"));
                video.setCollectCount(readInt(stats, "collect_count", "collect_cnt"));
            }

            Long publishTs = readLong(item, "create_time", "publish_time", "create_timestamp");
            if (publishTs != null) {
                video.setPublishTime(new Date(publishTs * 1000L));
            }
            video.setCollectTime(new Date());
            video.setCreateBy(operator);
            video.setUpdateBy(operator);
            videoMapper.upsertDouyinVideo(video);
        }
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

    private long safeLong(Long value) {
        return value == null ? 0L : value;
    }

    private BigDecimal rate(long numerator, long denominator) {
        if (denominator <= 0) {
            return BigDecimal.ZERO;
        }
        return BigDecimal.valueOf(numerator * 100.0 / denominator).setScale(2, RoundingMode.HALF_UP);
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

    private Long readLong(JSONObject json, String key1, String key2, String key3) {
        if (json == null) {
            return null;
        }
        Long v = json.getLong(key1);
        if (v == null) v = json.getLong(key2);
        if (v == null) v = json.getLong(key3);
        return v;
    }

    private Integer readInt(JSONObject json, String key1, String key2) {
        if (json == null) {
            return null;
        }
        Integer v = json.getInteger(key1);
        if (v == null) v = json.getInteger(key2);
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
