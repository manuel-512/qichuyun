package com.ruoyi.system.service.impl;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.common.core.redis.RedisCache;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.system.mapper.CustomerFollowRecordMapper;
import com.ruoyi.system.mapper.CustomerFollowAiAnalysisMapper;
import com.ruoyi.system.mapper.CustomerInfoMapper;
import com.ruoyi.system.domain.CustomerFollowRecord;
import com.ruoyi.system.domain.CustomerInfo;
import com.ruoyi.system.domain.dto.FollowRecordListDTO;
import com.ruoyi.system.service.ICustomerFollowRecordService;
import com.ruoyi.system.service.ICustomerReminderService;
import com.ruoyi.system.service.ISysUserService;
import com.ruoyi.system.service.ITodoTaskService;
import com.ruoyi.system.service.helper.CustomerVisibilityHelper;

/**
 * 客户跟进记录Service业务层处理
 *
 * @author 伊甸
 * @date 2026-02-20
 */
@Service
public class CustomerFollowRecordServiceImpl implements ICustomerFollowRecordService
{
    private static final String TODAY_PRIORITY_CACHE_KEY_PREFIX = "sales_agent:today_priority:v4:";

    @Autowired
    private CustomerFollowRecordMapper customerFollowRecordMapper;

    @Autowired
    private CustomerInfoMapper customerInfoMapper;

    @Autowired
    private CustomerVisibilityHelper customerVisibilityHelper;

    @Autowired
    private ISysUserService userService;

    @Autowired
    private ICustomerReminderService customerReminderService;

    @Autowired
    private ITodoTaskService todoTaskService;

    @Autowired(required = false)
    private RedisCache redisCache;

    @Autowired(required = false)
    private CustomerFollowAiAnalysisMapper followAiAnalysisMapper;

    @Override
    public CustomerFollowRecord selectCustomerFollowRecordById(Long id)
    {
        CustomerFollowRecord r = customerFollowRecordMapper.selectCustomerFollowRecordById(id);
        if (r == null || !customerVisibilityHelper.canAccessCustomerId(r.getCustomerId())) {
            return null;
        }
        return r;
    }

    @Override
    public List<CustomerFollowRecord> selectCustomerFollowRecordList(CustomerFollowRecord customerFollowRecord)
    {
        customerVisibilityHelper.applyScopedCustomerFilter(customerFollowRecord);
        return customerFollowRecordMapper.selectCustomerFollowRecordList(customerFollowRecord);
    }

    @Override
    @Transactional
    public int insertCustomerFollowRecord(CustomerFollowRecord customerFollowRecord)
    {
        if (customerFollowRecord.getCustomerId() == null
            || !customerVisibilityHelper.canAccessCustomerId(customerFollowRecord.getCustomerId())) {
            throw new ServiceException("无权在该客户下新增跟进");
        }
        if (customerFollowRecord.getFollowType() == null) {
            throw new ServiceException("请选择跟进方式");
        }
        validateFollowType(customerFollowRecord.getFollowType());

        CustomerInfo ciSnap = customerInfoMapper.selectCustomerInfoById(customerFollowRecord.getCustomerId());
        String snap = resolveMerchantSpecialistDisplay(ciSnap);
        customerFollowRecord.setFollowerSnapshot(StringUtils.isNotEmpty(snap) ? snap : null);

        if (customerFollowRecord.getFollowBy() == null) {
            customerFollowRecord.setFollowBy(SecurityUtils.getUserId());
        }
        if (customerFollowRecord.getFollowTime() == null) {
            customerFollowRecord.setFollowTime(new java.util.Date());
        }
        int result = customerFollowRecordMapper.insertCustomerFollowRecord(customerFollowRecord);

        if (result > 0 && customerFollowRecord.getCustomerId() != null) {
            CustomerInfo fullOld = customerInfoMapper.selectCustomerInfoById(customerFollowRecord.getCustomerId());
            CustomerInfo customer = new CustomerInfo();
            customer.setId(customerFollowRecord.getCustomerId());

            if (customerFollowRecord.getFollowTime() != null) {
                customer.setLastFollowTime(customerFollowRecord.getFollowTime());
            }

            if (customerFollowRecord.getNextFollowTime() != null) {
                customer.setNextFollowTime(customerFollowRecord.getNextFollowTime());
            }

            if (customerFollowRecord.getCustomerStatus() != null) {
                customer.setCustomerStatus(customerFollowRecord.getCustomerStatus());
                if (Integer.valueOf(2).equals(customerFollowRecord.getCustomerStatus())
                    && (fullOld == null || fullOld.getCustomerStatus() == null
                        || !Integer.valueOf(2).equals(fullOld.getCustomerStatus()))) {
                    customer.setDealDate(new java.util.Date());
                }
            }

            customerInfoMapper.updateCustomerInfo(customer);
            customerReminderService.clearActiveFollowReminders(customerFollowRecord.getCustomerId());
            completeCurrentUserAgentTodo(customerFollowRecord);
        }

        return result;
    }

    @Override
    @Transactional
    public int updateCustomerFollowRecord(CustomerFollowRecord customerFollowRecord)
    {
        CustomerFollowRecord existing = customerFollowRecordMapper.selectCustomerFollowRecordById(customerFollowRecord.getId());
        if (existing == null) {
            throw new ServiceException("跟进记录不存在");
        }
        if (!customerVisibilityHelper.canAccessCustomerId(existing.getCustomerId())) {
            throw new ServiceException("无权修改该跟进记录");
        }
        Long newCid = customerFollowRecord.getCustomerId();
        if (newCid != null && !newCid.equals(existing.getCustomerId())
            && !customerVisibilityHelper.canAccessCustomerId(newCid)) {
            throw new ServiceException("无权将跟进记录关联到该客户");
        }

        if (customerFollowRecord.getFollowType() != null) {
            validateFollowType(customerFollowRecord.getFollowType());
        }

        int result = customerFollowRecordMapper.updateCustomerFollowRecord(customerFollowRecord);

        if (result > 0) {
            clearFollowAiCache(existing.getId());
            if (customerFollowRecord.getNextFollowTime() != null || customerFollowRecord.getFollowTime() != null) {
                customerReminderService.clearActiveFollowReminders(existing.getCustomerId());
            }
        }

        if (result > 0 && customerFollowRecord.getCustomerId() != null) {
            CustomerInfo customer = new CustomerInfo();
            customer.setId(customerFollowRecord.getCustomerId());

            boolean needUpdate = false;

            if (customerFollowRecord.getIntention() != null) {
                customer.setIntention(customerFollowRecord.getIntention());
                needUpdate = true;
            }

            if (customerFollowRecord.getNextFollowTime() != null) {
                customer.setNextFollowTime(customerFollowRecord.getNextFollowTime());
                needUpdate = true;
            }

            if (customerFollowRecord.getCustomerSituation() != null) {
                customer.setCustomerSituation(customerFollowRecord.getCustomerSituation());
                needUpdate = true;
            }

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

    @Override
    public int deleteCustomerFollowRecordByIds(Long[] ids)
    {
        if (ids == null) {
            return 0;
        }
        for (Long id : ids) {
            CustomerFollowRecord r = customerFollowRecordMapper.selectCustomerFollowRecordById(id);
            if (r == null || !customerVisibilityHelper.canAccessCustomerId(r.getCustomerId())) {
                throw new ServiceException("无权删除跟进记录");
            }
        }
        for (Long id : ids) {
            clearFollowAiCache(id);
        }
        return customerFollowRecordMapper.deleteCustomerFollowRecordByIds(ids);
    }

    @Override
    public int deleteCustomerFollowRecordById(Long id)
    {
        CustomerFollowRecord r = customerFollowRecordMapper.selectCustomerFollowRecordById(id);
        if (r == null || !customerVisibilityHelper.canAccessCustomerId(r.getCustomerId())) {
            throw new ServiceException("无权删除该跟进记录");
        }
        clearFollowAiCache(id);
        return customerFollowRecordMapper.deleteCustomerFollowRecordById(id);
    }

    @Override
    public List<FollowRecordListDTO> selectLatestFollowRecordList(CustomerFollowRecord customerFollowRecord)
    {
        customerVisibilityHelper.applyScopedCustomerFilter(customerFollowRecord);
        return customerFollowRecordMapper.selectLatestFollowRecordList(customerFollowRecord);
    }

    @Override
    public List<FollowRecordListDTO> selectFollowRecordListByCustomerId(Long customerId)
    {
        if (!customerVisibilityHelper.canAccessCustomerId(customerId)) {
            return Collections.emptyList();
        }
        CustomerFollowRecord q = new CustomerFollowRecord();
        q.setCustomerId(customerId);
        customerVisibilityHelper.applyScopedCustomerFilter(q);
        return customerFollowRecordMapper.selectFollowRecordListByCustomerId(q);
    }

    @Override
    public Map<String, Object> selectFollowStatistics()
    {
        CustomerFollowRecord scope = new CustomerFollowRecord();
        customerVisibilityHelper.applyScopedCustomerFilter(scope);
        Map<String, Object> result = new HashMap<>();
        result.put("totalCount", customerFollowRecordMapper.selectFollowRecordCount(scope));
        result.put("todayCount", customerFollowRecordMapper.selectTodayFollowCount(scope));
        result.put("typeDistribution", customerFollowRecordMapper.selectFollowCountByType(scope));
        return result;
    }

    @Override
    public List<Map<String, Object>> selectDailyMaintenanceRate(int days) {
        CustomerFollowRecord scope = new CustomerFollowRecord();
        scope.getParams().put("days", days);
        customerVisibilityHelper.applyScopedCustomerFilter(scope);
        return customerFollowRecordMapper.selectDailyMaintenanceRate(scope);
    }

    private void clearFollowAiCache(Long followId) {
        if (followAiAnalysisMapper != null && followId != null) {
            followAiAnalysisMapper.deleteByFollowId(followId);
        }
    }

    private void validateFollowType(Integer followType) {
        if (followType == null || followType < 0 || followType > 2) {
            throw new ServiceException("跟进方式仅支持：0电话、1拜访、2其他");
        }
    }

    private void completeCurrentUserAgentTodo(CustomerFollowRecord customerFollowRecord) {
        if (customerFollowRecord == null || customerFollowRecord.getCustomerId() == null) {
            return;
        }
        Long userId = null;
        try {
            userId = SecurityUtils.getUserId();
        } catch (Exception ignored) {
            // Unit tests and some background contexts may not have a security subject.
        }
        if (userId == null) {
            userId = customerFollowRecord.getFollowBy();
        }
        int completed = todoTaskService.completeUserTodo(userId, ICustomerReminderService.TYPE_AGENT_FOLLOW_TODO, customerFollowRecord.getCustomerId());
        if (completed > 0) {
            invalidateTodayPriorityCache(userId);
        }
    }

    private void invalidateTodayPriorityCache(Long userId) {
        if (redisCache == null || userId == null) {
            return;
        }
        try {
            java.util.Collection<String> keys = redisCache.keys(TODAY_PRIORITY_CACHE_KEY_PREFIX + userId + ":*");
            if (keys != null && !keys.isEmpty()) {
                redisCache.deleteObject(keys);
            }
        } catch (Exception ignored) {
            // Redis is only an acceleration layer; follow record creation should not fail because of cache cleanup.
        }
    }

    /**
     * 将客户表 follower（用户名或 userId 字符串）解析为展示名：优先真实姓名，其次昵称、账号。
     */
    private String resolveMerchantSpecialistDisplay(CustomerInfo ci) {
        if (ci == null) {
            return "";
        }
        String raw = StringUtils.trim(ci.getFollower());
        if (StringUtils.isEmpty(raw)) {
            return "";
        }
        SysUser user = null;
        try {
            Long uid = Long.parseLong(raw);
            user = userService.selectUserById(uid);
        } catch (NumberFormatException ignored) {
            // 按用户名解析
        }
        if (user == null) {
            user = userService.selectUserByUserName(raw);
        }
        if (user != null) {
            if (StringUtils.isNotEmpty(user.getRealName())) {
                return user.getRealName();
            }
            if (StringUtils.isNotEmpty(user.getNickName())) {
                return user.getNickName();
            }
            return user.getUserName();
        }
        return raw;
    }
}
