package com.ruoyi.system.service.impl;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.system.mapper.CustomerCallRecordMapper;
import com.ruoyi.system.domain.CustomerCallRecord;
import com.ruoyi.system.service.ICustomerCallRecordService;
import com.ruoyi.system.service.ICustomerAiService;

/**
 * 客户通话记录Service业务层处理
 *
 * @author ruoyi
 * @date 2026-03-06
 */
@Service
public class CustomerCallRecordServiceImpl implements ICustomerCallRecordService
{
    @Autowired
    private CustomerCallRecordMapper customerCallRecordMapper;

    @Autowired
    private ICustomerAiService customerAiService;

    @Override
    public CustomerCallRecord selectCustomerCallRecordById(Long id)
    {
        return customerCallRecordMapper.selectCustomerCallRecordById(id);
    }

    @Override
    public List<CustomerCallRecord> selectCustomerCallRecordList(CustomerCallRecord customerCallRecord)
    {
        return customerCallRecordMapper.selectCustomerCallRecordList(customerCallRecord);
    }

    @Override
    public int insertCustomerCallRecord(CustomerCallRecord customerCallRecord)
    {
        return customerCallRecordMapper.insertCustomerCallRecord(customerCallRecord);
    }

    @Override
    public int updateCustomerCallRecord(CustomerCallRecord customerCallRecord)
    {
        return customerCallRecordMapper.updateCustomerCallRecord(customerCallRecord);
    }

    @Override
    public int deleteCustomerCallRecordByIds(Long[] ids)
    {
        return customerCallRecordMapper.deleteCustomerCallRecordByIds(ids);
    }

    @Override
    public int deleteCustomerCallRecordById(Long id)
    {
        return customerCallRecordMapper.deleteCustomerCallRecordById(id);
    }

    @Override
    public CustomerCallRecord analyzeCallContent(Long id)
    {
        CustomerCallRecord record = customerCallRecordMapper.selectCustomerCallRecordById(id);
        if (record == null || record.getCallContent() == null || record.getCallContent().isEmpty()) {
            return record;
        }

        // 调用AI分析
        JSONObject analysis = customerAiService.analyzeCallContent(
            record.getCustomerId(),
            record.getCallContent()
        );

        // 更新分析结果
        record.setAiAnalysis(analysis.toJSONString());
        record.setFromLlm(1);
        customerCallRecordMapper.updateCustomerCallRecord(record);

        return record;
    }
}
