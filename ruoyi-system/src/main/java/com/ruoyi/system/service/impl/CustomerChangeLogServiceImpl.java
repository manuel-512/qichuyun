package com.ruoyi.system.service.impl;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.system.domain.CustomerChangeLog;
import com.ruoyi.system.domain.CustomerInfo;
import com.ruoyi.system.mapper.CustomerChangeLogMapper;
import com.ruoyi.system.service.ICustomerChangeLogService;

@Service
public class CustomerChangeLogServiceImpl implements ICustomerChangeLogService
{
    private static final int VALUE_LIMIT = 1000;
    private static final SimpleDateFormat DATE_FORMAT = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

    @Autowired
    private CustomerChangeLogMapper customerChangeLogMapper;

    private final List<FieldDef> fields = buildFields();

    @Override
    public List<CustomerChangeLog> selectCustomerChangeLogList(CustomerChangeLog log)
    {
        return customerChangeLogMapper.selectCustomerChangeLogList(log);
    }

    @Override
    public void recordCreate(CustomerInfo after, String source, Long operatorId, String operatorName)
    {
        recordUpdate(null, after, source, operatorId, operatorName, null, null, null, null);
    }

    @Override
    public void recordCreate(CustomerInfo after, String source, Long operatorId, String operatorName,
                             Long batchId, String sourceFileName, String sourceSheet, Integer sourceRow)
    {
        recordUpdate(null, after, source, operatorId, operatorName, batchId, sourceFileName, sourceSheet, sourceRow);
    }

    @Override
    public void recordUpdate(CustomerInfo before, CustomerInfo after, String source, Long operatorId, String operatorName)
    {
        recordUpdate(before, after, source, operatorId, operatorName, null, null, null, null);
    }

    @Override
    public void recordUpdate(CustomerInfo before, CustomerInfo after, String source, Long operatorId, String operatorName,
                             Long batchId, String sourceFileName, String sourceSheet, Integer sourceRow)
    {
        if (after == null)
        {
            return;
        }
        String changeType = before == null ? "create" : "update";
        for (FieldDef field : fields)
        {
            String oldValue = before == null ? null : normalizeValue(field.reader.apply(before));
            String newValue = normalizeValue(field.reader.apply(after));
            if (before != null && Objects.equals(oldValue, newValue))
            {
                continue;
            }
            if (before == null && StringUtils.isEmpty(newValue))
            {
                continue;
            }
            CustomerChangeLog log = new CustomerChangeLog();
            log.setCustomerId(after.getId());
            log.setCustomerName(limit(after.getCustomerName(), 100));
            log.setChangeType(changeType);
            log.setChangeSource(source);
            log.setFieldName(field.name);
            log.setFieldLabel(field.label);
            log.setOldValue(limit(oldValue, VALUE_LIMIT));
            log.setNewValue(limit(newValue, VALUE_LIMIT));
            log.setOperatorId(operatorId);
            log.setOperatorName(operatorName);
            log.setBatchId(batchId);
            log.setSourceFileName(limit(sourceFileName, 255));
            log.setSourceSheet(limit(sourceSheet, 100));
            log.setSourceRow(sourceRow);
            log.setOperateTime(new Date());
            customerChangeLogMapper.insertCustomerChangeLog(log);
        }
    }

    @Override
    public void recordDelete(CustomerInfo before, String source, Long operatorId, String operatorName)
    {
        recordDelete(before, source, operatorId, operatorName, null, null, null, null);
    }

    @Override
    public void recordDelete(CustomerInfo before, String source, Long operatorId, String operatorName,
                             Long batchId, String sourceFileName, String sourceSheet, Integer sourceRow)
    {
        if (before == null)
        {
            return;
        }
        for (FieldDef field : fields)
        {
            String oldValue = normalizeValue(field.reader.apply(before));
            if (StringUtils.isEmpty(oldValue))
            {
                continue;
            }
            CustomerChangeLog log = new CustomerChangeLog();
            log.setCustomerId(before.getId());
            log.setCustomerName(limit(before.getCustomerName(), 100));
            log.setChangeType("delete");
            log.setChangeSource(source);
            log.setFieldName(field.name);
            log.setFieldLabel(field.label);
            log.setOldValue(limit(oldValue, VALUE_LIMIT));
            log.setNewValue(null);
            log.setOperatorId(operatorId);
            log.setOperatorName(operatorName);
            log.setBatchId(batchId);
            log.setSourceFileName(limit(sourceFileName, 255));
            log.setSourceSheet(limit(sourceSheet, 100));
            log.setSourceRow(sourceRow);
            log.setOperateTime(new Date());
            customerChangeLogMapper.insertCustomerChangeLog(log);
        }
    }

    private static List<FieldDef> buildFields()
    {
        List<FieldDef> list = new ArrayList<>();
        list.add(new FieldDef("customerName", "企业名称", CustomerInfo::getCustomerName));
        list.add(new FieldDef("visitStatus", "台账状态", CustomerInfo::getVisitStatus));
        list.add(new FieldDef("visitCount", "到访次数", c -> c.getVisitCount()));
        list.add(new FieldDef("contactPerson", "联系人", CustomerInfo::getContactPerson));
        list.add(new FieldDef("gender", "性别", CustomerInfo::getGender));
        list.add(new FieldDef("contactPhone", "联系电话", CustomerInfo::getContactPhone));
        list.add(new FieldDef("intention", "意向", CustomerInfo::getIntention));
        list.add(new FieldDef("region", "区域", CustomerInfo::getRegion));
        list.add(new FieldDef("companyAddress", "企业地址", CustomerInfo::getCompanyAddress));
        list.add(new FieldDef("industryType", "行业代码/类别", CustomerInfo::getIndustryType));
        list.add(new FieldDef("mainProducts", "主营产品", CustomerInfo::getMainProducts));
        list.add(new FieldDef("outputValue", "上年产值/万", CustomerInfo::getOutputValue));
        list.add(new FieldDef("taxRevenue", "上年税收/万", CustomerInfo::getTaxRevenue));
        list.add(new FieldDef("siteNature", "场地性质", CustomerInfo::getSiteNature));
        list.add(new FieldDef("rent", "租金/元", CustomerInfo::getRent));
        list.add(new FieldDef("area", "面积㎡", CustomerInfo::getArea));
        list.add(new FieldDef("painPoints", "企业痛点", CustomerInfo::getPainPoints));
        list.add(new FieldDef("dealResistance", "成交抗性", CustomerInfo::getDealResistance));
        list.add(new FieldDef("requiredArea", "需求面积/㎡", CustomerInfo::getRequiredArea));
        list.add(new FieldDef("requiredLayout", "需求户型", CustomerInfo::getRequiredLayout));
        list.add(new FieldDef("dormitoryCount", "宿舍数量", c -> c.getDormitoryCount()));
        list.add(new FieldDef("parkingSpaces", "车位", c -> c.getParkingSpaces()));
        list.add(new FieldDef("visitDate", "到访日期", CustomerInfo::getVisitDate));
        list.add(new FieldDef("visitChannel", "到访渠道", CustomerInfo::getVisitChannel));
        list.add(new FieldDef("customerSituation", "客情", CustomerInfo::getCustomerSituation));
        list.add(new FieldDef("customerCategory", "客户分类", CustomerInfo::getCustomerCategory));
        list.add(new FieldDef("ownerId", "归属人员ID", c -> c.getOwnerId()));
        list.add(new FieldDef("ownerName", "归属人员", CustomerInfo::getOwnerName));
        list.add(new FieldDef("isInPool", "是否公海", c -> c.getIsInPool()));
        list.add(new FieldDef("poolTime", "进入公海时间", CustomerInfo::getPoolTime));
        list.add(new FieldDef("customerStatus", "客户状态", c -> c.getCustomerStatus()));
        list.add(new FieldDef("birthDate", "出生日期", CustomerInfo::getBirthDate));
        list.add(new FieldDef("constellation", "星座", CustomerInfo::getConstellation));
        list.add(new FieldDef("landCategory", "土地类别", CustomerInfo::getLandCategory));
        list.add(new FieldDef("landSupplyPark", "供地/产业园", CustomerInfo::getLandSupplyPark));
        list.add(new FieldDef("registeredCapital", "注册金/万", CustomerInfo::getRegisteredCapital));
        list.add(new FieldDef("requiredFloor", "需求楼层", CustomerInfo::getRequiredFloor));
        list.add(new FieldDef("requiredSpaceNote", "需求备注", CustomerInfo::getRequiredSpaceNote));
        list.add(new FieldDef("follower", "跟单员", CustomerInfo::getFollower));
        list.add(new FieldDef("remark", "备注", CustomerInfo::getRemark));
        list.add(new FieldDef("factoryImages", "厂房图片", CustomerInfo::getFactoryImages));
        list.add(new FieldDef("lastFollowTime", "上次跟进时间", CustomerInfo::getLastFollowTime));
        list.add(new FieldDef("nextFollowTime", "下次跟进时间", CustomerInfo::getNextFollowTime));
        return list;
    }

    private static String normalizeValue(Object value)
    {
        if (value == null)
        {
            return null;
        }
        if (value instanceof Date)
        {
            return DATE_FORMAT.format((Date) value);
        }
        if (value instanceof BigDecimal)
        {
            return ((BigDecimal) value).stripTrailingZeros().toPlainString();
        }
        String text = String.valueOf(value).trim();
        return text.isEmpty() ? null : text;
    }

    private static String limit(String value, int max)
    {
        if (value == null || value.length() <= max)
        {
            return value;
        }
        return value.substring(0, max);
    }

    private static class FieldDef
    {
        private final String name;
        private final String label;
        private final Function<CustomerInfo, Object> reader;

        private FieldDef(String name, String label, Function<CustomerInfo, Object> reader)
        {
            this.name = name;
            this.label = label;
            this.reader = reader;
        }
    }
}
