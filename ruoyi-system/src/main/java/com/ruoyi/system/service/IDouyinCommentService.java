package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.system.domain.publicity.DouyinComment;

public interface IDouyinCommentService {
    List<DouyinComment> selectDouyinCommentList(DouyinComment query);

    int syncComments(Long accountId, String videoId, Integer limit);
}
