package com.ruoyi.web.controller.system;

import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.system.domain.OperationInteractionRaw;
import com.ruoyi.system.mapper.OperationInteractionRawMapper;

/**
 * 互动数据（评论/私信）Controller
 *
 * @author 阿然
 */
@RestController
@RequestMapping("/system/operation/interaction")
public class OperationInteractionRawController extends BaseController
{
    private final OperationInteractionRawMapper interactionRawMapper;

    public OperationInteractionRawController(OperationInteractionRawMapper interactionRawMapper)
    {
        this.interactionRawMapper = interactionRawMapper;
    }

    /**
     * 查询互动列表（评论/私信）
     */
    @PreAuthorize("@ss.hasPermi('operation:comment:query')")
    @GetMapping("/list")
    public TableDataInfo list(OperationInteractionRaw query)
    {
        startPage();
        List<OperationInteractionRaw> list = interactionRawMapper.selectOperationInteractionRawList(query);
        return getDataTable(list);
    }

    /**
     * 互动总数
     */
    @PreAuthorize("@ss.hasPermi('operation:comment:query')")
    @GetMapping("/count")
    public AjaxResult count(OperationInteractionRaw query)
    {
        return success(interactionRawMapper.countOperationInteractionRaw(query));
    }
}
