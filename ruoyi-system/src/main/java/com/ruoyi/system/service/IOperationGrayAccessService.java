package com.ruoyi.system.service;

/**
 * 运营模块灰度访问控制Service
 */
public interface IOperationGrayAccessService
{
    /**
     * 校验指定用户是否允许访问运营模块
     */
    void checkAccess(String username);
}
