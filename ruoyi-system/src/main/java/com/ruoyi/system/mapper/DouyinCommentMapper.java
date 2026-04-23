package com.ruoyi.system.mapper;

import java.util.Date;
import java.util.List;
import com.ruoyi.system.domain.publicity.DouyinComment;

public interface DouyinCommentMapper {
    DouyinComment selectDouyinCommentByCommentId(String commentId);

    List<DouyinComment> selectDouyinCommentList(DouyinComment query);

    int insertDouyinComment(DouyinComment comment);

    int updateDouyinComment(DouyinComment comment);

    int countByAccount(String accountId);

    int countByAccountAndDateRange(String accountId, Date beginTime, Date endTime);
}
