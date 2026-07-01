package com.ruoyi.system.service;

import java.util.List;
import com.ruoyi.system.domain.CustomerArchive;
import com.ruoyi.system.domain.dto.CustomerArchiveTreeDTO;

/**
 * 客户档案Service接口
 *
 * @author 阿然
 */
public interface ICustomerArchiveService {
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
     * 批量删除客户档案
     */
    public int deleteCustomerArchiveByIds(Long[] ids);

    /**
     * 删除客户档案信息
     */
    public int deleteCustomerArchiveById(Long id);

    /**
     * 获取客户档案树状结构（客户-文件两级结构）
     */
    public List<CustomerArchiveTreeDTO> selectCustomerArchiveTree();
}
