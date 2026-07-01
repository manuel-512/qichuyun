package com.ruoyi.system.service.impl;

import java.util.List;
import com.ruoyi.common.utils.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.system.mapper.CustomerFolderMapper;
import com.ruoyi.system.domain.CustomerFolder;
import com.ruoyi.system.service.ICustomerFolderService;

/**
 * 客户档案文件夹Service业务层处理
 * 
 * @author 伊甸
 * @date 2026-02-20
 */
@Service
public class CustomerFolderServiceImpl implements ICustomerFolderService 
{
    @Autowired
    private CustomerFolderMapper customerFolderMapper;

    /**
     * 查询客户档案文件夹
     * 
     * @param id 客户档案文件夹主键
     * @return 客户档案文件夹
     */
    @Override
    public CustomerFolder selectCustomerFolderById(Long id)
    {
        return customerFolderMapper.selectCustomerFolderById(id);
    }

    /**
     * 查询客户档案文件夹列表
     * 
     * @param customerFolder 客户档案文件夹
     * @return 客户档案文件夹
     */
    @Override
    public List<CustomerFolder> selectCustomerFolderList(CustomerFolder customerFolder)
    {
        return customerFolderMapper.selectCustomerFolderList(customerFolder);
    }

    /**
     * 新增客户档案文件夹
     * 
     * @param customerFolder 客户档案文件夹
     * @return 结果
     */
    @Override
    public int insertCustomerFolder(CustomerFolder customerFolder)
    {
        customerFolder.setCreateTime(DateUtils.getNowDate());
        return customerFolderMapper.insertCustomerFolder(customerFolder);
    }

    /**
     * 修改客户档案文件夹
     * 
     * @param customerFolder 客户档案文件夹
     * @return 结果
     */
    @Override
    public int updateCustomerFolder(CustomerFolder customerFolder)
    {
        customerFolder.setUpdateTime(DateUtils.getNowDate());
        return customerFolderMapper.updateCustomerFolder(customerFolder);
    }

    /**
     * 批量删除客户档案文件夹
     * 
     * @param ids 需要删除的客户档案文件夹主键
     * @return 结果
     */
    @Override
    public int deleteCustomerFolderByIds(Long[] ids)
    {
        return customerFolderMapper.deleteCustomerFolderByIds(ids);
    }

    /**
     * 删除客户档案文件夹信息
     * 
     * @param id 客户档案文件夹主键
     * @return 结果
     */
    @Override
    public int deleteCustomerFolderById(Long id)
    {
        return customerFolderMapper.deleteCustomerFolderById(id);
    }
}
