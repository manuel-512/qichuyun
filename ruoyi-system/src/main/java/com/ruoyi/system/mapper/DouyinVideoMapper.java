package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.publicity.DouyinVideo;

public interface DouyinVideoMapper {
    DouyinVideo selectDouyinVideoByVideoId(String videoId);

    List<DouyinVideo> selectDouyinVideoList(DouyinVideo query);

    int upsertDouyinVideo(DouyinVideo video);

    DouyinVideo selectLatestVideoByAccount(String accountId);

    Long sumPlayCount(String accountId);

    Long sumInteractionCount(String accountId);
}
