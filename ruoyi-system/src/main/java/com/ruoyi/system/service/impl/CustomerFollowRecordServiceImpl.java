package com.ruoyi.system.service.impl;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.system.mapper.CustomerFollowRecordMapper;
import com.ruoyi.system.mapper.CustomerInfoMapper;
import com.ruoyi.system.domain.CustomerFollowRecord;
import com.ruoyi.system.domain.CustomerInfo;
import com.ruoyi.system.domain.dto.FollowRecordListDTO;
import com.ruoyi.system.service.ICustomerFollowRecordService;

/**
 * 客户跟进记录Service业务层处理
 *
 * @author 伊甸
 * @date 2026-02-20
 */
@Service
public class CustomerFollowRecordServiceImpl implements ICustomerFollowRecordService
{
    @Autowired
    private CustomerFollowRecordMapper customerFollowRecordMapper;

    @Autowired
    private CustomerInfoMapper customerInfoMapper;

    /**
     * 查询客户跟进记录
     *
     * @param id 客户跟进记录主键
     * @return 客户跟进记录
     */
    @Override
    public CustomerFollowRecord selectCustomerFollowRecordById(Long id)
    {
        return customerFollowRecordMapper.selectCustomerFollowRecordById(id);
    }

    /**
     * 查询客户跟进记录列表
     *
     * @param customerFollowRecord 客户跟进记录
     * @return 客户跟进记录
     */
    @Override
    public List<CustomerFollowRecord> selectCustomerFollowRecordList(CustomerFollowRecord customerFollowRecord)
    {
        return customerFollowRecordMapper.selectCustomerFollowRecordList(customerFollowRecord);
    }

    /**
     * 新增客户跟进记录
     *
     * @param customerFollowRecord 客户跟进记录
     * @return 结果
     */
    @Override
    @Transactional
    public int insertCustomerFollowRecord(CustomerFollowRecord customerFollowRecord)
    {
        // 插入跟进记录
        int result = customerFollowRecordMapper.insertCustomerFollowRecord(customerFollowRecord);

        // 更新客户信息
        if (result > 0 && customerFollowRecord.getCustomerId() != null) {
            CustomerInfo customer = new CustomerInfo();
            customer.setId(customerFollowRecord.getCustomerId());

            // 更新最后跟进时间
            if (customerFollowRecord.getFollowTime() != null) {
                customer.setLastFollowTime(customerFollowRecord.getFollowTime());
            }

            // 更新客户状态（如果提供）
            if (customerFollowRecord.getCustomerStatus() != null) {
                customer.setCustomerStatus(customerFollowRecord.getCustomerStatus());
            }

            customerInfoMapper.updateCustomerInfo(customer);
        }

        return result;
    }

    /**
     * 修改客户跟进记录，并同步关联字段到客户信息表
     */
    @Override
    @Transactional
    public int updateCustomerFollowRecord(CustomerFollowRecord customerFollowRecord)
    {
        int result = customerFollowRecordMapper.updateCustomerFollowRecord(customerFollowRecord);

        // 同步关联字段到客户信息表
        if (result > 0 && customerFollowRecord.getCustomerId() != null) {
            CustomerInfo customer = new CustomerInfo();
            customer.setId(customerFollowRecord.getCustomerId());

            boolean needUpdate = false;

            // 同步意向度
            if (customerFollowRecord.getIntention() != null) {
                customer.setIntention(customerFollowRecord.getIntention());
                needUpdate = true;
            }

            // 同步下次跟进时间
            if (customerFollowRecord.getNextFollowTime() != null) {
                customer.setNextFollowTime(customerFollowRecord.getNextFollowTime());
                needUpdate = true;
            }

            // 同步客情
            if (customerFollowRecord.getCustomerSituation() != null) {
                customer.setCustomerSituation(customerFollowRecord.getCustomerSituation());
                needUpdate = true;
            }

            // 同步跟进时间到最后跟进时间
            if (customerFollowRecord.getFollowTime() != null) {
                customer.setLastFollowTime(customerFollowRecord.getFollowTime());
                needUpdate = true;
            }

            if (needUpdate) {
                customerInfoMapper.updateCustomerInfo(customer);
            }
        }

        return result;
    }

    /**
     * 批量删除客户跟进记录
     *
     * @param ids 需要删除的客户跟进记录主键
     * @return 结果
     */
    @Override
    public int deleteCustomerFollowRecordByIds(Long[] ids)
    {
        return customerFollowRecordMapper.deleteCustomerFollowRecordByIds(ids);
    }

    /**
     * 删除客户跟进记录信息
     *
     * @param id 客户跟进记录主键
     * @return 结果
     */
    @Override
    public int deleteCustomerFollowRecordById(Long id)
    {
        return customerFollowRecordMapper.deleteCustomerFollowRecordById(id);
    }

    /**
     * 查询最新跟进记录列表（每个客户的最新一条记录）
     *
     * @param customerFollowRecord 客户跟进记录
     * @return 跟进记录列表DTO集合
     */
    @Override
    public List<FollowRecordListDTO> selectLatestFollowRecordList(CustomerFollowRecord customerFollowRecord)
    {
        return customerFollowRecordMapper.selectLatestFollowRecordList(customerFollowRecord);
    }

    /**
     * 根据客户ID查询所有跟进记录
     *
     * @param customerId 客户ID
     * @return 跟进记录列表DTO集合
     */
    @Override
    public List<FollowRecordListDTO> selectFollowRecordListByCustomerId(Long customerId)
    {
        return customerFollowRecordMapper.selectFollowRecordListByCustomerId(customerId);
    }

    /**
     * 查询跟进记录统计数据
     */
    @Override
    public Map<String, Object> selectFollowStatistics()
    {
        Map<String, Object> result = new HashMap<>();
        result.put("totalCount", customerFollowRecordMapper.selectFollowRecordCount());
        result.put("todayCount", customerFollowRecordMapper.selectTodayFollowCount());
        result.put("typeDistribution", customerFollowRecordMapper.selectFollowCountByType());
        return result;
    }

    @Override
    public List<Map<String, Object>> selectDailyMaintenanceRate(int days) {
        return customerFollowRecordMapper.selectDailyMaintenanceRate(days);
    }
}
