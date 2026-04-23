package com.ruoyi.system.service.impl;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import org.springframework.stereotype.Service;
import com.ruoyi.system.domain.publicity.DouyinHotTopic;
import com.ruoyi.system.service.IDouyinHotTopicService;

/**
 * 抖音热门话题Service实现
 * @author 阿然
 */
@Service
public class DouyinHotTopicServiceImpl implements IDouyinHotTopicService {

    @Override
    public List<DouyinHotTopic> selectHotTopicList(DouyinHotTopic topic) {
        // 模拟数据，后续对接真实API后替换
        List<DouyinHotTopic> list = new ArrayList<>();

        list.add(createTopic("1001", "企业数字化转型", "商业", 125000000L, 8520, new BigDecimal("98.5"), "rising", new BigDecimal("15.3")));
        list.add(createTopic("1002", "智能制造", "科技", 98000000L, 6340, new BigDecimal("95.2"), "rising", new BigDecimal("12.8")));
        list.add(createTopic("1003", "招商引资", "政务", 87000000L, 5210, new BigDecimal("92.8"), "stable", new BigDecimal("2.1")));
        list.add(createTopic("1004", "产业园区", "商业", 76000000L, 4890, new BigDecimal("89.5"), "rising", new BigDecimal("8.6")));
        list.add(createTopic("1005", "企业服务", "商业", 65000000L, 4120, new BigDecimal("85.3"), "falling", new BigDecimal("-3.2")));
        list.add(createTopic("1006", "创业创新", "创业", 58000000L, 3780, new BigDecimal("82.1"), "stable", new BigDecimal("1.5")));
        list.add(createTopic("1007", "工业互联网", "科技", 52000000L, 3450, new BigDecimal("78.9"), "rising", new BigDecimal("6.7")));
        list.add(createTopic("1008", "供应链管理", "商业", 48000000L, 3120, new BigDecimal("75.6"), "stable", new BigDecimal("0.8")));

        return list;
    }

    private DouyinHotTopic createTopic(String id, String name, String tag, Long views, Integer videos,
                                       BigDecimal score, String trend, BigDecimal rate) {
        DouyinHotTopic topic = new DouyinHotTopic();
        topic.setTopicId(id);
        topic.setTopicName(name);
        topic.setTopicTag(tag);
        topic.setViewCount(views);
        topic.setVideoCount(videos);
        topic.setHeatScore(score);
        topic.setTrendType(trend);
        topic.setTrendRate(rate);
        topic.setCollectTime(new Date());
        return topic;
    }
}
