package com.ruoyi.web.service;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * 工资实时更新事件推送。
 */
@Service
public class SalaryRealtimeService
{
    private static final Logger log = LoggerFactory.getLogger(SalaryRealtimeService.class);
    private static final long TIMEOUT = 30 * 60 * 1000L;

    private final CopyOnWriteArrayList<SalarySubscription> subscriptions = new CopyOnWriteArrayList<>();

    public SseEmitter subscribe(String month)
    {
        SseEmitter emitter = new SseEmitter(TIMEOUT);
        SalarySubscription subscription = new SalarySubscription(month, emitter);
        subscriptions.add(subscription);

        emitter.onCompletion(() -> subscriptions.remove(subscription));
        emitter.onTimeout(() -> {
            subscriptions.remove(subscription);
            emitter.complete();
        });
        emitter.onError(error -> subscriptions.remove(subscription));

        try
        {
            emitter.send(SseEmitter.event()
                    .name("connected")
                    .data(Map.of("month", normalizeMonth(month), "status", "ok")));
        }
        catch (IOException e)
        {
            subscriptions.remove(subscription);
            emitter.completeWithError(e);
        }
        return emitter;
    }

    public void publishSalaryChanged(Long employeeId, String employeeName, String month, boolean salaryUpdated)
    {
        if (subscriptions.isEmpty())
        {
            return;
        }
        String normalizedMonth = normalizeMonth(month);
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("employeeId", employeeId);
        payload.put("employeeName", employeeName == null ? "" : employeeName);
        payload.put("month", normalizedMonth);
        payload.put("salaryUpdated", salaryUpdated);
        payload.put("timestamp", System.currentTimeMillis());

        for (SalarySubscription subscription : subscriptions)
        {
            if (!subscription.matches(normalizedMonth))
            {
                continue;
            }
            try
            {
                subscription.getEmitter().send(SseEmitter.event()
                        .name("salary-updated")
                        .data(payload));
            }
            catch (IOException | IllegalStateException e)
            {
                log.debug("Remove closed salary realtime subscription: {}", e.getMessage());
                subscriptions.remove(subscription);
            }
        }
    }

    private String normalizeMonth(String month)
    {
        return month == null ? "" : month.trim();
    }

    private static class SalarySubscription
    {
        private final String month;
        private final SseEmitter emitter;

        private SalarySubscription(String month, SseEmitter emitter)
        {
            this.month = month == null ? "" : month.trim();
            this.emitter = emitter;
        }

        private boolean matches(String changedMonth)
        {
            return month.isEmpty() || changedMonth.isEmpty() || Objects.equals(month, changedMonth);
        }

        private SseEmitter getEmitter()
        {
            return emitter;
        }
    }
}
