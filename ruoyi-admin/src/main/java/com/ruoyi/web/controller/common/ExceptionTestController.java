package com.ruoyi.web.controller.common;

import com.ruoyi.common.constant.HttpStatus;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.exception.ServiceException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 异常处理测试示例
 *
 * @author ruoyi
 */
@RestController
@RequestMapping("/test/exception")
public class ExceptionTestController
{
    /**
     * 测试业务异常
     */
    @GetMapping("/business")
    public AjaxResult testBusinessException()
    {
        throw new ServiceException("这是一个业务异常示例", HttpStatus.ERROR);
    }

    /**
     * 测试参数异常
     */
    @GetMapping("/param")
    public AjaxResult testParamException()
    {
        throw new ServiceException("参数错误", HttpStatus.BAD_REQUEST);
    }

    /**
     * 测试未授权异常
     */
    @GetMapping("/unauthorized")
    public AjaxResult testUnauthorizedException()
    {
        throw new ServiceException("未授权访问", HttpStatus.UNAUTHORIZED);
    }
}
