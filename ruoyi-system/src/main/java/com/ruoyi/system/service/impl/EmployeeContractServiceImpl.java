package com.ruoyi.system.service.impl;

import java.io.File;
import java.io.FileInputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.time.Duration;
import java.util.Date;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import org.apache.commons.io.FilenameUtils;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import com.ruoyi.common.config.RuoYiConfig;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.file.FileUploadUtils;
import com.ruoyi.system.config.AiLlmConfig;
import com.ruoyi.system.domain.EmployeeContract;
import com.ruoyi.system.domain.EmployeeProfile;
import com.ruoyi.system.domain.SysUserNotice;
import com.ruoyi.system.domain.TodoTask;
import com.ruoyi.system.mapper.EmployeeContractMapper;
import com.ruoyi.system.mapper.EmployeeProfileMapper;
import com.ruoyi.system.mapper.TodoTaskMapper;
import com.ruoyi.system.service.IEmployeeContractService;
import com.ruoyi.system.service.IPushNotificationService;
import com.ruoyi.system.service.ISysUserNoticeService;
import com.ruoyi.system.service.ITodoTaskService;

@Service
public class EmployeeContractServiceImpl implements IEmployeeContractService
{
    private static final Logger log = LoggerFactory.getLogger(EmployeeContractServiceImpl.class);
    private static final int DEFAULT_REMINDER_DAYS = 30;
    private static final int TEXT_LIMIT = 12000;

    @Autowired
    private EmployeeContractMapper employeeContractMapper;

    @Autowired
    private EmployeeProfileMapper employeeProfileMapper;

    @Autowired
    private TodoTaskMapper todoTaskMapper;

    @Autowired
    private ITodoTaskService todoTaskService;

    @Autowired
    private ISysUserNoticeService userNoticeService;

    @Autowired(required = false)
    private IPushNotificationService pushNotificationService;

    @Autowired
    private AiLlmConfig aiLlmConfig;

    @Override
    public EmployeeContract selectEmployeeContractById(Long id)
    {
        return employeeContractMapper.selectEmployeeContractById(id);
    }

    @Override
    public List<EmployeeContract> selectEmployeeContractList(EmployeeContract employeeContract)
    {
        return employeeContractMapper.selectEmployeeContractList(employeeContract);
    }

    @Override
    public List<EmployeeContract> selectEmployeeContractListByEmployeeId(Long employeeId)
    {
        return employeeContractMapper.selectEmployeeContractListByEmployeeId(employeeId);
    }

    @Override
    public int insertEmployeeContract(EmployeeContract employeeContract)
    {
        prepareContractDefaults(employeeContract);
        if (Integer.valueOf(1).equals(employeeContract.getCurrentFlag()) && employeeContract.getEmployeeId() != null)
        {
            employeeContractMapper.clearCurrentFlagByEmployeeId(employeeContract.getEmployeeId());
        }
        int rows = employeeContractMapper.insertEmployeeContract(employeeContract);
        clearInvalidExpiryTodo(employeeContract);
        return rows;
    }

    @Override
    public int updateEmployeeContract(EmployeeContract employeeContract)
    {
        prepareContractDefaults(employeeContract);
        if (Integer.valueOf(1).equals(employeeContract.getCurrentFlag()) && employeeContract.getEmployeeId() != null)
        {
            employeeContractMapper.clearCurrentFlagByEmployeeId(employeeContract.getEmployeeId());
        }
        int rows = employeeContractMapper.updateEmployeeContract(employeeContract);
        clearInvalidExpiryTodo(employeeContract);
        return rows;
    }

    @Override
    public int deleteEmployeeContractByIds(Long[] ids)
    {
        if (ids != null)
        {
            for (Long id : ids)
            {
                todoTaskService.deleteTodoTaskByBusinessId(id, TYPE_EMPLOYEE_CONTRACT_EXPIRY);
            }
        }
        return employeeContractMapper.deleteEmployeeContractByIds(ids);
    }

    @Override
    public EmployeeContract uploadContract(Long employeeId, MultipartFile file, Long currentUserId, String currentUserName) throws Exception
    {
        if (employeeId == null)
        {
            throw new ServiceException("员工ID不能为空");
        }
        EmployeeProfile employee = employeeProfileMapper.selectEmployeeProfileById(employeeId);
        if (employee == null)
        {
            throw new ServiceException("员工档案不存在");
        }
        String fileUrl = FileUploadUtils.upload(RuoYiConfig.getUploadPath() + "/employee-contract", file);
        EmployeeContract contract = new EmployeeContract();
        contract.setEmployeeId(employeeId);
        contract.setFileName(file.getOriginalFilename());
        contract.setFileType(FilenameUtils.getExtension(file.getOriginalFilename()));
        contract.setFileSize(file.getSize());
        contract.setFileUrl(fileUrl);
        contract.setCurrentFlag(1);
        contract.setContractStatus(0);
        contract.setExtractStatus(0);
        contract.setConfirmedFlag(0);
        contract.setReminderUserId(currentUserId);
        contract.setReminderUserName(currentUserName);
        contract.setReminderDays(DEFAULT_REMINDER_DAYS);
        contract.setCreateBy(currentUserName);
        insertEmployeeContract(contract);
        return extractContract(contract.getId());
    }

    @Override
    public EmployeeContract extractContract(Long contractId)
    {
        EmployeeContract contract = mustGetContract(contractId);
        contract.setExtractStatus(1);
        contract.setExtractError(null);
        employeeContractMapper.updateEmployeeContract(contract);
        try
        {
            String text = extractText(contract);
            JSONObject extracted = extractStructuredFields(contract, text);
            applyExtractedFields(contract, extracted);
            contract.setExtractText(limit(text, TEXT_LIMIT));
            contract.setExtractJson(extracted.toJSONString());
            contract.setExtractStatus(2);
            contract.setConfirmedFlag(0);
            employeeContractMapper.updateEmployeeContract(contract);
        }
        catch (Exception e)
        {
            log.warn("劳动合同提取失败, contractId={}", contractId, e);
            contract.setExtractStatus(3);
            contract.setExtractError(limit(e.getMessage(), 500));
            employeeContractMapper.updateEmployeeContract(contract);
        }
        return employeeContractMapper.selectEmployeeContractById(contractId);
    }

    @Override
    public EmployeeContract confirmExtractedContract(EmployeeContract employeeContract)
    {
        if (employeeContract == null || employeeContract.getId() == null)
        {
            throw new ServiceException("合同ID不能为空");
        }
        employeeContract.setConfirmedFlag(1);
        employeeContract.setExtractStatus(2);
        updateEmployeeContract(employeeContract);
        return employeeContractMapper.selectEmployeeContractById(employeeContract.getId());
    }

    @Override
    public int executeExpiryReminder()
    {
        List<EmployeeContract> contracts = employeeContractMapper.selectExpiringContracts(DEFAULT_REMINDER_DAYS);
        int count = 0;
        for (EmployeeContract contract : contracts)
        {
            if (contract.getReminderUserId() == null)
            {
                continue;
            }
            String dateText = contract.getEndDate() == null ? "" : DateUtils.parseDateToStr("yyyy-MM-dd", contract.getEndDate());
            String title = "劳动合同到期提醒";
            String content = String.format("员工「%s」劳动合同将于%s到期，请及时处理续签或终止流程。",
                emptyToDefault(contract.getEmployeeName(), "未命名员工"), dateText);
            createOrUpdateTodo(contract.getReminderUserId(), contract.getReminderUserName(),
                TYPE_EMPLOYEE_CONTRACT_EXPIRY, contract.getId(), title, content);
            contract.setLastReminderTime(new Date());
            employeeContractMapper.updateLastReminderTime(contract);
            count++;
        }
        return count;
    }

    private void prepareContractDefaults(EmployeeContract contract)
    {
        if (contract.getCurrentFlag() == null)
        {
            contract.setCurrentFlag(1);
        }
        if (contract.getContractStatus() == null)
        {
            contract.setContractStatus(0);
        }
        if (contract.getExtractStatus() == null)
        {
            contract.setExtractStatus(0);
        }
        if (contract.getConfirmedFlag() == null)
        {
            contract.setConfirmedFlag(0);
        }
        if (contract.getReminderDays() == null)
        {
            contract.setReminderDays(DEFAULT_REMINDER_DAYS);
        }
    }

    private EmployeeContract mustGetContract(Long id)
    {
        EmployeeContract contract = employeeContractMapper.selectEmployeeContractById(id);
        if (contract == null)
        {
            throw new ServiceException("劳动合同不存在");
        }
        return contract;
    }

    private String extractText(EmployeeContract contract) throws Exception
    {
        File file = resolveFile(contract.getFileUrl());
        if (!file.exists())
        {
            throw new ServiceException("合同文件不存在");
        }
        String ext = FilenameUtils.getExtension(contract.getFileName());
        if (isBlank(ext))
        {
            ext = FilenameUtils.getExtension(file.getName());
        }
        ext = ext == null ? "" : ext.toLowerCase();
        if ("docx".equals(ext))
        {
            return extractDocx(file);
        }
        if ("txt".equals(ext))
        {
            return Files.readString(file.toPath(), StandardCharsets.UTF_8);
        }
        if ("pdf".equals(ext))
        {
            throw new ServiceException("当前环境暂未启用PDF文本解析，请先上传可复制文本的Word合同或手工维护合同字段");
        }
        throw new ServiceException("暂不支持该合同文件类型自动提取：" + ext);
    }

    private String extractDocx(File file) throws Exception
    {
        StringBuilder sb = new StringBuilder();
        try (FileInputStream input = new FileInputStream(file); XWPFDocument document = new XWPFDocument(input))
        {
            for (XWPFParagraph paragraph : document.getParagraphs())
            {
                String text = paragraph.getText();
                if (!isBlank(text))
                {
                    sb.append(text).append('\n');
                }
            }
        }
        String text = sb.toString().trim();
        if (text.isEmpty())
        {
            throw new ServiceException("未能从Word合同中读取到文本");
        }
        return text;
    }

    private File resolveFile(String fileUrl)
    {
        if (fileUrl != null && fileUrl.startsWith(Constants.RESOURCE_PREFIX))
        {
            return new File(RuoYiConfig.getProfile() + fileUrl.substring(Constants.RESOURCE_PREFIX.length()));
        }
        return new File(fileUrl == null ? "" : fileUrl);
    }

    private JSONObject extractStructuredFields(EmployeeContract contract, String text)
    {
        JSONObject ruleResult = ruleExtract(contract, text);
        if (!aiLlmConfig.isAvailable())
        {
            return ruleResult;
        }
        try
        {
            JSONObject aiResult = callLlm(contract, text);
            mergeIfBlank(aiResult, ruleResult, "employeeName");
            mergeIfBlank(aiResult, ruleResult, "signDate");
            mergeIfBlank(aiResult, ruleResult, "startDate");
            mergeIfBlank(aiResult, ruleResult, "endDate");
            return aiResult;
        }
        catch (Exception e)
        {
            log.warn("劳动合同LLM提取失败，回退规则提取", e);
            ruleResult.put("aiError", e.getMessage());
            return ruleResult;
        }
    }

    private JSONObject ruleExtract(EmployeeContract contract, String text)
    {
        JSONObject result = new JSONObject();
        result.put("employeeName", firstNotBlank(contract.getEmployeeName(), match(text, "乙方[（(]?劳动者[）)]?[:：]?\\s*([\\u4e00-\\u9fa5·]{2,20})")));
        result.put("contractNo", match(text, "(?:合同编号|编号)[:：]?\\s*([A-Za-z0-9\\-_/]{3,50})"));
        result.put("partyA", match(text, "甲方[:：]?\\s*([^\\n\\r]{2,80})"));
        result.put("partyB", match(text, "乙方[:：]?\\s*([^\\n\\r]{2,50})"));
        List<String> dates = findDates(text);
        result.put("signDate", dateAt(dates, 0));
        result.put("startDate", dateAt(dates, 1));
        result.put("endDate", dateAt(dates, 2));
        result.put("contractTerm", match(text, "合同期限[:：]?\\s*([^\\n\\r]{2,120})"));
        result.put("position", match(text, "(?:岗位|工作岗位|职务)[:：]?\\s*([^\\n\\r]{2,60})"));
        result.put("workLocation", match(text, "(?:工作地点|工作地址)[:：]?\\s*([^\\n\\r]{2,80})"));
        result.put("salary", match(text, "(?:工资|薪资|劳动报酬)[:：]?\\s*([^\\n\\r]{2,80})"));
        result.put("probation", match(text, "(?:试用期)[:：]?\\s*([^\\n\\r]{2,80})"));
        result.put("confidence", dates.size() >= 2 ? 60 : 35);
        result.put("warnings", new JSONArray());
        return result;
    }

    private JSONObject callLlm(EmployeeContract contract, String text) throws Exception
    {
        String prompt = """
            请从下面劳动合同文本中提取关键字段，只返回严格JSON，不要markdown。
            字段：employeeName, idCardNo, contractNo, partyA, partyB, signDate, startDate, endDate,
            contractTerm, probation, position, workLocation, salary, confidence, warnings。
            日期统一输出 yyyy-MM-dd；不确定则留空；confidence 为0-100整数；warnings为字符串数组。

            员工参考姓名：%s
            合同文本：
            %s
            """.formatted(emptyToDefault(contract.getEmployeeName(), ""), limit(text, TEXT_LIMIT));
        JSONObject body = new JSONObject();
        body.put("model", aiLlmConfig.getModel());
        JSONArray messages = new JSONArray();
        messages.add(new JSONObject().fluentPut("role", "user").fluentPut("content", prompt));
        body.put("messages", messages);
        body.put("temperature", 0.1);
        body.put("max_tokens", aiLlmConfig.getMaxTokens());

        HttpRequest request = HttpRequest.newBuilder()
            .uri(URI.create(aiLlmConfig.getApiUrl()))
            .timeout(Duration.ofSeconds(aiLlmConfig.getTimeout()))
            .header("Content-Type", "application/json")
            .header("Authorization", "Bearer " + aiLlmConfig.getApiKey())
            .POST(HttpRequest.BodyPublishers.ofString(body.toJSONString(), StandardCharsets.UTF_8))
            .build();
        HttpResponse<String> response = HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() < 200 || response.statusCode() >= 300)
        {
            throw new ServiceException("LLM请求失败：" + response.statusCode());
        }
        JSONObject raw = JSONObject.parseObject(response.body());
        String content = raw.getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content");
        return JSONObject.parseObject(cleanJson(content));
    }

    private void applyExtractedFields(EmployeeContract contract, JSONObject extracted)
    {
        contract.setContractNo(firstNotBlank(contract.getContractNo(), extracted.getString("contractNo")));
        contract.setPartyA(firstNotBlank(contract.getPartyA(), extracted.getString("partyA")));
        contract.setPartyB(firstNotBlank(contract.getPartyB(), extracted.getString("partyB")));
        contract.setSignDate(firstDate(contract.getSignDate(), extracted.getString("signDate")));
        contract.setStartDate(firstDate(contract.getStartDate(), extracted.getString("startDate")));
        contract.setEndDate(firstDate(contract.getEndDate(), extracted.getString("endDate")));
        contract.setTermText(firstNotBlank(contract.getTermText(), extracted.getString("contractTerm")));
        contract.setJobPosition(firstNotBlank(contract.getJobPosition(), extracted.getString("position")));
        contract.setWorkLocation(firstNotBlank(contract.getWorkLocation(), extracted.getString("workLocation")));
        contract.setSalaryText(firstNotBlank(contract.getSalaryText(), extracted.getString("salary")));
        contract.setProbationText(firstNotBlank(contract.getProbationText(), extracted.getString("probation")));
        Integer confidence = extracted.getInteger("confidence");
        contract.setExtractConfidence(confidence == null ? 0 : Math.max(0, Math.min(100, confidence)));
    }

    private void clearInvalidExpiryTodo(EmployeeContract contract)
    {
        if (contract == null || contract.getId() == null)
        {
            return;
        }
        Date endDate = contract.getEndDate();
        if (endDate == null || contract.getReminderUserId() == null || !Integer.valueOf(1).equals(contract.getCurrentFlag()))
        {
            todoTaskService.deleteTodoTaskByBusinessId(contract.getId(), TYPE_EMPLOYEE_CONTRACT_EXPIRY);
        }
    }

    private void createOrUpdateTodo(Long userId, String userName, String businessType, Long businessId, String title, String content)
    {
        TodoTask existing = todoTaskMapper.selectByUserIdAndBusiness(userId, businessType, businessId);
        Date now = new Date();
        if (existing != null)
        {
            existing.setTitle(title);
            existing.setContent(content);
            existing.setStatus(0);
            existing.setPriority(2);
            existing.setIsRead(0);
            existing.setLastRemindTime(now);
            todoTaskMapper.updateTodoTask(existing);
        }
        else
        {
            TodoTask todo = new TodoTask();
            todo.setUserId(userId);
            todo.setUserName(userName);
            todo.setTitle(title);
            todo.setContent(content);
            todo.setBusinessType(businessType);
            todo.setBusinessId(businessId);
            todo.setStatus(0);
            todo.setPriority(2);
            todo.setIsRead(0);
            todo.setLastRemindTime(now);
            todoTaskMapper.insertTodoTask(todo);
        }
        insertNotice(userId, title, content);
        sendPush(userId, title, content, businessId);
    }

    private void insertNotice(Long userId, String title, String content)
    {
        SysUserNotice notice = new SysUserNotice();
        notice.setUserId(userId);
        notice.setTitle(limit(title, 100));
        notice.setContent(limit(content, 500));
        notice.setType("1");
        notice.setStatus("0");
        userNoticeService.insertUserNotice(notice);
    }

    private void sendPush(Long userId, String title, String content, Long businessId)
    {
        if (pushNotificationService == null)
        {
            return;
        }
        JSONObject payload = new JSONObject();
        payload.put("type", "employee");
        payload.put("action", "contract_expiry");
        payload.put("businessType", TYPE_EMPLOYEE_CONTRACT_EXPIRY);
        payload.put("businessId", businessId);
        pushNotificationService.sendPushToUser(userId, title, content, payload.toJSONString());
    }

    private String match(String text, String regex)
    {
        Matcher matcher = Pattern.compile(regex).matcher(text == null ? "" : text);
        return matcher.find() ? cleanValue(matcher.group(1)) : "";
    }

    private List<String> findDates(String text)
    {
        java.util.ArrayList<String> dates = new java.util.ArrayList<>();
        Matcher matcher = Pattern.compile("((?:19|20)\\d{2})[年./-]\\s*(\\d{1,2})[月./-]\\s*(\\d{1,2})日?").matcher(text == null ? "" : text);
        while (matcher.find())
        {
            dates.add(String.format("%s-%02d-%02d", matcher.group(1), Integer.parseInt(matcher.group(2)), Integer.parseInt(matcher.group(3))));
        }
        return dates;
    }

    private String dateAt(List<String> dates, int index)
    {
        return dates.size() > index ? dates.get(index) : "";
    }

    private Date firstDate(Date current, String value)
    {
        return current != null ? current : parseDate(value);
    }

    private Date parseDate(String value)
    {
        if (isBlank(value))
        {
            return null;
        }
        try
        {
            return new SimpleDateFormat("yyyy-MM-dd").parse(value.trim());
        }
        catch (Exception e)
        {
            return null;
        }
    }

    private String cleanJson(String text)
    {
        String value = text == null ? "{}" : text.trim();
        if (value.startsWith("```json")) value = value.substring(7);
        else if (value.startsWith("```")) value = value.substring(3);
        if (value.endsWith("```")) value = value.substring(0, value.length() - 3);
        int start = value.indexOf('{');
        int end = value.lastIndexOf('}');
        return start >= 0 && end > start ? value.substring(start, end + 1) : "{}";
    }

    private void mergeIfBlank(JSONObject target, JSONObject source, String key)
    {
        if (isBlank(target.getString(key)) && !isBlank(source.getString(key)))
        {
            target.put(key, source.getString(key));
        }
    }

    private String cleanValue(String value)
    {
        return value == null ? "" : value.replaceAll("[,，。；; ]+$", "").trim();
    }

    private String firstNotBlank(String... values)
    {
        if (values == null) return "";
        for (String value : values)
        {
            if (!isBlank(value)) return value.trim();
        }
        return "";
    }

    private String emptyToDefault(String value, String defaultValue)
    {
        return isBlank(value) ? defaultValue : value.trim();
    }

    private boolean isBlank(String value)
    {
        return value == null || value.trim().isEmpty();
    }

    private String limit(String value, int max)
    {
        if (value == null) return null;
        return value.length() <= max ? value : value.substring(0, max);
    }
}
