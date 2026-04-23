package com.ruoyi.system.service.impl;

import java.util.Date;
import java.util.List;
import org.springframework.stereotype.Service;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.system.config.PublicityDouyinConfig;
import com.ruoyi.system.domain.publicity.DouyinAccount;
import com.ruoyi.system.domain.publicity.DouyinAccountSnapshot;
import com.ruoyi.system.domain.publicity.DouyinAuthToken;
import com.ruoyi.system.mapper.DouyinAccountMapper;
import com.ruoyi.system.mapper.DouyinAccountSnapshotMapper;
import com.ruoyi.system.service.IDouyinAccountService;
import com.ruoyi.system.utils.douyin.DouyinOpenApiClient;

@Service
public class DouyinAccountServiceImpl implements IDouyinAccountService {

    private final DouyinAccountMapper accountMapper;
    private final DouyinAccountSnapshotMapper snapshotMapper;
    private final DouyinOpenApiClient douyinClient;
    private final PublicityDouyinConfig config;

    public DouyinAccountServiceImpl(DouyinAccountMapper accountMapper,
            DouyinAccountSnapshotMapper snapshotMapper,
            DouyinOpenApiClient douyinClient,
            PublicityDouyinConfig config) {
        this.accountMapper = accountMapper;
        this.snapshotMapper = snapshotMapper;
        this.douyinClient = douyinClient;
        this.config = config;
    }

    @Override
    public List<DouyinAccount> selectDouyinAccountList(DouyinAccount query) {
        return accountMapper.selectDouyinAccountList(query);
    }

    @Override
    public DouyinAccount selectDouyinAccountById(Long id) {
        return accountMapper.selectDouyinAccountById(id);
    }

    @Override
    public DouyinAccount saveAuthorizedAccount(DouyinAuthToken token) {
        ensureEnabled();
        if (token == null || StringUtils.isEmpty(token.getAccessToken()) || StringUtils.isEmpty(token.getOpenId())) {
            throw new ServiceException("抖音授权失败：缺少access_token或open_id");
        }
        JSONObject userInfo = douyinClient.getUserInfo(token.getAccessToken(), token.getOpenId());
        String operator = resolveOperator();

        String nickname = readString(userInfo, "nickname", "display_name", "username");
        String avatar = readString(userInfo, "avatar", "avatar_thumb", "avatar_url");
        Long fans = readLong(userInfo, "follower_count", "fans", "fans_count");
        Integer follow = readInt(userInfo, "following_count", "follow_count");
        Integer videoCount = readInt(userInfo, "video_count", "aweme_count");
        Long likeCount = readLong(userInfo, "total_favorited", "favorited_count", "like_count");

        DouyinAccount existed = accountMapper.selectDouyinAccountByAccountId(token.getOpenId());
        Date now = new Date();
        if (existed == null) {
            DouyinAccount account = new DouyinAccount();
            account.setAccountId(token.getOpenId());
            account.setAccountName(StringUtils.isNotEmpty(nickname) ? nickname : token.getOpenId());
            account.setAccountAvatar(avatar);
            account.setFansCount(fans);
            account.setFollowCount(follow);
            account.setVideoCount(videoCount);
            account.setLikeCount(likeCount);
            account.setIsCompany("1");
            account.setStatus("0");
            account.setLastSyncTime(now);
            account.setAccessToken(token.getAccessToken());
            account.setRefreshToken(token.getRefreshToken());
            account.setTokenExpireTime(token.getExpireTime());
            account.setUnionId(token.getUnionId());
            account.setAuthScope(token.getScope());
            account.setAuthorizeTime(now);
            account.setCreateBy(operator);
            account.setUpdateBy(operator);
            accountMapper.insertDouyinAccount(account);
            upsertSnapshot(account, now);
            return account;
        }

        existed.setAccountName(StringUtils.isNotEmpty(nickname) ? nickname : existed.getAccountName());
        existed.setAccountAvatar(avatar);
        existed.setFansCount(fans);
        existed.setFollowCount(follow);
        existed.setVideoCount(videoCount);
        existed.setLikeCount(likeCount);
        existed.setLastSyncTime(now);
        existed.setAccessToken(token.getAccessToken());
        existed.setRefreshToken(token.getRefreshToken());
        existed.setTokenExpireTime(token.getExpireTime());
        existed.setUnionId(token.getUnionId());
        existed.setAuthScope(token.getScope());
        existed.setAuthorizeTime(now);
        existed.setUpdateBy(operator);
        accountMapper.updateDouyinAccount(existed);
        upsertSnapshot(existed, now);
        return existed;
    }

    @Override
    public DouyinAccount syncAccountProfile(Long id) {
        DouyinAccount account = accountMapper.selectDouyinAccountById(id);
        if (account == null) {
            throw new ServiceException("账号不存在");
        }
        ensureEnabled();
        if (StringUtils.isEmpty(account.getAccessToken())) {
            throw new ServiceException("账号未授权或缺少access_token");
        }
        JSONObject userInfo = douyinClient.getUserInfo(account.getAccessToken(), account.getAccountId());
        account.setAccountName(readString(userInfo, "nickname", "display_name", "username", account.getAccountName()));
        account.setAccountAvatar(readString(userInfo, "avatar", "avatar_thumb", "avatar_url", account.getAccountAvatar()));
        account.setFansCount(readLong(userInfo, "follower_count", "fans", "fans_count", account.getFansCount()));
        account.setFollowCount(readInt(userInfo, "following_count", "follow_count", account.getFollowCount()));
        account.setVideoCount(readInt(userInfo, "video_count", "aweme_count", account.getVideoCount()));
        account.setLikeCount(readLong(userInfo, "total_favorited", "favorited_count", "like_count", account.getLikeCount()));
        account.setLastSyncTime(new Date());
        account.setUpdateBy(resolveOperator());
        accountMapper.updateDouyinAccount(account);
        upsertSnapshot(account, new Date());
        return account;
    }

    @Override
    public int refreshToken(Long id) {
        DouyinAccount account = accountMapper.selectDouyinAccountById(id);
        if (account == null) {
            throw new ServiceException("账号不存在");
        }
        ensureEnabled();
        if (StringUtils.isEmpty(account.getRefreshToken())) {
            throw new ServiceException("账号缺少refresh_token");
        }
        DouyinAuthToken token = douyinClient.refreshToken(account.getRefreshToken());
        account.setAccessToken(token.getAccessToken());
        account.setRefreshToken(token.getRefreshToken());
        account.setTokenExpireTime(token.getExpireTime());
        account.setAuthScope(token.getScope());
        account.setUpdateBy(resolveOperator());
        return accountMapper.updateDouyinAccount(account);
    }

    private void upsertSnapshot(DouyinAccount account, Date now) {
        if (account == null || StringUtils.isEmpty(account.getAccountId())) {
            return;
        }
        DouyinAccountSnapshot snapshot = new DouyinAccountSnapshot();
        snapshot.setAccountId(account.getAccountId());
        snapshot.setFansCount(account.getFansCount());
        snapshot.setVideoCount(account.getVideoCount());
        snapshot.setLikeCount(account.getLikeCount());
        snapshot.setSnapshotDate(new java.sql.Date(now.getTime()));

        DouyinAccountSnapshot latest = snapshotMapper.selectRecentSnapshots(account.getAccountId(), 1)
                .stream().findFirst().orElse(null);
        if (latest != null && latest.getFansCount() != null && account.getFansCount() != null) {
            snapshot.setFansIncrease((int) (account.getFansCount() - latest.getFansCount()));
        }
        snapshotMapper.upsertSnapshot(snapshot);
    }

    private void ensureEnabled() {
        if (!config.isEnabled()) {
            throw new ServiceException("抖音配置未启用");
        }
        if (StringUtils.isEmpty(config.getClientKey()) || StringUtils.isEmpty(config.getClientSecret())) {
            throw new ServiceException("抖音Client Key/Secret未配置");
        }
    }

    private String readString(JSONObject json, String key1, String key2, String key3) {
        String v = json.getString(key1);
        if (StringUtils.isEmpty(v)) v = json.getString(key2);
        if (StringUtils.isEmpty(v)) v = json.getString(key3);
        return v;
    }

    private String readString(JSONObject json, String key1, String key2, String key3, String fallback) {
        String v = readString(json, key1, key2, key3);
        return StringUtils.isNotEmpty(v) ? v : fallback;
    }

    private Long readLong(JSONObject json, String key1, String key2, String key3) {
        Long v = json.getLong(key1);
        if (v == null) v = json.getLong(key2);
        if (v == null) v = json.getLong(key3);
        return v;
    }

    private Long readLong(JSONObject json, String key1, String key2, String key3, Long fallback) {
        Long v = readLong(json, key1, key2, key3);
        return v != null ? v : fallback;
    }

    private Integer readInt(JSONObject json, String key1, String key2) {
        Integer v = json.getInteger(key1);
        if (v == null) v = json.getInteger(key2);
        return v;
    }

    private Integer readInt(JSONObject json, String key1, String key2, Integer fallback) {
        Integer v = readInt(json, key1, key2);
        return v != null ? v : fallback;
    }

    private String resolveOperator() {
        try {
            return SecurityUtils.getUsername();
        } catch (Exception ignored) {
            return "system";
        }
    }
}
