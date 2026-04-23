package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.system.domain.publicity.DouyinHotTopic;

/**
 * 抖音热门话题Service接口
 * @author 阿然
 */
public interface IDouyinHotTopicService {
    /**
     * 查询热门话题列表
     */
    List<DouyinHotTopic> selectHotTopicList(DouyinHotTopic topic);
}
