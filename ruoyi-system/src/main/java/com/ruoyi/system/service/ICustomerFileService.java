package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.system.domain.CustomerFile;

/**
 * 客户档案文件Service接口
 *
 * @author 伊甸
 * @date 2026-02-20
 */
public interface ICustomerFileService
{
    /**
     * 查询客户档案文件
     *
     * @param id 客户档案文件主键
     * @return 客户档案文件
     */
    public CustomerFile selectCustomerFileById(Long id);

    /**
     * 查询客户档案文件列表
     *
     * @param customerFile 客户档案文件
     * @return 客户档案文件集合
     */
    public List<CustomerFile> selectCustomerFileList(CustomerFile customerFile);

    /**
     * 新增客户档案文件
     *
     * @param customerFile 客户档案文件
     * @return 结果
     */
    public int insertCustomerFile(CustomerFile customerFile);

    /**
     * 修改客户档案文件
     *
     * @param customerFile 客户档案文件
     * @return 结果
     */
    public int updateCustomerFile(CustomerFile customerFile);

    /**
     * 批量删除客户档案文件
     *
     * @param ids 需要删除的客户档案文件主键集合
     * @return 结果
     */
    public int deleteCustomerFileByIds(Long[] ids);

    /**
     * 删除客户档案文件信息
     *
     * @param id 客户档案文件主键
     * @return 结果
     */
    public int deleteCustomerFileById(Long id);
}
