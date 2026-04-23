package com.ruoyi.web.controller.publicity;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.system.domain.publicity.DouyinComment;
import com.ruoyi.system.service.IDouyinCommentService;

@RestController
@RequestMapping("/publicity/douyin/comment")
public class DouyinCommentController extends BaseController {

    @Autowired
    private IDouyinCommentService commentService;

    @PreAuthorize("@ss.hasPermi('publicity:douyin:comment:list')")
    @GetMapping("/list")
    public TableDataInfo list(DouyinComment query) {
        startPage();
        List<DouyinComment> list = commentService.selectDouyinCommentList(query);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('publicity:douyin:comment:sync')")
    @PostMapping("/sync")
    public AjaxResult sync(@RequestParam("accountId") Long accountId,
                           @RequestParam(value = "videoId", required = false) String videoId,
                           @RequestParam(value = "limit", required = false) Integer limit) {
        int count = commentService.syncComments(accountId, videoId, limit);
        return AjaxResult.success(count);
    }
}
