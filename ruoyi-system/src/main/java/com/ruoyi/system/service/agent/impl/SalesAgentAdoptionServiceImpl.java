package com.ruoyi.system.service.agent.impl;

import java.util.Date;
import java.util.List;
import java.util.Map;
import com.alibaba.fastjson2.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.common.core.redis.RedisCache;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.system.domain.TodoTask;
import com.ruoyi.system.domain.agent.AgentActionLog;
import com.ruoyi.system.domain.agent.SalesAgentAdoptRequest;
import com.ruoyi.system.domain.agent.SalesAgentAdoptResponse;
import com.ruoyi.system.domain.agent.SalesAgentClosureMetricsResponse;
import com.ruoyi.system.domain.agent.SalesAgentFollowPrefillResponse;
import com.ruoyi.system.mapper.AgentActionLogMapper;
import com.ruoyi.system.mapper.AgentRunMapper;
import com.ruoyi.system.mapper.TodoTaskMapper;
import com.ruoyi.system.service.agent.ISalesAgentAdoptionService;
import com.ruoyi.system.service.agent.ISalesAgentToolService;

/**
 * Sales Agent adoption service.
 */
@Service
public class SalesAgentAdoptionServiceImpl implements ISalesAgentAdoptionService
{
    private static final String BUSINESS_TYPE_AGENT_FOLLOW_TODO = "agent_follow_todo";
    private static final String TODO_FULL_DRAFT_NOTE = "\u5b8c\u6574\u8349\u7a3f\u5df2\u4fdd\u5b58\u81f3Agent\u91c7\u7eb3\u8bb0\u5f55\uff0c\u53ef\u5728\u9500\u552e\u8ddf\u8fdb\u52a9\u624b\u4f1a\u8bdd\u4e2d\u67e5\u770b\u3002";
    private static final int TODO_CONTENT_MAX_LENGTH = 480;
    private static final int TODO_DETAIL_MAX_LENGTH = 160;
    private static final int FOLLOW_PREFILL_MAX_LENGTH = 800;
    private static final int DEFAULT_CLOSURE_DAYS = 30;
    private static final int MAX_CLOSURE_DAYS = 365;
    private static final int DEFAULT_IGNORED_FEEDBACK_LIMIT = 20;
    private static final int MAX_IGNORED_FEEDBACK_LIMIT = 100;
    private static final long DAY_MILLIS = 24L * 60L * 60L * 1000L;
    private static final String TODAY_PRIORITY_CACHE_KEY_PREFIX = "sales_agent:today_priority:v4:";
    private static final String[] FOLLOW_CONTENT_LABELS = {
        "\u8ddf\u8fdb\u5185\u5bb9", "\u672c\u6b21\u8ddf\u8fdb", "\u6c9f\u901a\u7ed3\u679c", "\u5ba2\u6237\u53cd\u9988", "\u8ddf\u8fdb\u7eaa\u8981"
    };
    private static final String[] FOLLOW_ACTION_LABELS = {
        "\u5efa\u8bae\u52a8\u4f5c"
    };
    private static final String[] NON_FOLLOW_SECTION_LABELS = {
        "\u5ba2\u6237\u60c5\u51b5", "\u8ddf\u8fdb\u65b9\u5f0f", "\u4e0b\u4e00\u6b65\u8ba1\u5212", "\u4e0b\u4e00\u6b65", "\u4e0b\u6b21\u8ddf\u8fdb",
        "\u5efa\u8bae\u8bdd\u672f", "\u9700\u4eba\u5de5\u6838\u5bf9", "\u63a8\u8350\u539f\u56e0", "\u5ba2\u6237", "\u4f18\u5148\u7ea7", "\u63a8\u8350\u5206",
        "\u6c89\u9ed8\u5929\u6570", "\u5ba2\u6237\u72b6\u6001", "\u98ce\u9669\u63d0\u793a", "\u8bc1\u636e\u5b57\u6bb5"
    };

    @Autowired
    private AgentActionLogMapper agentActionLogMapper;

    @Autowired(required = false)
    private AgentRunMapper agentRunMapper;

    @Autowired
    private TodoTaskMapper todoTaskMapper;

    @Autowired
    private ISalesAgentToolService salesAgentToolService;

    @Autowired(required = false)
    private RedisCache redisCache;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SalesAgentAdoptResponse adopt(SalesAgentAdoptRequest request)
    {
        SalesAgentAdoptResponse response = new SalesAgentAdoptResponse();
        if (request == null || request.getCustomerId() == null)
        {
            return fail(response, "CUSTOMER_REQUIRED", "\u8bf7\u5148\u9009\u62e9\u5ba2\u6237");
        }
        if (isBlank(request.getContent()))
        {
            return fail(response, "CONTENT_REQUIRED", "\u8bf7\u63d0\u4f9b\u8981\u91c7\u7eb3\u7684Agent\u5185\u5bb9");
        }
        try
        {
            salesAgentToolService.queryCustomer(request.getCustomerId());
        }
        catch (Exception e)
        {
            return fail(response, "CUSTOMER_FORBIDDEN", e.getMessage());
        }

        AgentActionLog actionLog = buildActionLog(request);
        agentActionLogMapper.insertAgentActionLog(actionLog);
        response.setActionLogId(actionLog.getId());
        invalidateTodayPriorityCache(actionLog.getUserId());

        if (request.isCreateTodo())
        {
            TodoTask todo = createOrUpdateAgentTodo(request);
            response.setTodoId(todo.getId());
            response.setTodoCreated(todo.getCreateTime() == null);
            response.setTodoUpdated(todo.getCreateTime() != null);
        }
        response.setSuccess(true);
        return response;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SalesAgentAdoptResponse recordFeedback(SalesAgentAdoptRequest request)
    {
        SalesAgentAdoptResponse response = new SalesAgentAdoptResponse();
        if (request == null || request.getCustomerId() == null)
        {
            return fail(response, "CUSTOMER_REQUIRED", "\u8bf7\u5148\u9009\u62e9\u5ba2\u6237");
        }
        try
        {
            salesAgentToolService.queryCustomer(request.getCustomerId());
        }
        catch (Exception e)
        {
            return fail(response, "CUSTOMER_FORBIDDEN", e.getMessage());
        }

        AgentActionLog actionLog = buildFeedbackLog(request);
        agentActionLogMapper.insertAgentActionLog(actionLog);
        response.setActionLogId(actionLog.getId());
        response.setFeedbackReason(normalizeFeedbackReason(request.getFeedbackReason()));
        response.setFeedbackReasonText(resolveFeedbackReasonText(response.getFeedbackReason(), request.getFeedbackReasonText()));
        invalidateTodayPriorityCache(actionLog.getUserId());
        response.setSuccess(true);
        return response;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SalesAgentAdoptResponse restoreFeedback(SalesAgentAdoptRequest request)
    {
        SalesAgentAdoptResponse response = new SalesAgentAdoptResponse();
        if (request == null || request.getCustomerId() == null)
        {
            return fail(response, "CUSTOMER_REQUIRED", "\u8bf7\u5148\u9009\u62e9\u5ba2\u6237");
        }
        try
        {
            salesAgentToolService.queryCustomer(request.getCustomerId());
        }
        catch (Exception e)
        {
            return fail(response, "CUSTOMER_FORBIDDEN", e.getMessage());
        }

        AgentActionLog actionLog = buildRestoreFeedbackLog(request);
        agentActionLogMapper.insertAgentActionLog(actionLog);
        response.setActionLogId(actionLog.getId());
        invalidateTodayPriorityCache(actionLog.getUserId());
        response.setSuccess(true);
        return response;
    }

    @Override
    public List<AgentActionLog> listRecentIgnoredFeedback(Integer limit)
    {
        int normalizedLimit = limit == null || limit <= 0 ? DEFAULT_IGNORED_FEEDBACK_LIMIT : Math.min(limit, MAX_IGNORED_FEEDBACK_LIMIT);
        return agentActionLogMapper.selectRecentIgnoredActionsByUser(getCurrentUserId(), normalizedLimit);
    }

    private void invalidateTodayPriorityCache(Long userId)
    {
        if (redisCache == null || userId == null)
        {
            return;
        }
        try
        {
            java.util.Collection<String> keys = redisCache.keys(TODAY_PRIORITY_CACHE_KEY_PREFIX + userId + ":*");
            if (keys != null && !keys.isEmpty())
            {
                redisCache.deleteObject(keys);
            }
        }
        catch (Exception e)
        {
            // Cache invalidation is best effort; adoption itself must not fail because Redis is unavailable.
        }
    }

    @Override
    public SalesAgentFollowPrefillResponse getFollowPrefill(Long customerId, Long todoId)
    {
        SalesAgentFollowPrefillResponse response = new SalesAgentFollowPrefillResponse();
        if (customerId == null)
        {
            return fail(response, "CUSTOMER_REQUIRED", "\u8bf7\u5148\u9009\u62e9\u5ba2\u6237");
        }

        Map<String, Object> customer;
        try
        {
            customer = salesAgentToolService.queryCustomer(customerId);
        }
        catch (Exception e)
        {
            return fail(response, "CUSTOMER_FORBIDDEN", e.getMessage());
        }

        Long userId = getCurrentUserId();
        response.setCustomerId(customerId);
        Object customerName = customer == null ? null : customer.get("customerName");
        response.setCustomerName(customerName == null ? "" : String.valueOf(customerName));
        response.setFollowType(0);

        TodoTask todo = findAccessibleAgentTodo(userId, customerId, todoId);
        if (todo != null)
        {
            response.setTodoId(todo.getId());
            response.setTodoContent(todo.getContent());
        }

        AgentActionLog latest = agentActionLogMapper.selectLatestAdoptedActionByUserAndCustomer(userId, customerId);
        String followContent = "";
        if (latest != null)
        {
            response.setActionLogId(latest.getId());
            followContent = extractAdoptedContent(latest.getActionContent());
        }
        if (isBlank(followContent) && todo != null)
        {
            followContent = extractFollowRecordContent(todo.getContent());
        }
        response.setFollowContent(followContent);
        response.setSuccess(true);
        return response;
    }

    @Override
    public SalesAgentClosureMetricsResponse getClosureMetrics(Integer days)
    {
        int normalizedDays = normalizeClosureDays(days);
        Date beginTime = new Date(System.currentTimeMillis() - normalizedDays * DAY_MILLIS);
        Long userId = getCurrentUserId();
        Map<String, Object> adoptedMetrics = agentActionLogMapper.selectAdoptedClosureMetricsByUser(userId, beginTime);
        Map<String, Object> todoMetrics = todoTaskMapper.selectClosureMetricsByUser(userId, BUSINESS_TYPE_AGENT_FOLLOW_TODO, beginTime);
        Map<String, Object> runMetrics = agentRunMapper == null ? null : agentRunMapper.selectClosureMetricsByUser(userId, beginTime);

        int adoptedCount = intValue(adoptedMetrics, "adoptedCount");
        int adoptedCustomerCount = intValue(adoptedMetrics, "adoptedCustomerCount");
        int todoCreatedCount = intValue(todoMetrics, "todoCreatedCount");
        int todoCompletedCount = intValue(todoMetrics, "todoCompletedCount");
        int openTodoCount = intValue(todoMetrics, "openTodoCount");
        int agentRunCount = intValue(runMetrics, "agentRunCount");
        int agentRunSuccessCount = intValue(runMetrics, "agentRunSuccessCount");
        int agentRunFailedCount = intValue(runMetrics, "agentRunFailedCount");
        int agentRunDisabledCount = intValue(runMetrics, "agentRunDisabledCount");
        int measuredRunCount = Math.max(0, agentRunCount - agentRunDisabledCount);

        SalesAgentClosureMetricsResponse response = new SalesAgentClosureMetricsResponse();
        response.setSuccess(true);
        response.setDays(normalizedDays);
        response.setAdoptedCount(adoptedCount);
        response.setAdoptedCustomerCount(adoptedCustomerCount);
        response.setTodoCreatedCount(todoCreatedCount);
        response.setTodoCompletedCount(todoCompletedCount);
        response.setOpenTodoCount(openTodoCount);
        response.setTodoCompletionRate(calculateCompletionRate(todoCompletedCount, todoCreatedCount));
        response.setAgentRunCount(agentRunCount);
        response.setAgentRunSuccessCount(agentRunSuccessCount);
        response.setAgentRunFailedCount(agentRunFailedCount);
        response.setAgentRunDisabledCount(agentRunDisabledCount);
        response.setAgentRunSuccessRate(calculateCompletionRate(agentRunSuccessCount, measuredRunCount));
        response.setAgentRunFailureRate(calculateCompletionRate(agentRunFailedCount, measuredRunCount));
        response.setAverageLatencyMs(longValue(runMetrics, "averageLatencyMs"));
        return response;
    }

    private AgentActionLog buildActionLog(SalesAgentAdoptRequest request)
    {
        JSONObject content = new JSONObject();
        content.put("conversationId", request.getConversationId());
        content.put("customerId", request.getCustomerId());
        content.put("content", request.getContent());
        content.put("createTodo", request.isCreateTodo());
        content.put("sourceType", request.getSourceType());
        content.put("sourcePayload", request.getSourcePayload());

        AgentActionLog log = new AgentActionLog();
        log.setRunId(request.getRunId());
        log.setActionType(isBlank(request.getActionType()) ? "follow_draft_adopted" : request.getActionType());
        log.setActionTargetType("customer");
        log.setActionTargetId(request.getCustomerId());
        log.setActionTitle(isBlank(request.getTitle()) ? "\u91c7\u7eb3Agent\u5efa\u8bae" : request.getTitle());
        log.setActionContent(content.toJSONString());
        log.setUserId(getCurrentUserId());
        log.setUserName(getCurrentUsername());
        log.setAdopted(1);
        Date now = new Date();
        log.setAdoptedTime(now);
        log.setCreateTime(now);
        log.setCreateBy(getCurrentUsername());
        return log;
    }

    private AgentActionLog buildFeedbackLog(SalesAgentAdoptRequest request)
    {
        JSONObject content = new JSONObject();
        content.put("conversationId", request.getConversationId());
        content.put("customerId", request.getCustomerId());
        content.put("content", request.getContent());
        String feedbackReason = normalizeFeedbackReason(request.getFeedbackReason());
        content.put("feedbackReason", feedbackReason);
        content.put("feedbackReasonText", resolveFeedbackReasonText(feedbackReason, request.getFeedbackReasonText()));
        content.put("sourceType", request.getSourceType());
        content.put("sourcePayload", request.getSourcePayload());

        AgentActionLog log = new AgentActionLog();
        log.setRunId(request.getRunId());
        log.setActionType(isBlank(request.getActionType()) ? "today_priority_ignored" : request.getActionType());
        log.setActionTargetType("customer");
        log.setActionTargetId(request.getCustomerId());
        log.setActionTitle(isBlank(request.getTitle()) ? "\u6682\u4e0d\u8ddf\u8fdbAgent\u5efa\u8bae" : request.getTitle());
        log.setActionContent(content.toJSONString());
        log.setUserId(getCurrentUserId());
        log.setUserName(getCurrentUsername());
        log.setAdopted(0);
        log.setCreateTime(new Date());
        log.setCreateBy(getCurrentUsername());
        return log;
    }

    private AgentActionLog buildRestoreFeedbackLog(SalesAgentAdoptRequest request)
    {
        JSONObject content = new JSONObject();
        content.put("conversationId", request.getConversationId());
        content.put("customerId", request.getCustomerId());
        content.put("content", request.getContent());
        content.put("sourceType", request.getSourceType());
        content.put("sourcePayload", request.getSourcePayload());

        AgentActionLog log = new AgentActionLog();
        log.setRunId(request.getRunId());
        log.setActionType(isBlank(request.getActionType()) ? "today_priority_restored" : request.getActionType());
        log.setActionTargetType("customer");
        log.setActionTargetId(request.getCustomerId());
        log.setActionTitle(isBlank(request.getTitle()) ? "\u6062\u590dAgent\u63a8\u8350" : request.getTitle());
        log.setActionContent(content.toJSONString());
        log.setUserId(getCurrentUserId());
        log.setUserName(getCurrentUsername());
        log.setAdopted(0);
        log.setCreateTime(new Date());
        log.setCreateBy(getCurrentUsername());
        return log;
    }

    private TodoTask createOrUpdateAgentTodo(SalesAgentAdoptRequest request)
    {
        Long userId = getCurrentUserId();
        TodoTask existing = todoTaskMapper.selectByUserIdAndBusiness(userId, BUSINESS_TYPE_AGENT_FOLLOW_TODO, request.getCustomerId());
        if (existing != null)
        {
            existing.setTitle(isBlank(request.getTitle()) ? "\u8ddf\u8fdbAgent\u5efa\u8bae\u5f85\u5904\u7406" : request.getTitle());
            existing.setContent(buildTodoContent(request));
            existing.setStatus(0);
            existing.setPriority(1);
            existing.setIsRead(0);
            existing.setLastRemindTime(new Date());
            todoTaskMapper.updateTodoTask(existing);
            return existing;
        }
        TodoTask todo = new TodoTask();
        todo.setUserId(userId);
        todo.setUserName(getCurrentUsername());
        todo.setTitle(isBlank(request.getTitle()) ? "\u8ddf\u8fdbAgent\u5efa\u8bae\u5f85\u5904\u7406" : request.getTitle());
        todo.setContent(buildTodoContent(request));
        todo.setBusinessType(BUSINESS_TYPE_AGENT_FOLLOW_TODO);
        todo.setBusinessId(request.getCustomerId());
        todo.setStatus(0);
        todo.setPriority(1);
        todo.setIsRead(0);
        todo.setLastRemindTime(new Date());
        todoTaskMapper.insertTodoTask(todo);
        return todo;
    }

    private TodoTask findAccessibleAgentTodo(Long userId, Long customerId, Long todoId)
    {
        if (todoId != null)
        {
            TodoTask todo = todoTaskMapper.selectTodoTaskById(todoId);
            if (isAccessibleAgentTodo(todo, userId, customerId))
            {
                return todo;
            }
        }
        TodoTask todo = todoTaskMapper.selectByUserIdAndBusiness(userId, BUSINESS_TYPE_AGENT_FOLLOW_TODO, customerId);
        return isAccessibleAgentTodo(todo, userId, customerId) ? todo : null;
    }

    private boolean isAccessibleAgentTodo(TodoTask todo, Long userId, Long customerId)
    {
        return todo != null
            && userId != null
            && userId.equals(todo.getUserId())
            && customerId != null
            && customerId.equals(todo.getBusinessId())
            && BUSINESS_TYPE_AGENT_FOLLOW_TODO.equals(todo.getBusinessType());
    }

    private String extractAdoptedContent(String actionContent)
    {
        if (isBlank(actionContent))
        {
            return "";
        }
        try
        {
            JSONObject content = JSONObject.parseObject(actionContent);
            return extractFollowRecordContent(content.getString("content"));
        }
        catch (Exception e)
        {
            return extractFollowRecordContent(actionContent);
        }
    }

    private String extractFollowRecordContent(String rawContent)
    {
        String content = normalizeLines(rawContent);
        if (isBlank(content))
        {
            return "";
        }

        for (String label : FOLLOW_CONTENT_LABELS)
        {
            String section = extractSection(content, label);
            if (!isBlank(section))
            {
                return truncate(section, FOLLOW_PREFILL_MAX_LENGTH);
            }
        }

        for (String label : FOLLOW_ACTION_LABELS)
        {
            String section = extractSection(content, label);
            if (!isBlank(section))
            {
                return truncate(section, FOLLOW_PREFILL_MAX_LENGTH);
            }
        }

        return truncate(extractLeadingFollowBlock(content), FOLLOW_PREFILL_MAX_LENGTH);
    }

    private String extractSection(String content, String label)
    {
        if (isBlank(content) || isBlank(label))
        {
            return "";
        }
        StringBuilder builder = new StringBuilder();
        boolean collecting = false;
        String[] lines = content.split("\\r?\\n");
        for (String rawLine : lines)
        {
            String line = cleanSectionLine(rawLine);
            if (!collecting)
            {
                String sectionValue = sectionInlineValue(line, label);
                if (sectionValue != null)
                {
                    collecting = true;
                    appendContentLine(builder, sectionValue);
                }
                continue;
            }
            if (isKnownSectionStart(line))
            {
                break;
            }
            appendContentLine(builder, line);
        }
        return normalizeLines(builder.toString());
    }

    private String extractLeadingFollowBlock(String content)
    {
        StringBuilder builder = new StringBuilder();
        String[] lines = content.split("\\r?\\n");
        for (String rawLine : lines)
        {
            String line = cleanSectionLine(rawLine);
            if (isBlank(line) || isPrefillIntroLine(line))
            {
                continue;
            }
            if (isKnownSectionStart(line))
            {
                if (builder.length() > 0)
                {
                    break;
                }
                continue;
            }
            appendContentLine(builder, line);
        }
        return normalizeLines(builder.toString());
    }

    private boolean isKnownSectionStart(String line)
    {
        return isSectionStart(line, FOLLOW_CONTENT_LABELS)
            || isSectionStart(line, FOLLOW_ACTION_LABELS)
            || isSectionStart(line, NON_FOLLOW_SECTION_LABELS);
    }

    private boolean isSectionStart(String line, String[] labels)
    {
        if (isBlank(line) || labels == null)
        {
            return false;
        }
        for (String label : labels)
        {
            if (sectionInlineValue(line, label) != null)
            {
                return true;
            }
        }
        return false;
    }

    private String sectionInlineValue(String line, String label)
    {
        if (isBlank(line) || isBlank(label) || !line.startsWith(label))
        {
            return null;
        }
        String suffix = line.substring(label.length()).trim();
        if (suffix.isEmpty())
        {
            return "";
        }
        if (suffix.startsWith("\uff1a") || suffix.startsWith(":"))
        {
            return suffix.substring(1).trim();
        }
        return null;
    }

    private void appendContentLine(StringBuilder builder, String line)
    {
        if (isBlank(line))
        {
            return;
        }
        if (builder.length() > 0)
        {
            builder.append('\n');
        }
        builder.append(line.trim());
    }

    private String cleanSectionLine(String line)
    {
        if (line == null)
        {
            return "";
        }
        String text = line.trim();
        while (text.startsWith("#"))
        {
            text = text.substring(1).trim();
        }
        if (text.startsWith("- ") || text.startsWith("* ") || text.startsWith("+ "))
        {
            text = text.substring(2).trim();
        }
        if (text.startsWith("\u2022"))
        {
            text = text.substring(1).trim();
        }
        return text.replaceFirst("^\\d+[\\.\\)\\u3001\\uff09]\\s*", "").trim();
    }

    private boolean isPrefillIntroLine(String line)
    {
        return line.startsWith("\u5df2\u751f\u6210\u8ddf\u8fdb\u8349\u7a3f")
            || (line.startsWith("\u5df2\u751f\u6210\u4e00\u4efd") && line.contains("\u8ddf\u8fdb\u8349\u7a3f"))
            || line.startsWith("\u8bf7\u6309\u5df2\u91c7\u7eb3\u7684Agent")
            || line.startsWith(TODO_FULL_DRAFT_NOTE);
    }

    private String buildTodoContent(SalesAgentAdoptRequest request)
    {
        String content = normalizeLines(request.getContent());
        if (isBlank(content))
        {
            return "\u8bf7\u6309\u5df2\u91c7\u7eb3\u7684Agent\u8ddf\u8fdb\u5efa\u8bae\u8054\u7cfb\u5ba2\u6237\uff0c\u5e76\u5728\u5b8c\u6210\u540e\u8865\u5145\u5ba2\u6237\u8ddf\u8fdb\u8bb0\u5f55\u3002";
        }
        if (!request.isCreateTodo())
        {
            return truncate(content, TODO_CONTENT_MAX_LENGTH);
        }

        StringBuilder builder = new StringBuilder();
        JSONObject sourcePayload = parseSourcePayload(request.getSourcePayload());
        builder.append(resolveTodoOpening(request.getSourceType()));
        appendTodoLine(builder, "\u5ba2\u6237", firstNotBlank(sourcePayload.getString("customerName"), extractCustomerNameFromTitle(request.getTitle())));
        appendTodoLine(builder, "\u4eca\u65e5\u52a8\u4f5c", firstNotBlank(sourcePayload.getString("nextAction"),
                firstNotBlank(sourcePayload.getString("todayAction"), firstExtractedLine(content, "\u4eca\u5929\u52a8\u4f5c", "\u5efa\u8bae\u52a8\u4f5c", "\u4e0b\u4e00\u6b65\u8ba1\u5212", "\u4e0b\u4e00\u6b65"))));
        appendTodoLine(builder, "\u622a\u6b62/\u4e0b\u6b21", firstNotBlank(sourcePayload.getString("actionDeadlineText"),
                firstNotBlank(sourcePayload.getString("nextFollowTimeText"), firstExtractedLine(content, "\u5efa\u8bae\u65f6\u9650", "\u4e0b\u6b21\u8ddf\u8fdb"))));
        appendTodoLine(builder, "\u98ce\u9669\u63d0\u793a", firstNotBlank(joinJsonArray(sourcePayload.getJSONArray("risks"), 3),
                firstExtractedLine(content, "\u8ddf\u8fdb\u98ce\u9669", "\u98ce\u9669\u63d0\u793a", "\u9700\u4eba\u5de5\u6838\u5bf9")));
        appendTodoLine(builder, "\u4eba\u5de5\u786e\u8ba4", firstNotBlank(joinJsonArray(sourcePayload.getJSONArray("manualCheckItems"), 3),
                firstExtractedLine(content, "\u9700\u4eba\u5de5\u786e\u8ba4", "\u4eba\u5de5\u786e\u8ba4\u9879", "\u9700\u786e\u8ba4")));
        appendTodoLine(builder, "\u5efa\u8bae\u8bdd\u672f", firstNotBlank(sourcePayload.getString("suggestedScript"), extractLine(content, "\u5efa\u8bae\u8bdd\u672f")));
        String note = "\n" + TODO_FULL_DRAFT_NOTE;
        int bodyMaxLength = Math.max(0, TODO_CONTENT_MAX_LENGTH - note.length());
        return truncate(builder.toString(), bodyMaxLength) + note;
    }

    private void appendExtractedLine(StringBuilder builder, String content, String label)
    {
        String line = extractLine(content, label);
        if (!isBlank(line))
        {
            builder.append('\n').append(label).append("\uff1a").append(truncate(line, TODO_DETAIL_MAX_LENGTH));
        }
    }

    private void appendTodoLine(StringBuilder builder, String label, String value)
    {
        if (isBlank(value))
        {
            return;
        }
        builder.append('\n').append(label).append("\uff1a").append(truncate(normalizeLines(value), TODO_DETAIL_MAX_LENGTH));
    }

    private String resolveTodoOpening(String sourceType)
    {
        if ("today_priority".equals(sourceType))
        {
            return "\u8bf7\u6309\u5df2\u91c7\u7eb3\u7684\u4eca\u65e5\u4f18\u5148\u5ba2\u6237\u5efa\u8bae\u5b8c\u6210\u8ddf\u8fdb\uff0c\u5e76\u5728\u5b8c\u6210\u540e\u8865\u5145\u5ba2\u6237\u8ddf\u8fdb\u8bb0\u5f55\u3002";
        }
        if ("customer_context_plan".equals(sourceType))
        {
            return "\u8bf7\u6309\u5df2\u91c7\u7eb3\u7684\u5355\u5ba2\u6237\u8ddf\u8fdb\u65b9\u6848\u6267\u884c\uff0c\u5e76\u5728\u5b8c\u6210\u540e\u8865\u5145\u5ba2\u6237\u8ddf\u8fdb\u8bb0\u5f55\u3002";
        }
        return "\u8bf7\u6309\u5df2\u91c7\u7eb3\u7684Agent\u8ddf\u8fdb\u8349\u7a3f\u8054\u7cfb\u5ba2\u6237\uff0c\u5e76\u5728\u5b8c\u6210\u540e\u8865\u5145\u5ba2\u6237\u8ddf\u8fdb\u8bb0\u5f55\u3002";
    }

    private JSONObject parseSourcePayload(String sourcePayload)
    {
        if (isBlank(sourcePayload))
        {
            return new JSONObject();
        }
        try
        {
            return JSONObject.parseObject(sourcePayload);
        }
        catch (Exception e)
        {
            return new JSONObject();
        }
    }

    private String firstExtractedLine(String content, String... labels)
    {
        if (labels == null)
        {
            return "";
        }
        for (String label : labels)
        {
            String value = extractLine(content, label);
            if (!isBlank(value))
            {
                return value;
            }
        }
        return "";
    }

    private String joinJsonArray(com.alibaba.fastjson2.JSONArray array, int max)
    {
        if (array == null || array.isEmpty())
        {
            return "";
        }
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < array.size() && i < max; i++)
        {
            String value = array.getString(i);
            if (isBlank(value))
            {
                continue;
            }
            if (builder.length() > 0)
            {
                builder.append("\uff1b");
            }
            builder.append(value.trim());
        }
        return builder.toString();
    }

    private String firstNotBlank(String first, String second)
    {
        return isBlank(first) ? second : first;
    }

    private String extractCustomerNameFromTitle(String title)
    {
        if (isBlank(title))
        {
            return "";
        }
        String text = title.trim();
        int index = text.indexOf("\uff1a");
        if (index < 0)
        {
            index = text.indexOf(":");
        }
        return index >= 0 && index + 1 < text.length() ? text.substring(index + 1).trim() : "";
    }

    private String extractLine(String content, String label)
    {
        if (isBlank(content) || isBlank(label))
        {
            return "";
        }
        String prefix = label + "\uff1a";
        String[] lines = content.split("\\r?\\n");
        for (String line : lines)
        {
            if (line != null && line.trim().startsWith(prefix))
            {
                return line.trim().substring(prefix.length()).trim();
            }
        }
        return "";
    }

    private String normalizeLines(String value)
    {
        if (value == null)
        {
            return "";
        }
        return value.replace("\r\n", "\n").replace('\r', '\n').trim();
    }

    private SalesAgentAdoptResponse fail(SalesAgentAdoptResponse response, String errorCode, String errorMessage)
    {
        response.setSuccess(false);
        response.setErrorCode(errorCode);
        response.setErrorMessage(errorMessage);
        return response;
    }

    private SalesAgentFollowPrefillResponse fail(SalesAgentFollowPrefillResponse response, String errorCode, String errorMessage)
    {
        response.setSuccess(false);
        response.setErrorCode(errorCode);
        response.setErrorMessage(errorMessage);
        return response;
    }

    private int normalizeClosureDays(Integer days)
    {
        if (days == null || days <= 0)
        {
            return DEFAULT_CLOSURE_DAYS;
        }
        return Math.min(days, MAX_CLOSURE_DAYS);
    }

    private int calculateCompletionRate(int completed, int created)
    {
        if (created <= 0)
        {
            return 0;
        }
        return (int) Math.round(completed * 100.0D / created);
    }

    private int intValue(Map<String, Object> values, String key)
    {
        Object value = getMapValue(values, key);
        if (value instanceof Number)
        {
            return ((Number) value).intValue();
        }
        if (value != null)
        {
            try
            {
                return Integer.parseInt(String.valueOf(value));
            }
            catch (NumberFormatException ignored)
            {
            }
        }
        return 0;
    }

    private Long longValue(Map<String, Object> values, String key)
    {
        Object value = getMapValue(values, key);
        if (value instanceof Number)
        {
            return ((Number) value).longValue();
        }
        if (value != null)
        {
            try
            {
                return Long.parseLong(String.valueOf(value));
            }
            catch (NumberFormatException ignored)
            {
            }
        }
        return 0L;
    }

    private Object getMapValue(Map<String, Object> values, String key)
    {
        if (values == null || key == null)
        {
            return null;
        }
        if (values.containsKey(key))
        {
            return values.get(key);
        }
        for (Map.Entry<String, Object> entry : values.entrySet())
        {
            if (entry.getKey() != null && key.equalsIgnoreCase(entry.getKey()))
            {
                return entry.getValue();
            }
        }
        return null;
    }

    private Long getCurrentUserId()
    {
        try
        {
            return SecurityUtils.getUserId();
        }
        catch (Exception e)
        {
            return 0L;
        }
    }

    private String getCurrentUsername()
    {
        try
        {
            return SecurityUtils.getUsername();
        }
        catch (Exception e)
        {
            return "agent";
        }
    }

    private String normalizeFeedbackReason(String reason)
    {
        if (isBlank(reason))
        {
            return "other";
        }
        String value = reason.trim();
        if ("already_contacted".equals(value)
            || "customer_paused".equals(value)
            || "data_inaccurate".equals(value)
            || "duplicate_recommendation".equals(value)
            || "ownership_unclear".equals(value)
            || "low_value".equals(value)
            || "other".equals(value))
        {
            return value;
        }
        return "other";
    }

    private String resolveFeedbackReasonText(String reason, String customText)
    {
        String normalized = normalizeFeedbackReason(reason);
        if ("already_contacted".equals(normalized))
        {
            return "\u5df2\u8054\u7cfb\u8fc7";
        }
        if ("customer_paused".equals(normalized))
        {
            return "\u5ba2\u6237\u6682\u7f13";
        }
        if ("data_inaccurate".equals(normalized))
        {
            return "\u8d44\u6599\u4e0d\u51c6";
        }
        if ("duplicate_recommendation".equals(normalized))
        {
            return "\u91cd\u590d\u63a8\u8350";
        }
        if ("ownership_unclear".equals(normalized))
        {
            return "\u5f52\u5c5e\u4e0d\u6e05";
        }
        if ("low_value".equals(normalized))
        {
            return "\u6682\u65e0\u4ef7\u503c";
        }
        return isBlank(customText) ? "\u5176\u4ed6" : truncate(customText.trim(), 80);
    }

    private boolean isBlank(String value)
    {
        return value == null || value.trim().isEmpty();
    }

    private String truncate(String value, int maxLength)
    {
        if (maxLength <= 0)
        {
            return "";
        }
        if (value == null || value.length() <= maxLength)
        {
            return value;
        }
        return value.substring(0, Math.max(0, maxLength - 1)) + "\u2026";
    }
}
