package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.OperationContentPost;

/**
 * 内容主数据Mapper
 *
 * @author 阿然
 */
public interface OperationContentPostMapper
{
    /**
     * 按渠道账号+平台内容ID查询
     */
    public OperationContentPost selectByAccountAndPostId(Long channelAccountId, String platformPostId);

    /**
     * 新增内容数据
     */
    public int insertOperationContentPost(OperationContentPost post);

    /**
     * 更新内容数据
     */
    public int updateOperationContentPost(OperationContentPost post);

    /**
     * 查询内容列表（支持条件筛选）
     */
    public List<OperationContentPost> selectOperationContentPostList(OperationContentPost query);

    /**
     * 查询内容总数
     */
    public int countOperationContentPost(OperationContentPost query);

    /**
     * 按拉取批次号查询账号ID列表
     */
    public List<Long> selectAccountIdsByBatchNo(String pullBatchNo);
}
