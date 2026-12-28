package com.eventbooking.subscription.reminder.job;

import com.eventbooking.subscription.reminder.service.ReminderScanService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 到期提醒定时扫描（默认 30 秒一次，可配置）。
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "event-booking.reminder", name = "enabled", havingValue = "true")
public class ReminderScanScheduler {

    private final ReminderScanService reminderScanService;

    @Scheduled(fixedDelayString = "${event-booking.reminder.scan-interval-ms:30000}")
    public void scan() {
        try {
            int sentCount = reminderScanService.scanDueReminders();
            if (sentCount > 0) {
                log.info("提醒扫描完成，本次发送 {} 条到期提醒", sentCount);
            }
        } catch (Exception e) {
            log.error("提醒扫描任务异常", e);
        }
    }
}
