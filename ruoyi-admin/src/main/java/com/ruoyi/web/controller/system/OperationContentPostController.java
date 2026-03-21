package com.ruoyi.web.controller.system;

import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.system.domain.OperationContentPost;
import com.ruoyi.system.mapper.OperationContentPostMapper;

/**
 * 内容数据Controller
 *
 * @author 阿然
 */
@RestController
@RequestMapping("/system/operation/content")
public class OperationContentPostController extends BaseController
{
    private final OperationContentPostMapper contentPostMapper;

    public OperationContentPostController(OperationContentPostMapper contentPostMapper)
    {
        this.contentPostMapper = contentPostMapper;
    }

    /**
     * 查询内容列表
     */
    @PreAuthorize("@ss.hasPermi('operation:content:query')")
    @GetMapping("/list")
    public TableDataInfo list(OperationContentPost query)
    {
        startPage();
        List<OperationContentPost> list = contentPostMapper.selectOperationContentPostList(query);
        return getDataTable(list);
    }

    /**
     * 内容统计（总数）
     */
    @PreAuthorize("@ss.hasPermi('operation:content:query')")
    @GetMapping("/count")
    public AjaxResult count(OperationContentPost query)
    {
        return success(contentPostMapper.countOperationContentPost(query));
    }
}
