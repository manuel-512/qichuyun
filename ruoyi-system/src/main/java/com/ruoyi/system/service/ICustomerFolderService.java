package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.system.domain.CustomerFolder;

/**
 * 客户档案文件夹Service接口
 * 
 * @author 伊甸
 * @date 2026-02-20
 */
public interface ICustomerFolderService 
{
    /**
     * 查询客户档案文件夹
     * 
     * @param id 客户档案文件夹主键
     * @return 客户档案文件夹
     */
    public CustomerFolder selectCustomerFolderById(Long id);

    /**
     * 查询客户档案文件夹列表
     * 
     * @param customerFolder 客户档案文件夹
     * @return 客户档案文件夹集合
     */
    public List<CustomerFolder> selectCustomerFolderList(CustomerFolder customerFolder);

    /**
     * 新增客户档案文件夹
     * 
     * @param customerFolder 客户档案文件夹
     * @return 结果
     */
    public int insertCustomerFolder(CustomerFolder customerFolder);

    /**
     * 修改客户档案文件夹
     * 
     * @param customerFolder 客户档案文件夹
     * @return 结果
     */
    public int updateCustomerFolder(CustomerFolder customerFolder);

    /**
     * 批量删除客户档案文件夹
     * 
     * @param ids 需要删除的客户档案文件夹主键集合
     * @return 结果
     */
    public int deleteCustomerFolderByIds(Long[] ids);

    /**
     * 删除客户档案文件夹信息
     * 
     * @param id 客户档案文件夹主键
     * @return 结果
     */
    public int deleteCustomerFolderById(Long id);
}
