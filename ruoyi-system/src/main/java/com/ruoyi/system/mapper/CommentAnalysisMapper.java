package com.ruoyi.system.mapper;

import com.ruoyi.system.domain.publicity.CommentAnalysis;

public interface CommentAnalysisMapper {
    CommentAnalysis selectByCommentId(String commentId);

    int insertCommentAnalysis(CommentAnalysis analysis);

    int updateCommentAnalysis(CommentAnalysis analysis);

    int countHighIntention(String accountId);
}
