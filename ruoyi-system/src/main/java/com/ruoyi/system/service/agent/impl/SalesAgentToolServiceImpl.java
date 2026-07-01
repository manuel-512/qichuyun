package com.ruoyi.system.service.agent.impl;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.domain.AudioAnalysisRecord;
import com.ruoyi.system.domain.CustomerAiAnalysis;
import com.ruoyi.system.domain.CustomerFollowRecord;
import com.ruoyi.system.domain.CustomerInfo;
import com.ruoyi.system.domain.TodoTask;
import com.ruoyi.system.mapper.AudioAnalysisMapper;
import com.ruoyi.system.mapper.CustomerAiAnalysisMapper;
import com.ruoyi.system.mapper.CustomerFollowRecordMapper;
import com.ruoyi.system.mapper.CustomerInfoMapper;
import com.ruoyi.system.mapper.TodoTaskMapper;
import com.ruoyi.system.service.agent.ISalesAgentToolService;
import com.ruoyi.system.service.helper.CustomerVisibilityHelper;

/**
 * Read-only tool layer for sales follow Agent.
 */
@Service
public class SalesAgentToolServiceImpl implements ISalesAgentToolService
{
    @Autowired
    private CustomerInfoMapper customerInfoMapper;

    @Autowired
    private CustomerFollowRecordMapper followRecordMapper;

    @Autowired
    private CustomerAiAnalysisMapper customerAiAnalysisMapper;

    @Autowired
    private AudioAnalysisMapper audioAnalysisMapper;

    @Autowired
    private TodoTaskMapper todoTaskMapper;

    @Autowired
    private CustomerVisibilityHelper customerVisibilityHelper;

    @Override
    public Map<String, Object> queryCustomer(Long customerId)
    {
        CustomerInfo customer = loadAccessibleCustomer(customerId);
        return toCustomerMap(customer);
    }

    @Override
    public List<Map<String, Object>> searchCustomers(String keyword, int limit)
    {
        String normalized = normalizeKeyword(keyword);
        if (isBlank(normalized))
        {
            return listAccessibleCustomers(limit);
        }
        Map<Long, CustomerInfo> matchedCustomers = new LinkedHashMap<>();
        for (String searchKeyword : buildCustomerSearchKeywords(normalized))
        {
            CustomerInfo query = new CustomerInfo();
            query.setSearchKeyword(searchKeyword);
            customerVisibilityHelper.applyScopedCustomerFilter(query);
            for (CustomerInfo customer : safeList(customerInfoMapper.selectCustomerInfoList(query)))
            {
                if (customer != null && customer.getId() != null)
                {
                    matchedCustomers.putIfAbsent(customer.getId(), customer);
                }
            }
        }
        List<CustomerInfo> customers = new ArrayList<>(matchedCustomers.values());
        customers.sort((left, right) -> compareCustomerMatch(left, right, normalized));
        List<Map<String, Object>> data = new ArrayList<>();
        for (CustomerInfo customer : customers)
        {
            if (customer == null || customer.getId() == null)
            {
                continue;
            }
            if (data.size() >= normalizeLimit(limit))
            {
                break;
            }
            data.add(toCustomerMap(customer));
        }
        return data;
    }

    private List<Map<String, Object>> listAccessibleCustomers(int limit)
    {
        CustomerInfo query = new CustomerInfo();
        customerVisibilityHelper.applyScopedCustomerFilter(query);
        List<CustomerInfo> customers = safeList(customerInfoMapper.selectCustomerInfoList(query));
        customers.sort(Comparator.comparing(CustomerInfo::getLastFollowTime,
                Comparator.nullsLast(Comparator.reverseOrder())));
        List<Map<String, Object>> data = new ArrayList<>();
        for (CustomerInfo customer : customers)
        {
            if (customer == null || customer.getId() == null)
            {
                continue;
            }
            if (data.size() >= normalizeLimit(limit))
            {
                break;
            }
            data.add(toCustomerMap(customer));
        }
        return data;
    }

    private Map<String, Object> toCustomerMap(CustomerInfo customer)
    {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", customer.getId());
        data.put("customerName", customer.getCustomerName());
        data.put("customerStatus", customer.getCustomerStatus());
        data.put("intention", customer.getIntention());
        data.put("industryType", customer.getIndustryType());
        data.put("mainProducts", customer.getMainProducts());
        data.put("outputValue", customer.getOutputValue());
        data.put("area", customer.getArea());
        data.put("requiredArea", customer.getRequiredArea());
        data.put("painPoints", customer.getPainPoints());
        data.put("customerSituation", customer.getCustomerSituation());
        data.put("ownerId", customer.getOwnerId());
        data.put("ownerName", customer.getOwnerName());
        data.put("follower", customer.getFollower());
        data.put("lastFollowTime", customer.getLastFollowTime());
        data.put("nextFollowTime", customer.getNextFollowTime());
        data.put("isInPool", customer.getIsInPool());
        data.put("poolTime", customer.getPoolTime());
        data.put("daysSinceLastFollow", customer.getDaysSinceLastFollow());
        return data;
    }

    @Override
    public List<Map<String, Object>> queryRecentFollows(Long customerId, int limit)
    {
        loadAccessibleCustomer(customerId);
        CustomerFollowRecord query = new CustomerFollowRecord();
        query.setCustomerId(customerId);
        List<CustomerFollowRecord> records = safeList(followRecordMapper.selectCustomerFollowRecordList(query));
        records.sort(Comparator.comparing(CustomerFollowRecord::getFollowTime,
                Comparator.nullsLast(Comparator.reverseOrder())));

        List<Map<String, Object>> data = new ArrayList<>();
        for (CustomerFollowRecord record : records)
        {
            if (data.size() >= normalizeLimit(limit)) break;
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", record.getId());
            item.put("customerId", record.getCustomerId());
            item.put("followType", record.getFollowType());
            item.put("followContent", record.getFollowContent());
            item.put("customerSituation", record.getCustomerSituation());
            item.put("nextFollowTime", record.getNextFollowTime());
            item.put("followBy", record.getFollowBy());
            item.put("followerSnapshot", record.getFollowerSnapshot());
            item.put("followTime", record.getFollowTime());
            item.put("customerStatus", record.getCustomerStatus());
            item.put("intention", record.getIntention());
            data.add(item);
        }
        return data;
    }

    @Override
    public Map<String, Object> queryCustomerAi(Long customerId)
    {
        loadAccessibleCustomer(customerId);
        CustomerAiAnalysis analysis = customerAiAnalysisMapper.selectByCustomerId(customerId);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("exists", analysis != null);
        if (analysis == null)
        {
            return data;
        }
        data.put("customerId", analysis.getCustomerId());
        data.put("aiScore", analysis.getAiScore());
        data.put("aiLevel", analysis.getAiLevel());
        data.put("currentLevelDays", analysis.getCurrentLevelDays());
        data.put("levelReason", analysis.getLevelReason());
        data.put("riskLevel", analysis.getRiskLevel());
        data.put("riskReason", analysis.getRiskReason());
        data.put("tags", analysis.getTags());
        data.put("suggestion", analysis.getSuggestion());
        data.put("fromLlm", analysis.getFromLlm());
        data.put("analyzedAt", analysis.getAnalyzedAt());
        return data;
    }

    @Override
    public List<Map<String, Object>> queryRecentAudioSummaries(Long customerId, int limit)
    {
        loadAccessibleCustomer(customerId);
        AudioAnalysisRecord query = new AudioAnalysisRecord();
        query.setCustomerId(customerId);
        List<AudioAnalysisRecord> records = safeList(audioAnalysisMapper.selectAudioAnalysisRecordList(query));
        records.sort(Comparator.comparing(AudioAnalysisRecord::getCreateTime,
                Comparator.nullsLast(Comparator.reverseOrder())));

        List<Map<String, Object>> data = new ArrayList<>();
        for (AudioAnalysisRecord record : records)
        {
            if (data.size() >= normalizeLimit(limit)) break;
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", record.getId());
            item.put("customerId", record.getCustomerId());
            item.put("userId", record.getUserId());
            item.put("userName", record.getUserName());
            item.put("summary", record.getSummary());
            item.put("aiAnalysis", record.getAiAnalysis());
            item.put("duration", record.getDuration());
            item.put("status", record.getStatus());
            item.put("progress", record.getProgress());
            item.put("syncedToFollow", record.getSyncedToFollow());
            item.put("syncedFollowId", record.getSyncedFollowId());
            item.put("createTime", record.getCreateTime());
            data.add(item);
        }
        return data;
    }

    @Override
    public Map<String, Object> queryExistingTodo(Long userId, String businessType, Long businessId)
    {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("exists", false);
        if (userId == null || isBlank(businessType) || businessId == null)
        {
            return data;
        }
        TodoTask query = new TodoTask();
        query.setUserId(userId);
        query.setBusinessType(businessType);
        List<TodoTask> todos = safeList(todoTaskMapper.selectTodoTaskList(query));
        for (TodoTask todo : todos)
        {
            if (!businessId.equals(todo.getBusinessId()))
            {
                continue;
            }
            data.put("exists", true);
            data.put("id", todo.getId());
            data.put("title", todo.getTitle());
            data.put("content", todo.getContent());
            data.put("status", todo.getStatus());
            data.put("priority", todo.getPriority());
            data.put("isRead", todo.getIsRead());
            data.put("lastRemindTime", todo.getLastRemindTime());
            data.put("createTime", todo.getCreateTime());
            return data;
        }
        return data;
    }

    private CustomerInfo loadAccessibleCustomer(Long customerId)
    {
        if (customerId == null)
        {
            throw new ServiceException("\u5ba2\u6237ID\u4e0d\u80fd\u4e3a\u7a7a");
        }
        CustomerInfo customer = customerInfoMapper.selectCustomerInfoById(customerId);
        if (customer == null)
        {
            throw new ServiceException("\u5ba2\u6237\u4e0d\u5b58\u5728");
        }
        if (!customerVisibilityHelper.canAccessCustomer(customer))
        {
            throw new ServiceException("\u65e0\u6743\u8bbf\u95ee\u8be5\u5ba2\u6237");
        }
        return customer;
    }

    private int normalizeLimit(int limit)
    {
        if (limit <= 0) return 5;
        return Math.min(limit, 20);
    }

    private <T> List<T> safeList(List<T> list)
    {
        return list == null ? Collections.emptyList() : list;
    }

    private boolean isBlank(String value)
    {
        return value == null || value.trim().isEmpty();
    }

    private String normalizeKeyword(String value)
    {
        if (value == null)
        {
            return "";
        }
        return value.replaceAll("[\\s，。！？、；：,.!?;:]+", "").trim();
    }

    private List<String> buildCustomerSearchKeywords(String keyword)
    {
        Set<String> keywords = new LinkedHashSet<>();
        addCustomerSearchKeyword(keywords, keyword);
        addCustomerSearchKeyword(keywords, toArabicAmountKeyword(keyword));
        addCustomerSearchKeyword(keywords, toChineseAmountKeyword(keyword));
        addCustomerSearchKeyword(keywords, stripCommonCustomerSuffix(keyword));
        addCustomerSearchKeyword(keywords, stripCommonCustomerSuffix(toArabicAmountKeyword(keyword)));
        addCustomerSearchKeyword(keywords, stripCommonCustomerSuffix(toChineseAmountKeyword(keyword)));
        addCustomerSearchKeyword(keywords, extractLeadingNameToken(keyword));
        if (keyword != null && keyword.length() > 8)
        {
            addCustomerSearchKeyword(keywords, keyword.substring(0, 8));
        }
        return new ArrayList<>(keywords);
    }

    private void addCustomerSearchKeyword(Set<String> keywords, String value)
    {
        String keyword = normalizeKeyword(value);
        if (!isBlank(keyword) && keyword.length() >= 2)
        {
            keywords.add(keyword);
        }
    }

    private String stripCommonCustomerSuffix(String value)
    {
        String keyword = normalizeKeyword(value);
        if (isBlank(keyword))
        {
            return "";
        }
        return keyword.replaceAll("(有限责任公司|股份有限公司|有限公司|公司|集团|客户)+$", "");
    }

    private String extractLeadingNameToken(String value)
    {
        String keyword = stripCommonCustomerSuffix(value);
        if (keyword.length() <= 2)
        {
            return keyword;
        }
        String numberChars = "0123456789一二两三四五六七八九十百千万亿";
        for (int i = 2; i < keyword.length(); i++)
        {
            if (numberChars.indexOf(keyword.charAt(i)) >= 0)
            {
                return keyword.substring(0, i);
            }
        }
        return keyword;
    }

    private String toArabicAmountKeyword(String value)
    {
        String keyword = normalizeKeyword(value);
        String[] chineseNumbers = new String[] { "一", "二", "两", "三", "四", "五", "六", "七", "八", "九" };
        String[] arabicNumbers = new String[] { "1", "2", "2", "3", "4", "5", "6", "7", "8", "9" };
        for (int i = 0; i < chineseNumbers.length; i++)
        {
            keyword = keyword.replace(chineseNumbers[i] + "千万", arabicNumbers[i] + "000万");
            keyword = keyword.replace(chineseNumbers[i] + "百万", arabicNumbers[i] + "00万");
            keyword = keyword.replace(chineseNumbers[i] + "十万", arabicNumbers[i] + "0万");
        }
        keyword = keyword.replace("十万", "10万");
        return keyword;
    }

    private String toChineseAmountKeyword(String value)
    {
        String keyword = normalizeKeyword(value);
        String[] chineseNumbers = new String[] { "一", "二", "三", "四", "五", "六", "七", "八", "九" };
        String[] arabicNumbers = new String[] { "1", "2", "3", "4", "5", "6", "7", "8", "9" };
        for (int i = 0; i < arabicNumbers.length; i++)
        {
            keyword = keyword.replace(arabicNumbers[i] + "000万", chineseNumbers[i] + "千万");
            keyword = keyword.replace(arabicNumbers[i] + "00万", chineseNumbers[i] + "百万");
            keyword = keyword.replace(arabicNumbers[i] + "0万", chineseNumbers[i] + "十万");
        }
        keyword = keyword.replace("10万", "十万");
        return keyword;
    }

    private int compareCustomerMatch(CustomerInfo left, CustomerInfo right, String keyword)
    {
        return Integer.compare(matchScore(right, keyword), matchScore(left, keyword));
    }

    private int matchScore(CustomerInfo customer, String keyword)
    {
        if (customer == null || isBlank(customer.getCustomerName()))
        {
            return 0;
        }
        String name = normalizeKeyword(customer.getCustomerName());
        int bestScore = scoreKeywordPair(name, keyword);
        bestScore = Math.max(bestScore, scoreKeywordPair(toArabicAmountKeyword(name), toArabicAmountKeyword(keyword)));
        bestScore = Math.max(bestScore, scoreKeywordPair(toChineseAmountKeyword(name), toChineseAmountKeyword(keyword)));
        bestScore = Math.max(bestScore, scoreKeywordPair(stripCommonCustomerSuffix(name), stripCommonCustomerSuffix(keyword)));
        bestScore = Math.max(bestScore, scoreKeywordPair(extractLeadingNameToken(name), extractLeadingNameToken(keyword)) - 500);
        return bestScore;
    }

    private int scoreKeywordPair(String name, String keyword)
    {
        name = normalizeKeyword(name);
        keyword = normalizeKeyword(keyword);
        if (isBlank(name) || isBlank(keyword))
        {
            return 0;
        }
        if (name.equals(keyword))
        {
            return 10000;
        }
        if (name.contains(keyword))
        {
            return 8000 - name.length();
        }
        if (keyword.contains(name))
        {
            return 6000 + name.length();
        }
        return 1000 - Math.abs(name.length() - keyword.length());
    }
}
