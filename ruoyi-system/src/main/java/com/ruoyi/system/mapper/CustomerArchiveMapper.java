package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.CustomerArchive;

/**
 * 客户档案Mapper接口
 *
 * @author 阿然
 */
public interface CustomerArchiveMapper {
    /**
     * 查询客户档案
     */
    public CustomerArchive selectCustomerArchiveById(Long id);

    /**
     * 查询客户档案列表
     */
    public List<CustomerArchive> selectCustomerArchiveList(CustomerArchive customerArchive);

    /**
     * 新增客户档案
     */
    public int insertCustomerArchive(CustomerArchive customerArchive);

    /**
     * 修改客户档案
     */
    public int updateCustomerArchive(CustomerArchive customerArchive);

    /**
     * 删除客户档案
     */
    public int deleteCustomerArchiveById(Long id);

    /**
     * 批量删除客户档案
     */
    public int deleteCustomerArchiveByIds(Long[] ids);
}
