package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.CustomerFile;

/**
 * 客户档案文件Mapper接口
 *
 * @author 伊甸
 * @date 2026-02-20
 */
public interface CustomerFileMapper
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
     * 删除客户档案文件
     *
     * @param id 客户档案文件主键
     * @return 结果
     */
    public int deleteCustomerFileById(Long id);

    /**
     * 批量删除客户档案文件
     *
     * @param ids 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteCustomerFileByIds(Long[] ids);
}
