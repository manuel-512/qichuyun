package com.ruoyi.system.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import com.alibaba.fastjson2.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.common.config.RuoYiConfig;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.common.utils.file.FileUtils;
import com.ruoyi.system.domain.ParkEntryLog;
import com.ruoyi.system.domain.ParkEntryMaterial;
import com.ruoyi.system.domain.ParkEntryOrder;
import com.ruoyi.system.domain.ParkEntryRemind;
import com.ruoyi.system.domain.ParkEntryStep;
import com.ruoyi.system.domain.SysUserNotice;
import com.ruoyi.system.mapper.ParkEntryMapper;
import com.ruoyi.system.mapper.SysUserMapper;
import com.ruoyi.system.service.IParkEntryService;
import com.ruoyi.system.service.IPushNotificationService;
import com.ruoyi.system.service.ISysUserNoticeService;
import com.ruoyi.system.service.ITodoTaskService;

/**
 * 成交档案Service业务层处理
 */
@Service
public class ParkEntryServiceImpl implements IParkEntryService
{
    private static final String STEP_INTENTION = "intention";
    private static final String STEP_BANK_ACCOUNT = "bank_account";
    private static final String STEP_BANK_LOAN = "bank_loan";
    private static final String STEP_POWER = "power";
    private static final String REMIND_TYPE_DEADLINE_2H = "deadline_2h";
    private static final String REMIND_LEVEL_WARNING = "warning";
    private static final String REMIND_STATUS_TODO = "todo";
    private static final String REMIND_STATUS_DONE = "done";
    private static final int TODO_TITLE_MAX = 200;
    private static final int NOTICE_TITLE_MAX = 100;
    private static final int CONTENT_MAX = 500;
    private static final Long SALES_DEPT_ID = 102L;
    private static final Long FINANCE_DEPT_ID = 103L;
    private static final String ROLE_GENERAL_MANAGER = "general_manager";
    private static final int PROCESS_SLA_DAYS = 16;
    private static final String BANK_ACCOUNT_BASIC = "basic";
    private static final String BANK_ACCOUNT_GENERAL = "general";
    private static final String BANK_ACCOUNT_LICENSE = "基本户开户许可证";
    private static final List<String> BANK_ACCOUNT_BASE_MATERIALS = List.of("法人身份证", "公司章程（电子版）", "营业执照正副本原件", "公章", "印鉴", "委托书");
    private static final List<String> SALES_STEPS = List.of("intention", "access", "contract");
    private static final List<String> FINANCE_STEPS = List.of("registration", "bank_account", "bank_limit", "bank_loan", "power");
    private static final Map<String, String> MATERIAL_ALIASES = Map.ofEntries(
        Map.entry("法人身份证复印件", "法人身份证"),
        Map.entry("法人身份证", "法人身份证"),
        Map.entry("公司章程", "公司章程"),
        Map.entry("公司章程（电子版）", "公司章程"),
        Map.entry("营业执照复印件", "营业执照"),
        Map.entry("营业执照正副本原件", "营业执照"),
        Map.entry("购房买卖合同", "商品房买卖合同"),
        Map.entry("商品房买卖合同", "商品房买卖合同")
    );

    private static final List<StepTemplate> STEP_TEMPLATES = List.of(
        new StepTemplate("intention", "意向金缴纳", 1, 1),
        new StepTemplate("access", "准入材料", 2, 2),
        new StepTemplate("registration", "工商注册", 3, 2),
        new StepTemplate("contract", "签约", 4, 3),
        new StepTemplate("bank_account", "银行开户", 5, 3),
        new StepTemplate("bank_limit", "银行提额", 6, 3),
        new StepTemplate("bank_loan", "银行放款", 7, 1),
        new StepTemplate("power", "电力开户", 8, 1)
    );

    private static final Map<String, List<String>> MATERIAL_TEMPLATES = new LinkedHashMap<>();

    static
    {
        MATERIAL_TEMPLATES.put("intention", List.of("签约明细单"));
        MATERIAL_TEMPLATES.put("access", List.of("拟入园项目基本情况表", "项目入驻申请表", "项目建议书制作所需数据表"));
        MATERIAL_TEMPLATES.put("registration", List.of("新企业注册信息表", "股东身份证照片原图", "市场主体自主申报名称信用承诺书",
            "住所（经营场所）信息申报表", "房屋无偿使用证明"));
        MATERIAL_TEMPLATES.put("contract", List.of("入园合同", "商品房买卖合同"));
        MATERIAL_TEMPLATES.put("bank_account", List.of("法人身份证", "公司章程（电子版）", "营业执照正副本原件", "公章", "印鉴", "委托书", "基本户开户许可证"));
        MATERIAL_TEMPLATES.put("bank_limit", List.of("法人身份证复印件", "营业执照正副本原件", "公章", "财务章", "法人章", "签约明细单", "委托书"));
        MATERIAL_TEMPLATES.put("bank_loan", List.of());
        MATERIAL_TEMPLATES.put("power", List.of("法人身份证复印件", "经办人身份证原件", "公章", "营业执照复印件", "购房买卖合同",
            "企业开票信息", "委托书"));
    }

    @Autowired
    private ParkEntryMapper parkEntryMapper;

    @Autowired
    private SysUserMapper sysUserMapper;

    @Autowired
    private ITodoTaskService todoTaskService;

    @Autowired
    private ISysUserNoticeService userNoticeService;

    @Autowired(required = false)
    private IPushNotificationService pushNotificationService;

    @Override
    public List<ParkEntryOrder> selectOrderList(ParkEntryOrder order)
    {
        applyVisibilityScope(order);
        return parkEntryMapper.selectOrderList(order);
    }

    @Override
    public ParkEntryOrder selectOrderById(Long id)
    {
        ParkEntryOrder order = parkEntryMapper.selectOrderById(id);
        ensureOrderVisible(order);
        if (order != null)
        {
            order.setSteps(parkEntryMapper.selectStepsByOrderId(id));
            order.setMaterials(parkEntryMapper.selectMaterialsByOrderId(id));
            order.setLogs(parkEntryMapper.selectLogsByOrderId(id));
            order.setReminds(parkEntryMapper.selectRemindsByOrderId(id));
        }
        return order;
    }

    @Override
    public Map<String, Object> selectStatistics(ParkEntryOrder order)
    {
        applyVisibilityScope(order);
        return parkEntryMapper.selectStatistics(order);
    }

    @Override
    @Transactional
    public int insertOrder(ParkEntryOrder order, Long operatorId, String operatorName)
    {
        ensureCanCreateOrder();
        Date now = new Date();
        if (order.getSalesSpecialistId() == null)
        {
            order.setSalesSpecialistId(operatorId);
            order.setSalesSpecialistName(operatorName);
        }
        if (StringUtils.isBlank(order.getOrderNo()))
        {
            order.setOrderNo(buildOrderNo());
        }
        if (StringUtils.isBlank(order.getCurrentStep()))
        {
            order.setCurrentStep(STEP_INTENTION);
        }
        if (StringUtils.isBlank(order.getStatus()))
        {
            order.setStatus("processing");
        }
        if (order.getDeadlineTime() == null)
        {
            order.setDeadlineTime(deadlineForStep(STEP_INTENTION, now));
        }
        if (order.getProcessDeadlineTime() == null)
        {
            order.setProcessDeadlineTime(deadlineForProcess(now));
        }
        refreshFirstPaymentRatio(order);
        int rows = parkEntryMapper.insertOrder(order);
        initSteps(order, now);
        initMaterials(order);
        insertLog(order.getId(), STEP_INTENTION, "create", "创建成交单", "初始化成交档案工作台", operatorId, operatorName);
        return rows;
    }

    @Override
    @Transactional
    public int updateOrder(ParkEntryOrder order, Long operatorId, String operatorName)
    {
        ParkEntryOrder existing = parkEntryMapper.selectOrderById(order.getId());
        if (existing == null)
        {
            throw new ServiceException("成交单不存在");
        }
        ensureOrderVisible(existing);
        ensureCanOperateStep(existing, existing.getCurrentStep());
        refreshFirstPaymentRatio(order);
        order.setSalesSpecialistId(existing.getSalesSpecialistId());
        order.setSalesSpecialistName(existing.getSalesSpecialistName());
        order.setCurrentStep(existing.getCurrentStep());
        order.setStatus(existing.getStatus());
        order.setDeadlineTime(existing.getDeadlineTime());
        order.setProcessDeadlineTime(existing.getProcessDeadlineTime());
        order.setFinishTime(existing.getFinishTime());
        int rows = parkEntryMapper.updateOrder(order);
        insertLog(order.getId(), existing.getCurrentStep(), "update", "更新基础信息", "更新成交单基础信息", operatorId, operatorName);
        return rows;
    }

    @Override
    @Transactional
    public int deleteOrderByIds(Long[] ids)
    {
        if (!isAdmin())
        {
            throw new ServiceException("只有超级管理员可以删除成交档案");
        }
        deleteMaterialFiles(ids);
        parkEntryMapper.deleteRemindsByOrderIds(ids);
        parkEntryMapper.deleteLogsByOrderIds(ids);
        parkEntryMapper.deleteMaterialsByOrderIds(ids);
        parkEntryMapper.deleteStepsByOrderIds(ids);
        return parkEntryMapper.deleteOrderByIds(ids);
    }

    @Override
    @Transactional
    public int saveStep(ParkEntryStep step, Long operatorId, String operatorName)
    {
        if (step.getOrderId() == null || StringUtils.isBlank(step.getStepCode()))
        {
            throw new ServiceException("节点信息不完整");
        }
        ensureStepEditable(step.getOrderId(), step.getStepCode());
        if (StringUtils.isBlank(step.getStatus()))
        {
            step.setStatus("processing");
        }
        ensureProcessingStepTiming(step);
        step.setHandlerId(operatorId);
        step.setHandlerName(mergeNames(step.getHandlerName(), operatorName));
        int rows = parkEntryMapper.updateStep(step);
        insertLog(step.getOrderId(), step.getStepCode(), "save_step", "保存节点", "保存节点表单和备注", operatorId, operatorName);
        return rows;
    }

    @Override
    @Transactional
    public int completeStep(ParkEntryStep step, Long operatorId, String operatorName)
    {
        ParkEntryStep current = parkEntryMapper.selectStep(step.getOrderId(), step.getStepCode());
        if (current == null)
        {
            throw new ServiceException("当前节点不存在");
        }
        if ("completed".equals(current.getStatus()))
        {
            throw new ServiceException("该节点已完成，不能重复流转");
        }
        ensureCanOperateStep(current.getOrderId(), current.getStepCode());
        validateStepCanComplete(current);
        Date now = new Date();
        current.setStatus("completed");
        current.setFinishTime(now);
        current.setHandlerId(operatorId);
        current.setHandlerName(mergeNames(current.getHandlerName(), operatorName));
        current.setAuditComment(step.getAuditComment());
        current.setRemark(step.getRemark());
        parkEntryMapper.updateStep(current);

        ParkEntryStep next = parkEntryMapper.selectNextStep(step.getOrderId(), current.getStepSort());
        ParkEntryOrder order = new ParkEntryOrder();
        order.setId(step.getOrderId());
        if (next == null)
        {
            order.setStatus("completed");
            order.setCurrentStep(current.getStepCode());
            order.setFinishTime(now);
        }
        else
        {
            startStep(next, now);
            parkEntryMapper.updateStep(next);
            order.setStatus("processing");
            order.setCurrentStep(next.getStepCode());
            order.setDeadlineTime(next.getDeadlineTime());
        }
        parkEntryMapper.updateOrder(order);
        insertLog(step.getOrderId(), step.getStepCode(), "complete_step", "完成节点", "完成当前节点并流转下一步", operatorId, operatorName);
        markDeadlineReminderHandled(step.getOrderId(), current.getStepCode(), operatorId, operatorName);
        return 1;
    }

    @Override
    @Transactional
    public int rejectStep(ParkEntryStep step, Long operatorId, String operatorName)
    {
        if (step.getOrderId() == null || StringUtils.isBlank(step.getStepCode()))
        {
            throw new ServiceException("节点信息不完整");
        }
        ensureStepEditable(step.getOrderId(), step.getStepCode());
        ParkEntryStep current = parkEntryMapper.selectStep(step.getOrderId(), step.getStepCode());
        if (current == null)
        {
            throw new ServiceException("节点不存在");
        }
        ParkEntryStep prev = parkEntryMapper.selectPrevStep(step.getOrderId(), current.getStepSort());
        if (prev == null)
        {
            throw new ServiceException("当前已是第一个流程，不能退回上一步");
        }

        Date now = new Date();
        current.setStatus("pending");
        current.setHandlerId(operatorId);
        current.setHandlerName(mergeNames(current.getHandlerName(), operatorName));
        current.setAuditComment(null);
        current.setRemark(step.getRemark());
        int rows = parkEntryMapper.updateStep(current);

        startStep(prev, now);
        prev.setAuditComment("退回补材料");
        parkEntryMapper.updateStep(prev);

        ParkEntryOrder order = new ParkEntryOrder();
        order.setId(step.getOrderId());
        order.setCurrentStep(prev.getStepCode());
        order.setStatus("waiting_material");
        order.setDeadlineTime(prev.getDeadlineTime());
        parkEntryMapper.updateOrder(order);
        insertLog(step.getOrderId(), prev.getStepCode(), "reject_step", "退回补材料", "退回到" + prev.getStepName() + "补材料", operatorId, operatorName);
        markDeadlineReminderHandled(step.getOrderId(), current.getStepCode(), operatorId, operatorName);
        return rows;
    }

    @Override
    @Transactional
    public int saveMaterial(ParkEntryMaterial material, Long operatorId, String operatorName)
    {
        if (material.getId() == null)
        {
            throw new ServiceException("材料ID不能为空");
        }
        ParkEntryMaterial dbMaterial = parkEntryMapper.selectMaterialById(material.getId());
        if (dbMaterial == null)
        {
            throw new ServiceException("材料不存在");
        }
        ensureStepEditable(dbMaterial.getOrderId(), dbMaterial.getStepCode());
        if (STEP_BANK_ACCOUNT.equals(dbMaterial.getStepCode()) && BANK_ACCOUNT_LICENSE.equals(dbMaterial.getMaterialName()))
        {
            ParkEntryStep step = parkEntryMapper.selectStep(dbMaterial.getOrderId(), dbMaterial.getStepCode());
            if (step == null || !BANK_ACCOUNT_GENERAL.equals(resolveBankAccountStage(step.getFormJson())))
            {
                throw new ServiceException("基本户开户许可证需进入一般户阶段后再上传");
            }
        }
        if (StringUtils.isBlank(material.getFilePath()))
        {
            throw new ServiceException("请先上传文件");
        }
        material.setOrderId(dbMaterial.getOrderId());
        material.setStepCode(dbMaterial.getStepCode());
        material.setMaterialName(dbMaterial.getMaterialName());
        Date now = new Date();
        material.setUploadBy(operatorName);
        material.setUploadTime(now);
        material.setAuditStatus("approved");
        material.setAuditBy(operatorName);
        material.setAuditTime(now);
        int rows = parkEntryMapper.updateMaterial(material);
        markStepHandler(material.getOrderId(), material.getStepCode(), operatorId, operatorName);
        insertLog(material.getOrderId(), material.getStepCode(), "save_material", "保存材料", material.getMaterialName(), operatorId, operatorName);
        return rows;
    }

    @Override
    @Transactional
    public int remindUpcomingDeadlines()
    {
        List<ParkEntryOrder> orders = parkEntryMapper.selectDeadlineReminderCandidates();
        int notifiedCount = 0;
        for (ParkEntryOrder order : orders)
        {
            if (order == null || order.getId() == null || StringUtils.isBlank(order.getCurrentStep()))
            {
                continue;
            }
            String stepCode = order.getCurrentStep();
            ParkEntryStep step = parkEntryMapper.selectStep(order.getId(), stepCode);
            if (step == null || step.getDeadlineTime() == null || !"processing".equals(step.getStatus()))
            {
                continue;
            }
            ParkEntryRemind existing = parkEntryMapper.selectRemindByOrderStepType(order.getId(), stepCode, REMIND_TYPE_DEADLINE_2H);
            if (existing != null)
            {
                continue;
            }

            String title = truncate("成交档案临期提醒", TODO_TITLE_MAX);
            String content = buildDeadlineContent(order, step);
            ParkEntryRemind remind = new ParkEntryRemind();
            remind.setOrderId(order.getId());
            remind.setStepCode(stepCode);
            remind.setRemindType(REMIND_TYPE_DEADLINE_2H);
            remind.setRemindLevel(REMIND_LEVEL_WARNING);
            remind.setRemindTitle(title);
            remind.setRemindContent(content);
            remind.setStatus(REMIND_STATUS_TODO);
            parkEntryMapper.insertRemind(remind);

            List<SysUser> targetUsers = selectStepTargetUsers(stepCode);
            for (SysUser user : targetUsers)
            {
                Long userId = user.getUserId();
                if (userId == null)
                {
                    continue;
                }
                String userName = displayUserName(user);
                String businessType = deadlineTodoType(stepCode);
                todoTaskService.createOrUpdateTodo(userId, userName, businessType, order.getId(), title, content);
                insertUserNotice(userId, title, content);
                sendDeadlinePush(userId, title, content, order, step, businessType);
                notifiedCount++;
            }
        }
        return notifiedCount;
    }

    @Override
    public boolean isParkEntryReminderType(String businessType)
    {
        return businessType != null && businessType.startsWith(TYPE_DEADLINE_PREFIX);
    }

    private List<SysUser> selectStepTargetUsers(String stepCode)
    {
        Long deptId = SALES_STEPS.contains(stepCode) ? SALES_DEPT_ID : FINANCE_STEPS.contains(stepCode) ? FINANCE_DEPT_ID : null;
        if (deptId == null)
        {
            return List.of();
        }
        SysUser query = new SysUser();
        query.setDeptId(deptId);
        query.setStatus("0");
        return sysUserMapper.selectUserList(query);
    }

    private String buildDeadlineContent(ParkEntryOrder order, ParkEntryStep step)
    {
        String companyName = safeCompanyName(order);
        String stepName = StringUtils.isBlank(step.getStepName()) ? "当前节点" : step.getStepName();
        String deadlineText = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(step.getDeadlineTime());
        return truncate(String.format("成交客户「%s」的「%s」节点将在%s截止，请尽快完成。", companyName, stepName, deadlineText), CONTENT_MAX);
    }

    private void insertUserNotice(Long userId, String title, String content)
    {
        SysUserNotice notice = new SysUserNotice();
        notice.setUserId(userId);
        notice.setTitle(truncate(title, NOTICE_TITLE_MAX));
        notice.setContent(truncate(content, CONTENT_MAX));
        notice.setType("1");
        notice.setStatus("0");
        userNoticeService.insertUserNotice(notice);
    }

    private void sendDeadlinePush(Long userId, String title, String content, ParkEntryOrder order, ParkEntryStep step, String businessType)
    {
        if (pushNotificationService == null)
        {
            return;
        }
        JSONObject payload = new JSONObject();
        payload.put("type", "parkEntry");
        payload.put("action", "deadline");
        payload.put("businessType", businessType);
        payload.put("businessId", order.getId());
        payload.put("orderId", order.getId());
        payload.put("stepCode", step.getStepCode());
        payload.put("stepName", step.getStepName());
        pushNotificationService.sendPushToUser(userId, title, content, payload.toJSONString());
    }

    private void markDeadlineReminderHandled(Long orderId, String stepCode, Long operatorId, String operatorName)
    {
        if (orderId == null || StringUtils.isBlank(stepCode))
        {
            return;
        }
        ParkEntryRemind remind = parkEntryMapper.selectRemindByOrderStepType(orderId, stepCode, REMIND_TYPE_DEADLINE_2H);
        if (remind != null)
        {
            remind.setStatus(REMIND_STATUS_DONE);
            remind.setHandlerId(operatorId);
            remind.setHandlerName(operatorName);
            remind.setHandleTime(new Date());
            parkEntryMapper.updateRemindStatus(remind);
        }
        todoTaskService.completeTodo(orderId, deadlineTodoType(stepCode));
    }

    private String deadlineTodoType(String stepCode)
    {
        return TYPE_DEADLINE_PREFIX + stepCode;
    }

    private String displayUserName(SysUser user)
    {
        if (user == null)
        {
            return "";
        }
        if (!StringUtils.isBlank(user.getRealName()))
        {
            return user.getRealName();
        }
        if (!StringUtils.isBlank(user.getNickName()))
        {
            return user.getNickName();
        }
        return user.getUserName();
    }

    private String safeCompanyName(ParkEntryOrder order)
    {
        if (order == null || StringUtils.isBlank(order.getCompanyName()))
        {
            return "未命名客户";
        }
        return order.getCompanyName().trim();
    }

    private String truncate(String value, int maxLength)
    {
        if (value == null || value.length() <= maxLength)
        {
            return value;
        }
        return value.substring(0, maxLength);
    }

    private void applyVisibilityScope(ParkEntryOrder order)
    {
        if (order == null)
        {
            return;
        }
        ensureCanAccessParkEntry();
        if (isSalesDept() && !isAdmin())
        {
            order.setVisibleSalesSpecialistId(currentUserId());
        }
    }

    private void ensureOrderVisible(ParkEntryOrder order)
    {
        if (order == null)
        {
            return;
        }
        ensureCanAccessParkEntry();
        if (isSalesDept() && !isAdmin() && !currentUserId().equals(order.getSalesSpecialistId()))
        {
            throw new ServiceException("招商部只能查看自己创建的成交客户");
        }
    }

    private void ensureCanCreateOrder()
    {
        if (isAdmin() || isSalesDept())
        {
            return;
        }
        throw new ServiceException("只有招商部可以创建成交客户");
    }

    private void ensureCanAccessParkEntry()
    {
        if (isAdmin() || isGeneralManager() || isSalesDept() || isFinanceDept())
        {
            return;
        }
        throw new ServiceException("无成交档案访问权限");
    }

    private void ensureCanOperateStep(Long orderId, String stepCode)
    {
        ParkEntryOrder order = parkEntryMapper.selectOrderById(orderId);
        if (order == null)
        {
            throw new ServiceException("成交单不存在");
        }
        ensureCanOperateStep(order, stepCode);
    }

    private void ensureCanOperateStep(ParkEntryOrder order, String stepCode)
    {
        ensureOrderVisible(order);
        if (isAdmin())
        {
            return;
        }
        if (isGeneralManager())
        {
            throw new ServiceException("总经理仅可查看成交档案，不能办理流程");
        }
        if (isSalesDept())
        {
            if (!currentUserId().equals(order.getSalesSpecialistId()))
            {
                throw new ServiceException("招商部只能办理自己创建的成交客户");
            }
            if (SALES_STEPS.contains(stepCode))
            {
                return;
            }
            throw new ServiceException("该节点由财务部办理");
        }
        if (isFinanceDept())
        {
            if (FINANCE_STEPS.contains(stepCode))
            {
                return;
            }
            throw new ServiceException("该节点由招商部办理");
        }
        throw new ServiceException("无成交档案办理权限");
    }

    private void markStepHandler(Long orderId, String stepCode, Long operatorId, String operatorName)
    {
        ParkEntryStep step = parkEntryMapper.selectStep(orderId, stepCode);
        if (step == null)
        {
            return;
        }
        step.setHandlerId(operatorId);
        step.setHandlerName(mergeNames(step.getHandlerName(), operatorName));
        parkEntryMapper.updateStep(step);
    }

    private String mergeNames(String names, String operatorName)
    {
        if (StringUtils.isBlank(operatorName))
        {
            return names;
        }
        if (StringUtils.isBlank(names))
        {
            return operatorName;
        }
        for (String name : names.split("、"))
        {
            if (operatorName.equals(name))
            {
                return names;
            }
        }
        return names + "、" + operatorName;
    }

    private boolean isAdmin()
    {
        return SecurityUtils.isAdmin(currentUserId());
    }

    private boolean isGeneralManager()
    {
        LoginUser loginUser = SecurityUtils.getLoginUser();
        if (loginUser.getUser() == null || loginUser.getUser().getRoles() == null)
        {
            return false;
        }
        for (SysRole role : loginUser.getUser().getRoles())
        {
            if (ROLE_GENERAL_MANAGER.equals(role.getRoleKey()))
            {
                return true;
            }
        }
        return false;
    }

    private boolean isSalesDept()
    {
        return SALES_DEPT_ID.equals(SecurityUtils.getDeptId());
    }

    private boolean isFinanceDept()
    {
        return FINANCE_DEPT_ID.equals(SecurityUtils.getDeptId());
    }

    private Long currentUserId()
    {
        return SecurityUtils.getUserId();
    }

    private void ensureStepEditable(Long orderId, String stepCode)
    {
        ensureCurrentStep(orderId, stepCode);
        ParkEntryStep step = parkEntryMapper.selectStep(orderId, stepCode);
        if (step == null)
        {
            throw new ServiceException("节点不存在");
        }
        if ("completed".equals(step.getStatus()))
        {
            throw new ServiceException("该节点已完成，不能继续修改");
        }
        ensureCanOperateStep(orderId, stepCode);
    }

    private void ensureCurrentStep(Long orderId, String stepCode)
    {
        ParkEntryOrder order = parkEntryMapper.selectOrderById(orderId);
        if (order == null)
        {
            throw new ServiceException("成交单不存在");
        }
        if (!stepCode.equals(order.getCurrentStep()))
        {
            StepTemplate currentTemplate = findTemplate(order.getCurrentStep());
            throw new ServiceException("请按流程顺序办理，当前只能处理：" + (currentTemplate == null ? order.getCurrentStep() : currentTemplate.name));
        }
    }

    private void validateStepCanComplete(ParkEntryStep step)
    {
        ensureCurrentStep(step.getOrderId(), step.getStepCode());
        ParkEntryOrder order = parkEntryMapper.selectOrderById(step.getOrderId());
        if (order == null)
        {
            throw new ServiceException("成交单不存在");
        }
        validateRequiredFields(order, step.getStepCode());
        validateStepForm(step);
        List<ParkEntryMaterial> materials = parkEntryMapper.selectMaterialsByOrderAndStep(step.getOrderId(), step.getStepCode());
        List<ParkEntryMaterial> allMaterials = parkEntryMapper.selectMaterialsByOrderId(step.getOrderId());
        List<String> missingMaterials = new ArrayList<>();
        if (STEP_BANK_ACCOUNT.equals(step.getStepCode()))
        {
            validateBankAccountMaterials(step.getFormJson(), allMaterials, missingMaterials);
        }
        else
        {
            for (ParkEntryMaterial material : materials)
            {
                if (!"1".equals(material.getRequiredFlag()))
                {
                    continue;
                }
                if (!hasUploadedMaterial(allMaterials, material.getMaterialName()))
                {
                    missingMaterials.add(material.getMaterialName());
                }
            }
        }
        if (!missingMaterials.isEmpty())
        {
            throw new ServiceException("必传材料未上传：" + String.join("、", missingMaterials));
        }
    }

    private void validateRequiredFields(ParkEntryOrder order, String stepCode)
    {
        List<String> missingFields = new ArrayList<>();
        if ("intention".equals(stepCode))
        {
            addIfBlank(missingFields, order.getCompanyName(), "企业名称");
            addIfBlank(missingFields, order.getContactPhone(), "联系电话");
            addIfBlank(missingFields, order.getLegalPerson(), "法人姓名");
            addIfBlank(missingFields, order.getParkName(), "园区");
            addIfBlank(missingFields, order.getFactoryRoomNo(), "厂房/房源号");
            addIfBlank(missingFields, order.getDormitoryRoomNo(), "宿舍/房源号");
            addIfNull(missingFields, order.getArea(), "面积");
            addIfNull(missingFields, order.getTotalHousePayment(), "总房款");
            addIfNull(missingFields, order.getFirstPaymentAmount(), "首付款金额");
            addIfNull(missingFields, order.getFirstPaymentRatio(), "首付款比例");
            addIfNull(missingFields, order.getLoanAmount(), "贷款金额");
            addIfNull(missingFields, order.getAnnualInterestRate(), "年利率");
            addIfBlank(missingFields, order.getBankName(), "银行");
            if (order.getDepositDate() == null)
            {
                missingFields.add("意向金缴纳日期");
            }
        }
        else if ("access".equals(stepCode) && order.getAccessDate() == null)
        {
            missingFields.add("准入日期");
        }
        else if ("registration".equals(stepCode))
        {
            addIfBlank(missingFields, order.getLegalPerson(), "法人姓名");
        }
        else if ("contract".equals(stepCode))
        {
            if (order.getContractDate() == null)
            {
                missingFields.add("签约日期");
            }
        }
        else if (STEP_BANK_LOAN.equals(stepCode))
        {
            if (order.getLoanDate() == null)
            {
                missingFields.add("放款日期");
            }
            addIfNull(missingFields, order.getLoanDisbursementAmount(), "放款金额");
        }
        else if (STEP_POWER.equals(stepCode))
        {
            addIfBlank(missingFields, order.getPowerLegalName(), "法人姓名");
            addIfBlank(missingFields, order.getPowerLegalPhone(), "法人联系电话");
            addIfBlank(missingFields, order.getPowerFinanceName(), "财务姓名");
            addIfBlank(missingFields, order.getPowerFinancePhone(), "财务联系电话");
            addIfBlank(missingFields, order.getPowerElectricName(), "电气姓名");
            addIfBlank(missingFields, order.getPowerElectricPhone(), "电气联系电话");
        }

        if (!missingFields.isEmpty())
        {
            throw new ServiceException("关键字段未填写：" + String.join("、", missingFields));
        }
    }

    private void validateStepForm(ParkEntryStep step)
    {
        if (!"registration".equals(step.getStepCode()) && !STEP_BANK_ACCOUNT.equals(step.getStepCode()))
        {
            return;
        }
        String formJson = step.getFormJson();
        if ("registration".equals(step.getStepCode()) && (StringUtils.isBlank(formJson)
            || (!formJson.contains("\"developmentZoneApproved\":true") && !formJson.contains("开发区已审核同意并签字"))))
        {
            throw new ServiceException("请先确认开发区已审核同意并签字");
        }
        if (STEP_BANK_ACCOUNT.equals(step.getStepCode()) && !BANK_ACCOUNT_GENERAL.equals(resolveBankAccountStage(formJson)))
        {
            throw new ServiceException("请先完成基本户开户，再进入一般户并上传基本户开户许可证");
        }
    }

    private void validateBankAccountMaterials(String formJson, List<ParkEntryMaterial> materials, List<String> missingMaterials)
    {
        String accountStage = resolveBankAccountStage(formJson);
        for (String materialName : BANK_ACCOUNT_BASE_MATERIALS)
        {
            validateNamedMaterial(materials, materialName, missingMaterials);
        }
        if (BANK_ACCOUNT_GENERAL.equals(accountStage))
        {
            validateNamedMaterial(materials, BANK_ACCOUNT_LICENSE, missingMaterials);
        }
    }

    private void validateNamedMaterial(List<ParkEntryMaterial> materials, String materialName, List<String> missingMaterials)
    {
        if (!hasUploadedMaterial(materials, materialName))
        {
            missingMaterials.add(materialName);
            return;
        }
    }

    private ParkEntryMaterial findMaterial(List<ParkEntryMaterial> materials, String materialName)
    {
        if (materials == null)
        {
            return null;
        }
        for (ParkEntryMaterial material : materials)
        {
            if (isSameMaterial(materialName, material.getMaterialName()))
            {
                return material;
            }
        }
        return null;
    }

    private boolean hasUploadedMaterial(List<ParkEntryMaterial> materials, String materialName)
    {
        if (materials == null)
        {
            return false;
        }
        for (ParkEntryMaterial material : materials)
        {
            if (isSameMaterial(materialName, material.getMaterialName()) && StringUtils.isNotBlank(material.getFilePath()))
            {
                return true;
            }
        }
        return false;
    }

    private boolean isSameMaterial(String materialName, String otherMaterialName)
    {
        return canonicalMaterialName(materialName).equals(canonicalMaterialName(otherMaterialName));
    }

    private String canonicalMaterialName(String materialName)
    {
        if (StringUtils.isBlank(materialName))
        {
            return "";
        }
        return MATERIAL_ALIASES.getOrDefault(materialName, materialName);
    }

    private void addIfBlank(List<String> fields, String value, String label)
    {
        if (StringUtils.isBlank(value))
        {
            fields.add(label);
        }
    }

    private void addIfNull(List<String> fields, Object value, String label)
    {
        if (value == null)
        {
            fields.add(label);
        }
    }

    private void refreshFirstPaymentRatio(ParkEntryOrder order)
    {
        if (order == null || order.getFirstPaymentAmount() == null || order.getTotalHousePayment() == null
            || BigDecimal.ZERO.compareTo(order.getTotalHousePayment()) == 0)
        {
            return;
        }
        BigDecimal ratio = order.getFirstPaymentAmount()
            .multiply(BigDecimal.valueOf(100))
            .divide(order.getTotalHousePayment(), 2, RoundingMode.HALF_UP);
        order.setFirstPaymentRatio(ratio);
    }

    private void initSteps(ParkEntryOrder order, Date now)
    {
        for (StepTemplate template : STEP_TEMPLATES)
        {
            ParkEntryStep step = new ParkEntryStep();
            step.setOrderId(order.getId());
            step.setStepCode(template.code);
            step.setStepName(template.name);
            step.setStepSort(template.sort);
            step.setStatus(template.code.equals(STEP_INTENTION) ? "processing" : "pending");
            if (template.code.equals(STEP_INTENTION))
            {
                startStep(step, now);
            }
            parkEntryMapper.insertStep(step);
        }
    }

    private void initMaterials(ParkEntryOrder order)
    {
        for (Map.Entry<String, List<String>> entry : MATERIAL_TEMPLATES.entrySet())
        {
            int sort = 1;
            for (String materialName : entry.getValue())
            {
                ParkEntryMaterial material = new ParkEntryMaterial();
                material.setOrderId(order.getId());
                material.setStepCode(entry.getKey());
                material.setMaterialCode(entry.getKey() + "_" + sort);
                material.setMaterialName(materialName);
                material.setRequiredFlag(STEP_BANK_ACCOUNT.equals(entry.getKey()) && BANK_ACCOUNT_LICENSE.equals(materialName) ? "0" : "1");
                material.setAuditStatus("pending");
                parkEntryMapper.insertMaterial(material);
                sort++;
            }
        }
    }

    private void deleteMaterialFiles(Long[] ids)
    {
        if (ids == null || ids.length == 0)
        {
            return;
        }
        for (Long id : ids)
        {
            List<ParkEntryMaterial> materials = parkEntryMapper.selectMaterialsByOrderId(id);
            for (ParkEntryMaterial material : materials)
            {
                if (StringUtils.isBlank(material.getFilePath()))
                {
                    continue;
                }
                FileUtils.deleteFile(RuoYiConfig.getProfile() + FileUtils.stripPrefix(material.getFilePath()));
            }
        }
    }

    private void insertLog(Long orderId, String stepCode, String actionType, String actionName, String content, Long operatorId, String operatorName)
    {
        ParkEntryLog log = new ParkEntryLog();
        log.setOrderId(orderId);
        log.setStepCode(stepCode);
        log.setActionType(actionType);
        log.setActionName(actionName);
        log.setActionContent(content);
        log.setOperatorId(operatorId);
        log.setOperatorName(operatorName);
        parkEntryMapper.insertLog(log);
    }

    private StepTemplate findTemplate(String code)
    {
        for (StepTemplate template : STEP_TEMPLATES)
        {
            if (template.code.equals(code))
            {
                return template;
            }
        }
        return null;
    }

    private Date deadlineForStep(String stepCode, Date baseDate)
    {
        StepTemplate template = findTemplate(stepCode);
        int slaDays = template == null ? 7 : template.slaDays;
        return addDays(baseDate, slaDays);
    }

    private Date deadlineForProcess(Date baseDate)
    {
        return addDays(baseDate, PROCESS_SLA_DAYS);
    }

    private void startStep(ParkEntryStep step, Date now)
    {
        if (step == null)
        {
            return;
        }
        Date startTime = now == null ? new Date() : now;
        step.setStatus("processing");
        step.setStartTime(startTime);
        step.setDeadlineTime(deadlineForStep(step.getStepCode(), startTime));
    }

    private void ensureProcessingStepTiming(ParkEntryStep step)
    {
        if (step == null || step.getOrderId() == null || StringUtils.isBlank(step.getStepCode()))
        {
            return;
        }
        ParkEntryStep dbStep = parkEntryMapper.selectStep(step.getOrderId(), step.getStepCode());
        if (dbStep == null || !"processing".equals(dbStep.getStatus()))
        {
            return;
        }
        if (dbStep.getStartTime() != null && dbStep.getDeadlineTime() != null)
        {
            step.setStartTime(dbStep.getStartTime());
            step.setDeadlineTime(dbStep.getDeadlineTime());
            return;
        }
        Date now = new Date();
        Date startTime = dbStep.getStartTime() == null ? now : dbStep.getStartTime();
        step.setStartTime(startTime);
        step.setDeadlineTime(deadlineForStep(step.getStepCode(), startTime));

        ParkEntryOrder order = parkEntryMapper.selectOrderById(step.getOrderId());
        if (order != null && step.getStepCode().equals(order.getCurrentStep()))
        {
            ParkEntryOrder updateOrder = new ParkEntryOrder();
            updateOrder.setId(order.getId());
            updateOrder.setDeadlineTime(step.getDeadlineTime());
            parkEntryMapper.updateOrder(updateOrder);
        }
    }

    private String resolveBankAccountStage(String formJson)
    {
        if (StringUtils.isBlank(formJson))
        {
            return BANK_ACCOUNT_BASIC;
        }
        if (formJson.contains("\"bankAccountStage\":\"general\"") || formJson.contains("\"bankAccountType\":\"general\"") || formJson.contains("一般户"))
        {
            return BANK_ACCOUNT_GENERAL;
        }
        if (formJson.contains("\"bankAccountStage\":\"basic\"") || formJson.contains("\"bankAccountType\":\"basic\"") || formJson.contains("基本户"))
        {
            return BANK_ACCOUNT_BASIC;
        }
        return BANK_ACCOUNT_BASIC;
    }

    private Date addDays(Date date, int days)
    {
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(date == null ? new Date() : date);
        calendar.add(Calendar.DAY_OF_MONTH, days);
        return calendar.getTime();
    }

    private String buildOrderNo()
    {
        String time = new SimpleDateFormat("yyyyMMddHHmmss").format(new Date());
        int suffix = ThreadLocalRandom.current().nextInt(1000, 9999);
        return "PARK" + time + suffix;
    }

    private static class StepTemplate
    {
        private final String code;
        private final String name;
        private final int sort;
        private final int slaDays;

        private StepTemplate(String code, String name, int sort, int slaDays)
        {
            this.code = code;
            this.name = name;
            this.sort = sort;
            this.slaDays = slaDays;
        }
    }
}
