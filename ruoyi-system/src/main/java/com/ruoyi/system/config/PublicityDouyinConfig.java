package com.ruoyi.system.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Douyin Open Platform config for publicity module.
 */
@Component
@ConfigurationProperties(prefix = "publicity.douyin")
public class PublicityDouyinConfig {

    private boolean enabled = true;
    private String clientKey;
    private String clientSecret;
    private String redirectUri;
    private String scope;
    private String authUrl;
    private String tokenUrl;
    private String refreshUrl;
    private String userInfoUrl;
    private String videoListUrl;
    private String videoDataUrl;
    private String videoCommentListUrl;
    private String itemCommentListUrl;
    private String commentApiType;
    private String successRedirect;
    private boolean aiEnabled = false;

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getClientKey() {
        return clientKey;
    }

    public void setClientKey(String clientKey) {
        this.clientKey = clientKey;
    }

    public String getClientSecret() {
        return clientSecret;
    }

    public void setClientSecret(String clientSecret) {
        this.clientSecret = clientSecret;
    }

    public String getRedirectUri() {
        return redirectUri;
    }

    public void setRedirectUri(String redirectUri) {
        this.redirectUri = redirectUri;
    }

    public String getScope() {
        return scope;
    }

    public void setScope(String scope) {
        this.scope = scope;
    }

    public String getAuthUrl() {
        return authUrl;
    }

    public void setAuthUrl(String authUrl) {
        this.authUrl = authUrl;
    }

    public String getTokenUrl() {
        return tokenUrl;
    }

    public void setTokenUrl(String tokenUrl) {
        this.tokenUrl = tokenUrl;
    }

    public String getRefreshUrl() {
        return refreshUrl;
    }

    public void setRefreshUrl(String refreshUrl) {
        this.refreshUrl = refreshUrl;
    }

    public String getUserInfoUrl() {
        return userInfoUrl;
    }

    public void setUserInfoUrl(String userInfoUrl) {
        this.userInfoUrl = userInfoUrl;
    }

    public String getVideoListUrl() {
        return videoListUrl;
    }

    public void setVideoListUrl(String videoListUrl) {
        this.videoListUrl = videoListUrl;
    }

    public String getVideoDataUrl() {
        return videoDataUrl;
    }

    public void setVideoDataUrl(String videoDataUrl) {
        this.videoDataUrl = videoDataUrl;
    }

    public String getVideoCommentListUrl() {
        return videoCommentListUrl;
    }

    public void setVideoCommentListUrl(String videoCommentListUrl) {
        this.videoCommentListUrl = videoCommentListUrl;
    }

    public String getItemCommentListUrl() {
        return itemCommentListUrl;
    }

    public void setItemCommentListUrl(String itemCommentListUrl) {
        this.itemCommentListUrl = itemCommentListUrl;
    }

    public String getCommentApiType() {
        return commentApiType;
    }

    public void setCommentApiType(String commentApiType) {
        this.commentApiType = commentApiType;
    }

    public String getSuccessRedirect() {
        return successRedirect;
    }

    public void setSuccessRedirect(String successRedirect) {
        this.successRedirect = successRedirect;
    }

    public boolean isAiEnabled() {
        return aiEnabled;
    }

    public void setAiEnabled(boolean aiEnabled) {
        this.aiEnabled = aiEnabled;
    }
}
