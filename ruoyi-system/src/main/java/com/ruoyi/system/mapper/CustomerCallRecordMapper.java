package com.ruoyi.system.mapper;

import java.util.List;
import com.ruoyi.system.domain.CustomerCallRecord;

/**
 * 客户通话记录Mapper接口
 *
 * @author ruoyi
 * @date 2026-03-06
 */
public interface CustomerCallRecordMapper
{
    /**
     * 查询客户通话记录
     */
    public CustomerCallRecord selectCustomerCallRecordById(Long id);

    /**
     * 查询客户通话记录列表
     */
    public List<CustomerCallRecord> selectCustomerCallRecordList(CustomerCallRecord customerCallRecord);

    /**
     * 新增客户通话记录
     */
    public int insertCustomerCallRecord(CustomerCallRecord customerCallRecord);

    /**
     * 修改客户通话记录
     */
    public int updateCustomerCallRecord(CustomerCallRecord customerCallRecord);

    /**
     * 删除客户通话记录
     */
    public int deleteCustomerCallRecordById(Long id);

    /**
     * 批量删除客户通话记录
     */
    public int deleteCustomerCallRecordByIds(Long[] ids);
}
