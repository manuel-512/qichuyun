package com.ruoyi.web.controller.publicity;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.system.domain.publicity.DouyinHotTopic;
import com.ruoyi.system.service.IDouyinHotTopicService;

/**
 * 抖音热门话题Controller
 * @author 阿然
 */
@RestController
@RequestMapping("/publicity/douyin/topic")
public class DouyinHotTopicController extends BaseController {

    @Autowired
    private IDouyinHotTopicService topicService;

    /**
     * 查询热门话题列表
     */
    @GetMapping("/list")
    public TableDataInfo list(DouyinHotTopic topic) {
        startPage();
        List<DouyinHotTopic> list = topicService.selectHotTopicList(topic);
        return getDataTable(list);
    }
}
