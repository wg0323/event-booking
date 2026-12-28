package com.eventbooking.subscription.reminder.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.eventbooking.api.catalog.EventClient;
import com.eventbooking.api.catalog.EventSnapshotDTO;
import com.eventbooking.api.notification.NotificationRequestDTO;
import com.eventbooking.common.constant.EventMessageConstant;
import com.eventbooking.common.exception.ErrorCode;
import com.eventbooking.common.result.Result;
import com.eventbooking.common.util.TimeUtils;
import com.eventbooking.framework.outbox.service.OutboxService;
import com.eventbooking.subscription.reminder.service.ReminderScanService;
import com.eventbooking.subscription.subscription.entity.ReminderTask;
import com.eventbooking.subscription.subscription.entity.Subscription;
import com.eventbooking.subscription.subscription.entity.SubscriptionRule;
import com.eventbooking.subscription.subscription.mapper.ReminderTaskMapper;
import com.eventbooking.subscription.subscription.mapper.SubscriptionRuleMapper;
import com.eventbooking.subscription.subscription.service.SubscriptionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 到期提醒扫描实现：单任务事务 CAS PENDING→SENT 并写 Outbox。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ReminderScanServiceImpl implements ReminderScanService {

    private static final int SCAN_BATCH_SIZE = 100;
    private static final String TARGET_EVENT = "EVENT";
    private static final String STATUS_ACTIVE = "ACTIVE";
    private static final String RULE_ON_SALE = "ON_SALE";
    private static final String RULE_EVENT_REMIND = "EVENT_REMIND";
    private static final DateTimeFormatter DISPLAY_FORMATTER = DateTimeFormatter.ofPattern("M月d日 HH:mm");
    private static final ZoneId DISPLAY_ZONE = ZoneId.of("Asia/Shanghai");

    private final ReminderTaskMapper reminderTaskMapper;
    private final SubscriptionRuleMapper subscriptionRuleMapper;
    private final SubscriptionService subscriptionService;
    private final EventClient eventClient;
    private final OutboxService outboxService;
    private final TransactionTemplate transactionTemplate;

    @Override
    public int scanDueReminders() {
        LocalDateTime now = TimeUtils.nowUtc();
        List<ReminderTask> tasks = reminderTaskMapper.selectList(new LambdaQueryWrapper<ReminderTask>()
                .eq(ReminderTask::getTaskStatus, "PENDING")
                .le(ReminderTask::getScheduledTime, now)
                .orderByAsc(ReminderTask::getScheduledTime)
                .last("LIMIT " + SCAN_BATCH_SIZE));
        int sentCount = 0;
        for (ReminderTask task : tasks) {
            try {
                if (processTask(task)) {
                    sentCount++;
                }
            } catch (Exception e) {
                log.error("处理提醒任务失败，任务保持 PENDING 等待下轮重试 taskId={}", task.getId(), e);
            }
        }
        return sentCount;
    }

    private boolean processTask(ReminderTask task) {
        Subscription subscription = subscriptionService.getById(task.getSubscriptionId());
        if (subscription == null || !STATUS_ACTIVE.equals(subscription.getSubscriptionStatus())
                || !TARGET_EVENT.equals(subscription.getTargetType())) {
            cancelTask(task.getId());
            return false;
        }
        SubscriptionRule rule = subscriptionRuleMapper.selectOne(new LambdaQueryWrapper<SubscriptionRule>()
                .eq(SubscriptionRule::getSubscriptionId, task.getSubscriptionId())
                .eq(SubscriptionRule::getRuleCode, task.getRuleCode())
                .eq(SubscriptionRule::getOffsetMinutes, task.getOffsetMinutes())
                .last("LIMIT 1"));
        if (rule == null || Boolean.FALSE.equals(rule.getEnabled())) {
            cancelTask(task.getId());
            return false;
        }
        EventSnapshotDTO snapshot;
        try {
            Result<EventSnapshotDTO> result = eventClient.getEventSnapshot(task.getEventId());
            if (result == null || !"OK".equals(result.getCode()) || result.getData() == null) {
                if (result != null && ErrorCode.CATALOG_EVENT_NOT_FOUND.getCode().equals(result.getCode())) {
                    cancelTask(task.getId());
                    return false;
                }
                log.warn("提醒扫描查询活动快照失败，任务保持 PENDING taskId={} eventId={} code={}",
                        task.getId(), task.getEventId(), result == null ? null : result.getCode());
                return false;
            }
            snapshot = result.getData();
        } catch (Exception e) {
            log.warn("提醒扫描调用活动目录异常，任务保持 PENDING taskId={}", task.getId(), e);
            return false;
        }
        LocalDateTime now = TimeUtils.nowUtc();
        if (!"PUBLISHED".equals(snapshot.getEventStatus())) {
            cancelTask(task.getId());
            return false;
        }
        if (RULE_EVENT_REMIND.equals(task.getRuleCode())) {
            if (snapshot.getStartTime() == null || !snapshot.getStartTime().isAfter(now)) {
                cancelTask(task.getId());
                return false;
            }
        } else if (RULE_ON_SALE.equals(task.getRuleCode())) {
            if (snapshot.getSaleStartTime() == null || !snapshot.getSaleStartTime().isAfter(now)) {
                cancelTask(task.getId());
                return false;
            }
        }
        Boolean processed = transactionTemplate.execute(status -> {
            LocalDateTime current = TimeUtils.nowUtc();
            int updated = reminderTaskMapper.update(null, new LambdaUpdateWrapper<ReminderTask>()
                    .eq(ReminderTask::getId, task.getId())
                    .eq(ReminderTask::getTaskStatus, "PENDING")
                    .set(ReminderTask::getTaskStatus, "SENT")
                    .set(ReminderTask::getUpdateTime, current));
            if (updated == 0) {
                return false;
            }
            NotificationRequestDTO request = new NotificationRequestDTO();
            request.setUserId(task.getUserId());
            request.setNotificationType(task.getRuleCode());
            request.setTemplateCode(task.getRuleCode());
            Map<String, String> variables = new LinkedHashMap<>();
            variables.put("eventTitle", safe(snapshot.getTitle()));
            variables.put("organizerName", safe(snapshot.getOrganizerName()));
            variables.put("venueName", safe(snapshot.getVenueName()));
            variables.put("startTimeText", formatTime(snapshot.getStartTime()));
            variables.put("saleStartTimeText", formatTime(snapshot.getSaleStartTime()));
            request.setVariables(variables);
            request.setTargetType(TARGET_EVENT);
            request.setTargetId(task.getEventId());
            request.setRoutePath("/events/" + task.getEventId());
            request.setEventVersion(task.getEventVersion());
            request.setDedupeKey("REMINDER:" + task.getId());
            outboxService.append("NOTIFICATION", String.valueOf(task.getUserId()),
                    EventMessageConstant.EVENT_NOTIFICATION_REQUEST, request);
            return true;
        });
        return Boolean.TRUE.equals(processed);
    }

    private void cancelTask(Long taskId) {
        LocalDateTime now = TimeUtils.nowUtc();
        reminderTaskMapper.update(null, new LambdaUpdateWrapper<ReminderTask>()
                .eq(ReminderTask::getId, taskId)
                .eq(ReminderTask::getTaskStatus, "PENDING")
                .set(ReminderTask::getTaskStatus, "CANCELLED")
                .set(ReminderTask::getUpdateTime, now));
    }

    private String formatTime(LocalDateTime utcTime) {
        if (utcTime == null) {
            return "";
        }
        return utcTime.atZone(ZoneOffset.UTC).withZoneSameInstant(DISPLAY_ZONE).format(DISPLAY_FORMATTER);
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }
}
