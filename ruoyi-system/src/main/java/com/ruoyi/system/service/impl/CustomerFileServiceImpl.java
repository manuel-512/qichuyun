package com.ruoyi.system.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.system.mapper.CustomerFileMapper;
import com.ruoyi.system.domain.CustomerFile;
import com.ruoyi.system.service.ICustomerFileService;

/**
 * 客户档案文件Service业务层处理
 *
 * @author 伊甸
 * @date 2026-02-20
 */
@Service
public class CustomerFileServiceImpl implements ICustomerFileService
{
    @Autowired
    private CustomerFileMapper customerFileMapper;

    /**
     * 查询客户档案文件
     *
     * @param id 客户档案文件主键
     * @return 客户档案文件
     */
    @Override
    public CustomerFile selectCustomerFileById(Long id)
    {
        return customerFileMapper.selectCustomerFileById(id);
    }

    /**
     * 查询客户档案文件列表
     *
     * @param customerFile 客户档案文件
     * @return 客户档案文件
     */
    @Override
    public List<CustomerFile> selectCustomerFileList(CustomerFile customerFile)
    {
        return customerFileMapper.selectCustomerFileList(customerFile);
    }

    /**
     * 新增客户档案文件
     *
     * @param customerFile 客户档案文件
     * @return 结果
     */
    @Override
    public int insertCustomerFile(CustomerFile customerFile)
    {
        return customerFileMapper.insertCustomerFile(customerFile);
    }

    /**
     * 修改客户档案文件
     *
     * @param customerFile 客户档案文件
     * @return 结果
     */
    @Override
    public int updateCustomerFile(CustomerFile customerFile)
    {
        return customerFileMapper.updateCustomerFile(customerFile);
    }

    /**
     * 批量删除客户档案文件
     *
     * @param ids 需要删除的客户档案文件主键
     * @return 结果
     */
    @Override
    public int deleteCustomerFileByIds(Long[] ids)
    {
        return customerFileMapper.deleteCustomerFileByIds(ids);
    }

    /**
     * 删除客户档案文件信息
     *
     * @param id 客户档案文件主键
     * @return 结果
     */
    @Override
    public int deleteCustomerFileById(Long id)
    {
        return customerFileMapper.deleteCustomerFileById(id);
    }
}
