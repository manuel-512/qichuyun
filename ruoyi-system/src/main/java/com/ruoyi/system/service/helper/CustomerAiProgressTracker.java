package com.ruoyi.system.service.helper;

import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;
import com.ruoyi.system.domain.CustomerAiProgress;

/**
 * 客户 AI 分析实时进度跟踪器
 */
@Component
public class CustomerAiProgressTracker
{
    private static final long RETENTION_MILLIS = 5 * 60 * 1000L;

    private final ConcurrentHashMap<Long, CustomerAiProgress> progressMap = new ConcurrentHashMap<>();

    public CustomerAiProgress get(Long customerId)
    {
        cleanupExpired();
        CustomerAiProgress progress = progressMap.get(customerId);
        return progress != null ? new CustomerAiProgress(progress) : buildIdle(customerId);
    }

    public void start(Long customerId, String stage, int progress, String message)
    {
        upsert(customerId, "running", stage, progress, message, null);
    }

    public void update(Long customerId, String stage, int progress, String message)
    {
        upsert(customerId, "running", stage, progress, message, null);
    }

    public void complete(Long customerId, String stage, int progress, String message, Boolean fromLlm)
    {
        upsert(customerId, "completed", stage, progress, message, fromLlm);
    }

    public void fail(Long customerId, String message)
    {
        upsert(customerId, "failed", "failed", 100, message, null);
    }

    private void upsert(Long customerId, String status, String stage, int progress, String message, Boolean fromLlm)
    {
        if (customerId == null)
        {
            return;
        }
        progressMap.compute(customerId, (key, existing) ->
        {
            CustomerAiProgress snapshot = existing != null ? new CustomerAiProgress(existing) : new CustomerAiProgress();
            snapshot.setCustomerId(customerId);
            snapshot.setStatus(status);
            snapshot.setStage(stage);
            snapshot.setProgress(Math.max(0, Math.min(100, progress)));
            snapshot.setMessage(message);
            snapshot.setFromLlm(fromLlm != null ? fromLlm : snapshot.getFromLlm());
            snapshot.setUpdatedAt(System.currentTimeMillis());
            return snapshot;
        });
    }

    private void cleanupExpired()
    {
        long now = System.currentTimeMillis();
        progressMap.entrySet().removeIf(entry ->
        {
            CustomerAiProgress progress = entry.getValue();
            return progress == null
                || progress.getUpdatedAt() == null
                || now - progress.getUpdatedAt() > RETENTION_MILLIS;
        });
    }

    private CustomerAiProgress buildIdle(Long customerId)
    {
        CustomerAiProgress progress = new CustomerAiProgress();
        progress.setCustomerId(customerId);
        progress.setStatus("idle");
        progress.setStage("idle");
        progress.setProgress(0);
        progress.setMessage("");
        progress.setUpdatedAt(System.currentTimeMillis());
        return progress;
    }
}
