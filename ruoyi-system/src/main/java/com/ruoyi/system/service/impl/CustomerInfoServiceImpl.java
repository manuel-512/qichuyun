package com.ruoyi.system.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.Date;
import java.util.HashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.ConstellationUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.common.utils.DateExtractUtil;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.system.mapper.CustomerInfoMapper;
import com.ruoyi.system.mapper.CustomerLedgerImportMapper;
import com.ruoyi.system.domain.CustomerInfo;
import com.ruoyi.system.domain.CustomerFollowRecord;
import com.ruoyi.system.domain.dto.CustomerExportDTO;
import com.ruoyi.system.service.ICustomerFollowRecordService;
import com.ruoyi.system.service.ICustomerChangeLogService;
import com.ruoyi.system.service.ICustomerInfoService;
import com.ruoyi.system.service.ICustomerReminderService;
import com.ruoyi.system.service.IPoolConfigService;
import com.ruoyi.system.service.helper.CustomerVisibilityHelper;

/**
 * 客户信息Service实现
 * @author 阿然
 */
@Service
public class CustomerInfoServiceImpl implements ICustomerInfoService {
    private static final Pattern NUMBER_PATTERN = Pattern.compile("\\d+(?:\\.\\d+)?");
    private static final Pattern RANGE_SEPARATOR_PATTERN = Pattern.compile("[-~～至到—]+");
    private static final BigDecimal MU_TO_SQUARE_METER = new BigDecimal("666.67");

    @Autowired
    private CustomerInfoMapper customerInfoMapper;

    @Autowired
    private CustomerLedgerImportMapper customerLedgerImportMapper;

    @Autowired
    private CustomerVisibilityHelper customerVisibilityHelper;

    @Autowired
    private ICustomerFollowRecordService customerFollowRecordService;

    @Autowired
    private IPoolConfigService poolConfigService;

    @Autowired
    private ICustomerReminderService customerReminderService;

    @Autowired(required = false)
    private ICustomerChangeLogService customerChangeLogService;

    @Autowired(required = false)
    private com.ruoyi.system.mapper.CustomerAiAnalysisMapper aiAnalysisMapper;

    @Autowired(required = false)
    private com.ruoyi.system.mapper.CustomerAiLevelHistoryMapper levelHistoryMapper;

    private void applyConstellation(CustomerInfo customerInfo) {
        String constellation = ConstellationUtils.resolve(customerInfo.getBirthDate());
        if (StringUtils.isNotEmpty(constellation)) {
            customerInfo.setConstellation(constellation);
        }
    }

    private void normalizeStructuredNumbers(CustomerInfo customerInfo) {
        applyAmountWan(customerInfo.getOutputValueRaw(), customerInfo::setOutputValue,
                customerInfo::setOutputValueMin, customerInfo::setOutputValueMax, customerInfo.getOutputValue());
        applyAmountWan(customerInfo.getTaxRevenueRaw(), customerInfo::setTaxRevenue,
                customerInfo::setTaxRevenueMin, customerInfo::setTaxRevenueMax, customerInfo.getTaxRevenue());
        BigDecimal rentMultiplier = currencyYuanMultiplier(customerInfo.getRentRaw());
        applyRange(customerInfo.getRentRaw(), customerInfo::setRent,
                customerInfo::setRentMin, customerInfo::setRentMax, customerInfo.getRent(), rentMultiplier);
        BigDecimal areaMultiplier = containsMu(customerInfo.getAreaRaw()) ? MU_TO_SQUARE_METER : BigDecimal.ONE;
        applyRange(customerInfo.getAreaRaw(), customerInfo::setArea,
                customerInfo::setAreaMin, customerInfo::setAreaMax, customerInfo.getArea(), areaMultiplier);
        BigDecimal requiredAreaMultiplier = containsMu(customerInfo.getRequiredAreaRaw()) ? MU_TO_SQUARE_METER : BigDecimal.ONE;
        applyRange(customerInfo.getRequiredAreaRaw(), customerInfo::setRequiredArea,
                customerInfo::setRequiredAreaMin, customerInfo::setRequiredAreaMax, customerInfo.getRequiredArea(), requiredAreaMultiplier);
        if (StringUtils.isNotEmpty(customerInfo.getRequiredAreaRaw()) && StringUtils.isEmpty(customerInfo.getRequiredSpaceNote())
                && looksLikeSpaceNeed(customerInfo.getRequiredAreaRaw())) {
            customerInfo.setRequiredSpaceNote(limitText(customerInfo.getRequiredAreaRaw(), 255));
        }
        if (StringUtils.isNotEmpty(customerInfo.getDormitoryCountRaw()) && customerInfo.getDormitoryCount() == null) {
            customerInfo.setDormitoryCount(parseInteger(customerInfo.getDormitoryCountRaw()));
        }
    }

    private void clearStructuredRawFields(CustomerInfo customerInfo) {
        customerInfo.setOutputValueRaw(null);
        customerInfo.setOutputValueMin(null);
        customerInfo.setOutputValueMax(null);
        customerInfo.setTaxRevenueRaw(null);
        customerInfo.setTaxRevenueMin(null);
        customerInfo.setTaxRevenueMax(null);
        customerInfo.setRentRaw(null);
        customerInfo.setRentMin(null);
        customerInfo.setRentMax(null);
        customerInfo.setRentUnitType(null);
        customerInfo.setRentPeriod(null);
        customerInfo.setRentNote(null);
        customerInfo.setAreaRaw(null);
        customerInfo.setAreaMin(null);
        customerInfo.setAreaMax(null);
        customerInfo.setRequiredAreaRaw(null);
        customerInfo.setRequiredAreaMin(null);
        customerInfo.setRequiredAreaMax(null);
        customerInfo.setDormitoryCountRaw(null);
        customerInfo.setVisitTimeRaw(null);
    }

    private void applyAmountWan(String raw, java.util.function.Consumer<BigDecimal> valueSetter,
                                java.util.function.Consumer<BigDecimal> minSetter,
                                java.util.function.Consumer<BigDecimal> maxSetter,
                                BigDecimal currentValue) {
        if (StringUtils.isEmpty(raw)) {
            return;
        }
        BigDecimal multiplier = BigDecimal.ONE;
        if (raw.contains("亿")) {
            multiplier = new BigDecimal("10000");
        } else if (raw.contains("千万")) {
            multiplier = new BigDecimal("1000");
        }
        applyRange(raw, valueSetter, minSetter, maxSetter, currentValue, multiplier);
    }

    private BigDecimal currencyYuanMultiplier(String raw) {
        if (StringUtils.isEmpty(raw)) {
            return BigDecimal.ONE;
        }
        if (raw.contains("亿")) {
            return new BigDecimal("100000000");
        }
        if (raw.contains("千万")) {
            return new BigDecimal("10000000");
        }
        if (raw.contains("百万")) {
            return new BigDecimal("1000000");
        }
        if (raw.contains("万") || raw.contains("w") || raw.contains("W")) {
            return new BigDecimal("10000");
        }
        return BigDecimal.ONE;
    }

    private void applyRange(String raw, java.util.function.Consumer<BigDecimal> valueSetter,
                            java.util.function.Consumer<BigDecimal> minSetter,
                            java.util.function.Consumer<BigDecimal> maxSetter,
                            BigDecimal currentValue,
                            BigDecimal multiplier) {
        NumericRange range = parseNumericRange(raw, multiplier);
        if (range.value == null) {
            return;
        }
        if (currentValue == null) {
            valueSetter.accept(range.value);
        }
        minSetter.accept(range.min);
        maxSetter.accept(range.max);
    }

    private NumericRange parseNumericRange(String raw, BigDecimal multiplier) {
        if (StringUtils.isEmpty(raw)) {
            return NumericRange.empty();
        }
        Matcher matcher = NUMBER_PATTERN.matcher(raw.replace(",", ""));
        BigDecimal first = null;
        BigDecimal second = null;
        while (matcher.find()) {
            BigDecimal number = new BigDecimal(matcher.group()).multiply(multiplier);
            if (first == null) {
                first = number;
            } else {
                second = number;
                break;
            }
        }
        if (first == null) {
            return NumericRange.empty();
        }
        boolean hasRange = second != null && RANGE_SEPARATOR_PATTERN.matcher(raw).find();
        BigDecimal min = hasRange ? first.min(second) : first;
        BigDecimal max = hasRange ? first.max(second) : first;
        min = min.setScale(2, RoundingMode.HALF_UP);
        max = max.setScale(2, RoundingMode.HALF_UP);
        BigDecimal value = min.add(max).divide(new BigDecimal("2"), 2, RoundingMode.HALF_UP);
        return new NumericRange(value, min, max);
    }

    private Integer parseInteger(String raw) {
        if (StringUtils.isEmpty(raw)) {
            return null;
        }
        Matcher matcher = NUMBER_PATTERN.matcher(raw.replace(",", ""));
        if (!matcher.find()) {
            return null;
        }
        return new BigDecimal(matcher.group()).setScale(0, RoundingMode.DOWN).intValue();
    }

    private boolean containsMu(String raw) {
        return StringUtils.isNotEmpty(raw) && raw.contains("亩");
    }

    private boolean looksLikeSpaceNeed(String raw) {
        return raw.contains("整栋") || raw.contains("幢") || raw.contains("楼") || raw.contains("层");
    }

    private String limitText(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }

    private static class NumericRange {
        private final BigDecimal value;
        private final BigDecimal min;
        private final BigDecimal max;

        private NumericRange(BigDecimal value, BigDecimal min, BigDecimal max) {
            this.value = value;
            this.min = min;
            this.max = max;
        }

        private static NumericRange empty() {
            return new NumericRange(null, null, null);
        }
    }

    @Override
    public CustomerInfo selectCustomerInfoById(Long id) {
        CustomerInfo ci = customerInfoMapper.selectCustomerInfoById(id);
        if (ci == null || !customerVisibilityHelper.canAccessCustomer(ci)) {
            return null;
        }
        clearStructuredRawFields(ci);
        return ci;
    }

    @Override
    public List<CustomerInfo> selectCustomerInfoList(CustomerInfo customerInfo) {
        customerVisibilityHelper.applyScopedCustomerFilter(customerInfo);
        normalizeFollowTimeSort(customerInfo);

        List<CustomerInfo> list = customerInfoMapper.selectCustomerInfoList(customerInfo);

        // 计算距上次跟进天数
        Date now = new Date();
        for (CustomerInfo customer : list) {
            clearStructuredRawFields(customer);
            if (customer.getLastFollowTime() != null) {
                long diffInMillis = now.getTime() - customer.getLastFollowTime().getTime();
                long daysSince = diffInMillis / (1000 * 60 * 60 * 24);
                customer.setDaysSinceLastFollow(daysSince);
            }
        }

        return list;
    }

    private void normalizeFollowTimeSort(CustomerInfo customerInfo) {
        if (customerInfo == null || StringUtils.isEmpty(customerInfo.getFollowTimeSort())) {
            return;
        }
        String sort = customerInfo.getFollowTimeSort().trim().toLowerCase();
        if (!"asc".equals(sort) && !"desc".equals(sort)) {
            customerInfo.setFollowTimeSort(null);
            return;
        }
        customerInfo.setFollowTimeSort(sort);
    }

    @Override
    public List<CustomerExportDTO> selectCustomerExportList(CustomerInfo customerInfo) {
        customerVisibilityHelper.applyScopedCustomerFilter(customerInfo);
        return customerInfoMapper.selectCustomerExportList(customerInfo);
    }

    @Override
    @Transactional
    public int insertCustomerInfo(CustomerInfo customerInfo) {
        applyConstellation(customerInfo);
        normalizeStructuredNumbers(customerInfo);
        clearStructuredRawFields(customerInfo);
        // 如果没有设置归属人,自动设置为当前登录用户
        if (customerInfo.getOwnerId() == null) {
            customerInfo.setOwnerId(SecurityUtils.getUserId());
            customerInfo.setOwnerName(SecurityUtils.getUsername());
        }
        // 设置创建人信息
        customerInfo.setCreateBy(SecurityUtils.getUsername());
        customerInfo.setCreateTime(new Date());
        if (customerInfo.getCustomerStatus() != null && Integer.valueOf(2).equals(customerInfo.getCustomerStatus())
            && customerInfo.getDealDate() == null) {
            customerInfo.setDealDate(new Date());
        }
        int rows = customerInfoMapper.insertCustomerInfo(customerInfo);

        // 如果填写了客情概览，同步创建一条跟进记录
        if (StringUtils.isNotEmpty(customerInfo.getCustomerSituation())) {
            Date followTime = new Date();
            Date nextFollowTime = DateExtractUtil.extractLatestDate(customerInfo.getCustomerSituation());

            CustomerFollowRecord followRecord = new CustomerFollowRecord();
            followRecord.setCustomerId(customerInfo.getId());
            followRecord.setCustomerSituation(customerInfo.getCustomerSituation());
            followRecord.setFollowTime(followTime);
            followRecord.setNextFollowTime(nextFollowTime);
            if (nextFollowTime != null) {
                followRecord.setExtractedDate(nextFollowTime);
            }
            followRecord.setFollowBy(SecurityUtils.getUserId());
            followRecord.setFollowType(2);
            customerFollowRecordService.insertCustomerFollowRecord(followRecord);

            // 更新客户的最后跟进时间
            customerInfo.setLastFollowTime(followTime);
            customerInfoMapper.updateCustomerInfo(customerInfo);
        }

        CustomerInfo after = customerInfoMapper.selectCustomerInfoById(customerInfo.getId());
        recordCreateChangeLog(after, "manual");
        return rows;
    }

    @Override
    @Transactional
    public int updateCustomerInfo(CustomerInfo customerInfo) {
        applyConstellation(customerInfo);
        normalizeStructuredNumbers(customerInfo);
        clearStructuredRawFields(customerInfo);
        // 查询旧客户信息
        CustomerInfo oldCustomer = customerInfoMapper.selectCustomerInfoById(customerInfo.getId());
        if (oldCustomer == null) {
            throw new ServiceException("客户不存在");
        }
        if (!customerVisibilityHelper.canAccessCustomer(oldCustomer)) {
            throw new ServiceException("无权修改该客户");
        }

        // 检查客情概览是否变化
        if (oldCustomer != null && StringUtils.isNotEmpty(customerInfo.getCustomerSituation())) {
            String oldSituation = oldCustomer.getCustomerSituation();
            String newSituation = customerInfo.getCustomerSituation();

            // 客情概览发生变化，创建新的跟进记录
            if (!newSituation.equals(oldSituation)) {
                Date followTime = new Date();
                Date nextFollowTime = DateExtractUtil.extractLatestDate(newSituation);

                CustomerFollowRecord followRecord = new CustomerFollowRecord();
                followRecord.setCustomerId(customerInfo.getId());
                followRecord.setCustomerSituation(newSituation);
                followRecord.setFollowTime(followTime);
                followRecord.setNextFollowTime(nextFollowTime);
                if (nextFollowTime != null) {
                    followRecord.setExtractedDate(nextFollowTime);
                }
                followRecord.setFollowBy(SecurityUtils.getUserId());
                followRecord.setFollowType(2);
                customerFollowRecordService.insertCustomerFollowRecord(followRecord);

                // 更新客户的最后跟进时间
                customerInfo.setLastFollowTime(followTime);
            }
        }

        // 检查等级是否变化
        try {
            if (oldCustomer != null && aiAnalysisMapper != null && levelHistoryMapper != null) {
                String oldLevel = oldCustomer.getIntention();
                String newLevel = customerInfo.getIntention();

                if (oldLevel != null && newLevel != null && !oldLevel.equals(newLevel)) {
                    // 等级发生变化，记录历史
                    com.ruoyi.system.domain.CustomerAiAnalysis analysis = aiAnalysisMapper.selectByCustomerId(customerInfo.getId());
                    if (analysis != null) {
                        // 计算在旧等级停留的天数
                        com.ruoyi.system.domain.CustomerAiLevelHistory lastHistory = levelHistoryMapper.selectLatestByCustomerId(customerInfo.getId());
                        int daysInOldLevel = 0;
                        if (lastHistory != null && lastHistory.getAnalyzedAt() != null) {
                            long diffMillis = new Date().getTime() - lastHistory.getAnalyzedAt().getTime();
                            daysInOldLevel = (int) (diffMillis / (1000 * 60 * 60 * 24));
                        }

                        // 插入历史记录
                        com.ruoyi.system.domain.CustomerAiLevelHistory history = new com.ruoyi.system.domain.CustomerAiLevelHistory();
                        history.setCustomerId(customerInfo.getId());
                        history.setAiLevel(oldLevel);
                        history.setDaysInLevel(daysInOldLevel);
                        history.setAiScore(analysis.getAiScore() != null ? analysis.getAiScore() : 0);
                        history.setFromLlm(false);
                        history.setAnalyzedAt(new Date());
                        levelHistoryMapper.insertHistory(history);

                        // 更新AI分析表：新等级，重置天数为0
                        analysis.setAiLevel(newLevel);
                        analysis.setCurrentLevelDays(0);
                        aiAnalysisMapper.updateByCustomerId(analysis);
                    }
                }
            }
        } catch (Exception e) {
            // 等级变化逻辑失败不影响客户信息更新
            e.printStackTrace();
        }

        Integer newStatus = customerInfo.getCustomerStatus();
        if (newStatus != null && Integer.valueOf(2).equals(newStatus)) {
            Integer oldSt = oldCustomer.getCustomerStatus();
            boolean alreadyDeal = oldSt != null && Integer.valueOf(2).equals(oldSt);
            if (!alreadyDeal && customerInfo.getDealDate() == null) {
                customerInfo.setDealDate(new Date());
            }
        }

        int rows = customerInfoMapper.updateCustomerInfo(customerInfo);
        if (rows > 0) {
            CustomerInfo after = customerInfoMapper.selectCustomerInfoById(customerInfo.getId());
            recordUpdateChangeLog(oldCustomer, after, "manual");
        }
        return rows;
    }

    @Override
    @Transactional
    public int deleteCustomerInfoByIds(Long[] ids) {
        if (ids == null || ids.length == 0) {
            return 0;
        }
        for (Long id : ids) {
            if (!customerVisibilityHelper.canAccessCustomerId(id)) {
                throw new ServiceException("无权删除客户：" + id);
            }
        }
        Map<Long, CustomerInfo> beforeById = new HashMap<>();
        for (Long id : ids) {
            CustomerInfo before = customerInfoMapper.selectCustomerInfoById(id);
            if (before != null) {
                beforeById.put(id, before);
            }
        }
        List<String> customerNames = customerInfoMapper.selectCustomerNamesByIds(ids);

        customerInfoMapper.deleteCustomerFollowAiAnalysisByCustomerIds(ids);
        customerInfoMapper.deleteAudioAnalysisByCustomerIds(ids);
        customerInfoMapper.deleteCustomerCallRecordsByCustomerIds(ids);
        customerInfoMapper.deleteCallRecordsByCustomerIds(ids);
        customerInfoMapper.deleteCustomerFollowRecordsByCustomerIds(ids);
        customerInfoMapper.deleteCustomerAiLevelHistoryByCustomerIds(ids);
        customerInfoMapper.deleteCustomerAiAnalysisByCustomerIds(ids);
        customerInfoMapper.deleteCustomerArchivesByCustomerIds(ids);
        customerInfoMapper.deleteCustomerIndustryChainsByCustomerIds(ids);
        customerInfoMapper.deleteAgentMessagesByCustomerIds(ids);
        customerInfoMapper.deleteAgentConversationsByCustomerIds(ids);
        customerInfoMapper.deleteAgentActionLogsByCustomerIds(ids);
        customerInfoMapper.deleteAgentApprovalsByCustomerIds(ids);
        customerInfoMapper.deleteTodoTasksByCustomerIds(ids);
        customerInfoMapper.deleteSysNoticesByCustomerIds(ids);
        customerInfoMapper.deleteParkEntryRemindsByCustomerIds(ids);
        customerInfoMapper.deleteParkEntryLogsByCustomerIds(ids);
        customerInfoMapper.deleteParkEntryMaterialsByCustomerIds(ids);
        customerInfoMapper.deleteParkEntryStepsByCustomerIds(ids);
        customerInfoMapper.deleteParkEntryOrdersByCustomerIds(ids);
        if (customerNames != null && !customerNames.isEmpty()) {
            customerInfoMapper.deleteCustomerFilesByCustomerNames(customerNames, ids);
            customerInfoMapper.deleteCustomerFoldersByCustomerNames(customerNames, ids);
        }
        int rows = customerInfoMapper.deleteCustomerInfoByIds(ids);
        if (rows > 0) {
            for (CustomerInfo before : beforeById.values()) {
                recordDeleteChangeLog(before, "manual");
            }
        }
        return rows;
    }

    @Override
    @Transactional
    public int clearAllCustomersForTest() {
        if (!SecurityUtils.isAdmin()) {
            throw new ServiceException("仅超级管理员可以清空客户测试数据");
        }
        List<Long> allIds = customerInfoMapper.selectAllCustomerIds();
        int deleted = 0;
        if (allIds != null && !allIds.isEmpty()) {
            deleted = deleteCustomerInfoByIds(allIds.toArray(new Long[0]));
        }
        customerLedgerImportMapper.deleteAllImportSources();
        customerLedgerImportMapper.deleteAllImportIssues();
        customerLedgerImportMapper.deleteAllImportBatches();
        return deleted;
    }

    @Override
    @Transactional
    public String importCustomerData(List<CustomerExportDTO> customerList) {
        if (customerList == null || customerList.isEmpty()) {
            return "导入数据为空";
        }

        int insertNum = 0;
        int updateNum = 0;
        int failureNum = 0;
        StringBuilder failureMsg = new StringBuilder();

        for (int i = 0; i < customerList.size(); i++) {
            CustomerExportDTO dto = customerList.get(i);
            try {
                // 校验必填字段
                if (StringUtils.isEmpty(dto.getCustomerName())) {
                    failureNum++;
                    failureMsg.append("<br/>第").append(i + 1).append("行：企业名称不能为空");
                    continue;
                }
                if (StringUtils.isEmpty(dto.getContactPhone())) {
                    failureNum++;
                    failureMsg.append("<br/>第").append(i + 1).append("行：联系电话不能为空");
                    continue;
                }

                // 检测是否已有同名客户（精确匹配），仅在当前用户可见范围内查找
                CustomerInfo query = new CustomerInfo();
                query.setCustomerName(dto.getCustomerName());
                customerVisibilityHelper.applyScopedCustomerFilter(query);
                List<CustomerInfo> existList = customerInfoMapper.selectCustomerInfoList(query);
                CustomerInfo existingCustomer = null;
                if (existList != null) {
                    for (CustomerInfo ci : existList) {
                        if (dto.getCustomerName().equals(ci.getCustomerName())) {
                            existingCustomer = ci;
                            break;
                        }
                    }
                }

                // 构建客户信息对象
                CustomerInfo customer;
                CustomerInfo beforeCustomer = null;
                boolean isUpdate = false;

                if (existingCustomer != null) {
                    // 同名客户已存在，更新其信息
                    customer = existingCustomer;
                    beforeCustomer = customerInfoMapper.selectCustomerInfoById(existingCustomer.getId());
                    isUpdate = true;
                } else {
                    customer = new CustomerInfo();
                }

                // 设置字段（新增和更新共用）
                customer.setVisitStatus(dto.getVisitStatus());
                customer.setCustomerStatus(dto.getCustomerStatus());
                customer.setVisitCount(dto.getVisitCount());
                customer.setCustomerName(dto.getCustomerName());
                customer.setContactPerson(dto.getContactPerson());
                customer.setBirthDate(dto.getBirthDate());
                customer.setConstellation(dto.getConstellation());
                applyConstellation(customer);
                customer.setGender(dto.getGender());
                customer.setContactPhone(dto.getContactPhone());
                customer.setIntention(dto.getIntention());
                customer.setRegion(dto.getRegion());
                customer.setLandCategory(dto.getLandCategory());
                customer.setLandSupplyPark(dto.getLandSupplyPark());
                customer.setCompanyAddress(dto.getCompanyAddress());
                customer.setIndustryType(dto.getIndustryType());
                customer.setMainProducts(dto.getMainProducts());
                customer.setOutputValue(dto.getOutputValue());
                customer.setTaxRevenue(dto.getTaxRevenue());
                customer.setSiteNature(dto.getSiteNature());
                customer.setRent(dto.getRent());
                customer.setArea(dto.getArea());
                customer.setPainPoints(dto.getPainPoints());
                customer.setDealResistance(dto.getDealResistance());
                customer.setRequiredArea(dto.getRequiredArea());
                customer.setRequiredFloor(dto.getRequiredFloor());
                customer.setRequiredSpaceNote(dto.getRequiredSpaceNote());
                customer.setRequiredLayout(dto.getRequiredLayout());
                customer.setDormitoryCount(dto.getDormitoryCount());
                customer.setParkingSpaces(dto.getParkingSpaces());
                customer.setVisitDate(dto.getVisitDate());
                customer.setVisitChannel(dto.getVisitChannel());
                customer.setCustomerCategory(dto.getCustomerCategory());
                customer.setOwnerName(dto.getOwnerName());
                customer.setCustomerSituation(dto.getCustomerSituation());
                customer.setFollower(dto.getFollower());
                customer.setRemark(dto.getRemark());
                customer.setFactoryImages(dto.getFactoryImages());

                if (isUpdate) {
                    if (!customerVisibilityHelper.canAccessCustomer(customer)) {
                        failureNum++;
                        failureMsg.append("<br/>第").append(i + 1).append("行：无权更新该客户");
                        continue;
                    }
                    customerInfoMapper.updateCustomerInfo(customer);
                    updateNum++;
                } else {
                    customer.setCreateBy(SecurityUtils.getUsername());
                    customer.setCreateTime(new Date());
                    customerInfoMapper.insertCustomerInfo(customer);
                    insertNum++;
                }

                // 处理客情和拜访时间，实现智能时间识别
                if (StringUtils.isNotEmpty(dto.getCustomerSituation()) || dto.getFollowTime() != null) {
                    // 确定跟进时间（优先级：拜访时间 > 客情提取时间 > 当前时间）
                    Date followTime = null;
                    Date extractedDate = null;

                    if (dto.getFollowTime() != null) {
                        // 优先使用拜访时间字段
                        followTime = dto.getFollowTime();
                    } else if (StringUtils.isNotEmpty(dto.getCustomerSituation())) {
                        // 从客情中智能提取时间
                        extractedDate = DateExtractUtil.extractLatestDate(dto.getCustomerSituation());
                        followTime = extractedDate != null ? extractedDate : new Date();
                    } else {
                        followTime = new Date();
                    }

                    // 插入跟进记录
                    CustomerFollowRecord record = new CustomerFollowRecord();
                    record.setCustomerId(customer.getId());
                    record.setCustomerSituation(dto.getCustomerSituation());
                    record.setFollowTime(followTime);
                    record.setFollowType(2);
                    if (extractedDate != null) {
                        record.setExtractedDate(extractedDate);
                    }
                    customerFollowRecordService.insertCustomerFollowRecord(record);

                    // 更新客户的最后跟进时间
                    customer.setLastFollowTime(followTime);
                    customerInfoMapper.updateCustomerInfo(customer);
                }
                CustomerInfo afterCustomer = customerInfoMapper.selectCustomerInfoById(customer.getId());
                if (isUpdate) {
                    recordUpdateChangeLog(beforeCustomer, afterCustomer, "normal_import");
                } else {
                    recordCreateChangeLog(afterCustomer, "normal_import");
                }
            } catch (Exception e) {
                failureNum++;
                failureMsg.append("<br/>第").append(i + 1).append("行：导入失败，").append(e.getMessage());
            }
        }

        if (failureNum > 0) {
            return "导入完成！新增 " + insertNum + " 条，更新 " + updateNum + " 条，失败 " + failureNum + " 条：" + failureMsg.toString();
        }
        return "导入成功！新增 " + insertNum + " 条，更新 " + updateNum + " 条";
    }

    @Override
    public Map<String, Object> getCustomerStatistics(CustomerInfo customerInfo) {
        CustomerInfo scope = customerInfo == null ? new CustomerInfo() : customerInfo;
        customerVisibilityHelper.applyScopedCustomerFilter(scope);
        Map<String, Object> result = customerInfoMapper.selectCustomerStatistics(scope);
        result.put("regionDistribution", customerInfoMapper.selectRegionDistribution(scope));
        result.put("areaDistribution", customerInfoMapper.selectAreaDistribution(scope));
        result.put("categoryDistribution", customerInfoMapper.selectCustomerCategoryDistribution(scope));
        result.put("industryDistribution", customerInfoMapper.selectIndustryDistribution(scope));
        result.put("mainProductDistribution", customerInfoMapper.selectMainProductDistribution(scope));
        CustomerInfo optionScope = new CustomerInfo();
        customerVisibilityHelper.applyScopedCustomerFilter(optionScope);
        result.put("salesAgentOptions", customerInfoMapper.selectSalesAgentOptions(optionScope));
        // 公海页「本月已认领」：与当前用户相关，与列表数据范围无关
        result.put("monthClaimCount", customerInfoMapper.countMonthlyClaimedCustomers(SecurityUtils.getUserId()));
        return result;
    }

    @Override
    public Map<String, Object> getCustomerPortraitStatistics(CustomerInfo customerInfo) {
        CustomerInfo scope = customerInfo == null ? new CustomerInfo() : customerInfo;
        scope.getParams().put("months", 12);
        customerVisibilityHelper.applyScopedCustomerFilter(scope);

        Map<String, Object> result = new HashMap<>();
        result.put("summary", customerInfoMapper.selectCustomerPortraitSummary(scope));
        result.put("statusDistribution", customerInfoMapper.selectCustomerStatusDistribution(scope));
        result.put("categoryDistribution", customerInfoMapper.selectCustomerCategoryDistribution(scope));
        result.put("intentionDistribution", customerInfoMapper.selectIntentionDistribution(scope));
        result.put("channelDistribution", customerInfoMapper.selectVisitChannelDistribution(scope));
        result.put("industryDistribution", customerInfoMapper.selectIndustryDistribution(scope));
        result.put("regionDistribution", customerInfoMapper.selectRegionDistribution(scope));
        result.put("areaDistribution", customerInfoMapper.selectAreaDistribution(scope));
        result.put("monthlyTrend", customerInfoMapper.selectCustomerMonthlyTrend(scope));
        result.put("channelTrend", customerInfoMapper.selectVisitChannelMonthlyTrend(scope));
        return result;
    }

    @Override
    public int claimCustomer(Long customerId, Long userId, String userName) {
        CustomerInfo ci = customerInfoMapper.selectCustomerInfoById(customerId);
        if (ci == null) {
            throw new ServiceException("客户不存在");
        }
        if (ci.getIsInPool() == null || ci.getIsInPool() != 1) {
            throw new ServiceException("该客户不在公海池，无法认领");
        }
        if (!customerVisibilityHelper.canAccessCustomer(ci)) {
            throw new ServiceException("无权认领该客户");
        }

        int monthlyClaimedCount = customerInfoMapper.countMonthlyClaimedCustomers(userId);
        int monthlyClaimLimit = poolConfigService.getConfigValueAsInt("monthly_claim_limit", 10);
        if (monthlyClaimedCount >= monthlyClaimLimit) {
            throw new ServiceException("本月已领取" + monthlyClaimLimit + "个客户，无法继续领取");
        }

        int rows = customerInfoMapper.claimCustomer(customerId, userId, userName);
        if (rows > 0) {
            CustomerInfo after = customerInfoMapper.selectCustomerInfoById(customerId);
            recordUpdateChangeLog(ci, after, "claim", userId, userName);
            customerReminderService.clearActiveFollowReminders(customerId);
            customerReminderService.remindAssigned(after == null ? ci : after, userId, userName, "认领");
        }
        return rows;
    }

    @Override
    public int releaseCustomerToPool(Long customerId) {
        CustomerInfo ci = customerInfoMapper.selectCustomerInfoById(customerId);
        if (ci == null) {
            throw new ServiceException("客户不存在");
        }
        if (!customerVisibilityHelper.canAccessCustomer(ci)) {
            throw new ServiceException("无权将该客户释放到公海池");
        }
        int rows = customerInfoMapper.releaseCustomerToPool(customerId);
        if (rows > 0) {
            CustomerInfo after = customerInfoMapper.selectCustomerInfoById(customerId);
            recordUpdateChangeLog(ci, after, "release_pool");
            customerReminderService.clearActiveFollowReminders(customerId);
            customerReminderService.remindPoolEntered(ci);
        }
        return rows;
    }

    @Override
    public int transferCustomer(Long customerId, Long targetUserId, String targetUserName) {
        CustomerInfo ci = customerInfoMapper.selectCustomerInfoById(customerId);
        if (ci == null) {
            throw new ServiceException("客户不存在");
        }
        if (!customerVisibilityHelper.canAccessCustomer(ci)) {
            throw new ServiceException("无权转移该客户");
        }
        int rows = customerInfoMapper.transferCustomer(customerId, targetUserId, targetUserName);
        if (rows > 0) {
            CustomerInfo after = customerInfoMapper.selectCustomerInfoById(customerId);
            recordUpdateChangeLog(ci, after, "transfer");
            customerReminderService.clearActiveFollowReminders(customerId);
            customerReminderService.remindAssigned(after == null ? ci : after, targetUserId, targetUserName, "转移");
        }
        return rows;
    }

    @Override
    public int adminAssignCustomer(Long customerId, Long targetUserId, String targetUserName) {
        CustomerInfo ci = customerInfoMapper.selectCustomerInfoById(customerId);
        if (ci == null) {
            throw new ServiceException("客户不存在");
        }
        int rows = customerInfoMapper.adminAssignCustomer(customerId, targetUserId, targetUserName);
        if (rows > 0) {
            CustomerInfo after = customerInfoMapper.selectCustomerInfoById(customerId);
            recordUpdateChangeLog(ci, after, "admin_assign");
            customerReminderService.clearActiveFollowReminders(customerId);
            customerReminderService.remindAssigned(after == null ? ci : after, targetUserId, targetUserName, "分配");
        }
        return rows;
    }

    @Override
    public List<Map<String, Object>> selectDailyNewCustomerCount(int days) {
        CustomerInfo scope = new CustomerInfo();
        scope.getParams().put("days", days);
        customerVisibilityHelper.applyScopedCustomerFilter(scope);
        return customerInfoMapper.selectDailyNewCustomerCount(scope);
    }

    @Override
    public List<Map<String, Object>> selectIntentionDistribution() {
        CustomerInfo scope = new CustomerInfo();
        customerVisibilityHelper.applyScopedCustomerFilter(scope);
        return customerInfoMapper.selectIntentionDistribution(scope);
    }

    @Override
    public List<Map<String, Object>> selectMonthlyConversionRate(int months) {
        CustomerInfo scope = new CustomerInfo();
        scope.getParams().put("months", months);
        customerVisibilityHelper.applyScopedCustomerFilter(scope);
        return customerInfoMapper.selectMonthlyConversionRate(scope);
    }

    private void recordCreateChangeLog(CustomerInfo after, String source) {
        if (customerChangeLogService != null) {
            customerChangeLogService.recordCreate(after, source, SecurityUtils.getUserId(), SecurityUtils.getUsername());
        }
    }

    private void recordUpdateChangeLog(CustomerInfo before, CustomerInfo after, String source) {
        recordUpdateChangeLog(before, after, source, SecurityUtils.getUserId(), SecurityUtils.getUsername());
    }

    private void recordUpdateChangeLog(CustomerInfo before, CustomerInfo after, String source, Long operatorId, String operatorName) {
        if (customerChangeLogService != null) {
            customerChangeLogService.recordUpdate(before, after, source, operatorId, operatorName);
        }
    }

    private void recordDeleteChangeLog(CustomerInfo before, String source) {
        if (customerChangeLogService != null) {
            customerChangeLogService.recordDelete(before, source, SecurityUtils.getUserId(), SecurityUtils.getUsername());
        }
    }
}
