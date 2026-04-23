package com.ruoyi.system.domain.publicity;

import java.util.List;

/**
 * Douyin analysis overview payload.
 */
public class DouyinAnalysisOverview {
    private DouyinAccount account;
    private List<DouyinAccountSnapshot> snapshots;
    private List<DouyinVideo> videos;

    public DouyinAccount getAccount() {
        return account;
    }

    public void setAccount(DouyinAccount account) {
        this.account = account;
    }

    public List<DouyinAccountSnapshot> getSnapshots() {
        return snapshots;
    }

    public void setSnapshots(List<DouyinAccountSnapshot> snapshots) {
        this.snapshots = snapshots;
    }

    public List<DouyinVideo> getVideos() {
        return videos;
    }

    public void setVideos(List<DouyinVideo> videos) {
        this.videos = videos;
    }
}
