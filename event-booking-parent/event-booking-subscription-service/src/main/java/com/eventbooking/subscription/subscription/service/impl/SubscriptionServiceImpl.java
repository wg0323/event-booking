package com.eventbooking.subscription.subscription.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.eventbooking.api.catalog.CatalogEventDTO;
import com.eventbooking.api.catalog.EventBatchQueryDTO;
import com.eventbooking.api.catalog.EventClient;
import com.eventbooking.api.catalog.EventSnapshotDTO;
import com.eventbooking.api.catalog.OrganizerBatchQueryDTO;
import com.eventbooking.api.catalog.OrganizerBriefDTO;
import com.eventbooking.api.notification.NotificationRequestDTO;
import com.eventbooking.api.ticketing.StockReturnedEventDTO;
import com.eventbooking.common.constant.EventMessageConstant;
import com.eventbooking.common.exception.BizException;
import com.eventbooking.common.exception.ErrorCode;
import com.eventbooking.common.result.Result;
import com.eventbooking.common.util.TimeUtils;
import com.eventbooking.framework.consume.service.ConsumeRecordService;
import com.eventbooking.framework.outbox.service.OutboxService;
import com.eventbooking.subscription.subscription.dto.RuleUpdateDTO;
import com.eventbooking.subscription.subscription.entity.ReminderTask;
import com.eventbooking.subscription.subscription.entity.Subscription;
import com.eventbooking.subscription.subscription.entity.SubscriptionRule;
import com.eventbooking.subscription.subscription.mapper.ReminderTaskMapper;
import com.eventbooking.subscription.subscription.mapper.SubscriptionMapper;
import com.eventbooking.subscription.subscription.mapper.SubscriptionRuleMapper;
import com.eventbooking.subscription.subscription.service.SubscriptionService;
import com.eventbooking.subscription.subscription.vo.RuleVO;
import com.eventbooking.subscription.subscription.vo.SubscriberCountVO;
import com.eventbooking.subscription.subscription.vo.SubscriptionListVO;
import com.eventbooking.subscription.subscription.vo.SubscriptionStatusVO;
import com.eventbooking.subscription.subscription.vo.SubscriptionVO;
import com.eventbooking.subscription.subscription.vo.TargetSnapshotVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 订阅与提醒规则服务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SubscriptionServiceImpl extends ServiceImpl<SubscriptionMapper, Subscription>
        implements SubscriptionService {

    private static final String TARGET_EVENT = "EVENT";
    private static final String TARGET_ORGANIZER = "ORGANIZER";
    private static final String STATUS_ACTIVE = "ACTIVE";
    private static final String STATUS_CANCELLED = "CANCELLED";
    private static final String RULE_ON_SALE = "ON_SALE";
    private static final String RULE_STOCK_RETURN = "STOCK_RETURN";
    private static final String RULE_EVENT_CHANGE = "EVENT_CHANGE";
    private static final String RULE_EVENT_CANCEL = "EVENT_CANCEL";
    private static final String RULE_EVENT_REMIND = "EVENT_REMIND";
    private static final String RULE_ORGANIZER_NEW_EVENT = "ORGANIZER_NEW_EVENT";
    private static final Set<String> MANDATORY_RULES = Set.of(RULE_EVENT_CHANGE, RULE_EVENT_CANCEL);
    private static final int ON_SALE_OFFSET_MINUTES = 15;
    private static final DateTimeFormatter DISPLAY_FORMATTER = DateTimeFormatter.ofPattern("M月d日 HH:mm");
    private static final ZoneId DISPLAY_ZONE = ZoneId.of("Asia/Shanghai");

    private final SubscriptionRuleMapper subscriptionRuleMapper;
    private final ReminderTaskMapper reminderTaskMapper;
    private final EventClient eventClient;
    private final OutboxService outboxService;
    private final ConsumeRecordService consumeRecordService;
    private final TransactionTemplate transactionTemplate;

    @Override
    public SubscriptionVO subscribe(Long userId, String targetType, Long targetId) {
        String type = normalizeTargetType(targetType);
        EventSnapshotDTO eventSnapshot = null;
        OrganizerBriefDTO organizerBrief = null;
        if (TARGET_EVENT.equals(type)) {
            eventSnapshot = fetchEventSnapshot(targetId);
            if ("CANCELLED".equals(eventSnapshot.getEventStatus())) {
                throw new BizException(ErrorCode.SUBSCRIPTION_TARGET_UNAVAILABLE);
            }
        } else {
            organizerBrief = fetchOrganizerBrief(targetId);
        }
        EventSnapshotDTO finalEventSnapshot = eventSnapshot;
        Subscription subscription = transactionTemplate.execute(status -> {
            Subscription existing = findSubscription(userId, type, targetId);
            LocalDateTime now = TimeUtils.nowUtc();
            boolean newlyActive;
            Subscription target;
            if (existing == null) {
                target = new Subscription();
                target.setUserId(userId);
                target.setTargetType(type);
                target.setTargetId(targetId);
                target.setSubscriptionStatus(STATUS_ACTIVE);
                target.setCreateTime(now);
                target.setUpdateTime(now);
                save(target);
                newlyActive = true;
            } else {
                target = existing;
                newlyActive = !STATUS_ACTIVE.equals(existing.getSubscriptionStatus());
                if (newlyActive) {
                    target.setSubscriptionStatus(STATUS_ACTIVE);
                    target.setUpdateTime(now);
                    updateById(target);
                }
            }
            ensureDefaultRules(target);
            if (newlyActive && TARGET_EVENT.equals(type)) {
                List<SubscriptionRule> rules = listRules(target.getId());
                createTasksFromSnapshot(target, finalEventSnapshot, rules);
            }
            return target;
        });
        List<SubscriptionRule> rules = listRules(subscription.getId());
        TargetSnapshotVO targetSnapshot = TARGET_EVENT.equals(type)
                ? buildEventTarget(eventSnapshot)
                : buildOrganizerTarget(organizerBrief);
        return toVO(subscription, rules, targetSnapshot);
    }

    @Override
    public void unsubscribe(Long userId, String targetType, Long targetId) {
        String type = normalizeTargetType(targetType);
        transactionTemplate.executeWithoutResult(status -> {
            Subscription subscription = findSubscription(userId, type, targetId);
            if (subscription == null || !STATUS_ACTIVE.equals(subscription.getSubscriptionStatus())) {
                return;
            }
            LocalDateTime now = TimeUtils.nowUtc();
            subscription.setSubscriptionStatus(STATUS_CANCELLED);
            subscription.setUpdateTime(now);
            updateById(subscription);
            cancelPendingTasks(subscription.getId(), null, "CANCELLED");
        });
    }

    @Override
    public SubscriptionListVO listSubscriptions(Long userId, String targetType) {
        String type = StringUtils.hasText(targetType) ? normalizeTargetType(targetType) : null;
        LambdaQueryWrapper<Subscription> wrapper = new LambdaQueryWrapper<Subscription>()
                .eq(Subscription::getUserId, userId)
                .eq(Subscription::getSubscriptionStatus, STATUS_ACTIVE);
        if (type != null) {
            wrapper.eq(Subscription::getTargetType, type);
        }
        wrapper.orderByDesc(Subscription::getCreateTime).orderByDesc(Subscription::getId);
        List<Subscription> subscriptions = list(wrapper);
        List<Long> eventIds = new ArrayList<>();
        List<Long> organizerIds = new ArrayList<>();
        for (Subscription subscription : subscriptions) {
            if (TARGET_EVENT.equals(subscription.getTargetType())) {
                eventIds.add(subscription.getTargetId());
            } else {
                organizerIds.add(subscription.getTargetId());
            }
        }
        Map<Long, EventSnapshotDTO> eventMap = batchEventSnapshots(eventIds);
        Map<Long, OrganizerBriefDTO> organizerMap = batchOrganizerBriefs(organizerIds);
        List<SubscriptionVO> items = new ArrayList<>(subscriptions.size());
        for (Subscription subscription : subscriptions) {
            TargetSnapshotVO targetSnapshot = null;
            if (TARGET_EVENT.equals(subscription.getTargetType())) {
                EventSnapshotDTO snapshot = eventMap.get(subscription.getTargetId());
                targetSnapshot = snapshot == null ? null : buildEventTarget(snapshot);
            } else {
                OrganizerBriefDTO brief = organizerMap.get(subscription.getTargetId());
                targetSnapshot = brief == null ? null : buildOrganizerTarget(brief);
            }
            items.add(toVO(subscription, listRules(subscription.getId()), targetSnapshot));
        }
        SubscriptionListVO vo = new SubscriptionListVO();
        vo.setItems(items);
        return vo;
    }

    @Override
    public SubscriptionStatusVO status(Long userId, String targetType, Long targetId) {
        String type = normalizeTargetType(targetType);
        Subscription subscription = findSubscription(userId, type, targetId);
        SubscriptionStatusVO vo = new SubscriptionStatusVO();
        if (subscription == null || !STATUS_ACTIVE.equals(subscription.getSubscriptionStatus())) {
            vo.setSubscribed(false);
            vo.setRules(new ArrayList<>());
            return vo;
        }
        vo.setSubscribed(true);
        vo.setSubscriptionId(subscription.getId());
        vo.setRules(toRuleVOs(listRules(subscription.getId())));
        return vo;
    }

    @Override
    public SubscriptionVO updateRules(Long userId, Long subscriptionId, RuleUpdateDTO dto) {
        Subscription subscription = getById(subscriptionId);
        if (subscription == null || !userId.equals(subscription.getUserId())
                || !STATUS_ACTIVE.equals(subscription.getSubscriptionStatus())) {
            throw new BizException(ErrorCode.SUBSCRIPTION_NOT_FOUND);
        }
        if (dto == null || dto.getRules() == null || dto.getRules().isEmpty()) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, "规则列表不能为空");
        }
        List<SubscriptionRule> currentRules = listRules(subscriptionId);
        Map<String, SubscriptionRule> ruleMap = new HashMap<>();
        for (SubscriptionRule rule : currentRules) {
            ruleMap.put(ruleKey(rule.getRuleCode(), rule.getOffsetMinutes()), rule);
        }
        List<SubscriptionRule> toUpdate = new ArrayList<>();
        for (RuleUpdateDTO.RuleUpdateItem item : dto.getRules()) {
            if (item == null || !StringUtils.hasText(item.getRuleCode()) || item.getOffsetMinutes() == null
                    || item.getEnabled() == null) {
                throw new BizException(ErrorCode.VALIDATION_ERROR, "规则更新项不完整");
            }
            SubscriptionRule rule = ruleMap.get(ruleKey(item.getRuleCode().trim(), item.getOffsetMinutes()));
            if (rule == null) {
                throw new BizException(ErrorCode.SUBSCRIPTION_RULE_NOT_FOUND);
            }
            if (MANDATORY_RULES.contains(rule.getRuleCode()) && !item.getEnabled()) {
                throw new BizException(ErrorCode.SUBSCRIPTION_RULE_MANDATORY);
            }
            rule.setEnabled(item.getEnabled());
            toUpdate.add(rule);
        }
        EventSnapshotDTO eventSnapshot = null;
        if (TARGET_EVENT.equals(subscription.getTargetType())) {
            eventSnapshot = fetchEventSnapshot(subscription.getTargetId());
        }
        EventSnapshotDTO finalSnapshot = eventSnapshot;
        transactionTemplate.executeWithoutResult(status -> {
            LocalDateTime now = TimeUtils.nowUtc();
            for (SubscriptionRule rule : toUpdate) {
                rule.setUpdateTime(now);
                subscriptionRuleMapper.updateById(rule);
                if (RULE_ON_SALE.equals(rule.getRuleCode()) || RULE_EVENT_REMIND.equals(rule.getRuleCode())) {
                    if (Boolean.TRUE.equals(rule.getEnabled())) {
                        if (finalSnapshot != null) {
                            createTasksFromSnapshot(subscription, finalSnapshot, List.of(rule));
                        }
                    } else {
                        cancelPendingTasksByRule(subscription.getId(), subscription.getTargetId(),
                                rule.getRuleCode(), rule.getOffsetMinutes(), "CANCELLED");
                    }
                }
            }
        });
        List<SubscriptionRule> latestRules = listRules(subscriptionId);
        TargetSnapshotVO targetSnapshot = TARGET_EVENT.equals(subscription.getTargetType())
                ? buildEventTarget(finalSnapshot) : null;
        if (targetSnapshot == null && TARGET_ORGANIZER.equals(subscription.getTargetType())) {
            try {
                targetSnapshot = buildOrganizerTarget(fetchOrganizerBrief(subscription.getTargetId()));
            } catch (BizException e) {
                log.warn("补齐主办方快照失败 organizerId={}", subscription.getTargetId());
            }
        }
        return toVO(subscription, latestRules, targetSnapshot);
    }

    @Override
    public SubscriberCountVO countOrganizerSubscribers(Long organizerId) {
        Long count = baseMapper.selectCount(new LambdaQueryWrapper<Subscription>()
                .eq(Subscription::getTargetType, TARGET_ORGANIZER)
                .eq(Subscription::getTargetId, organizerId)
                .eq(Subscription::getSubscriptionStatus, STATUS_ACTIVE));
        SubscriberCountVO vo = new SubscriberCountVO();
        vo.setOrganizerId(organizerId);
        vo.setCount(count == null ? 0 : count.intValue());
        return vo;
    }

    @Override
    public void handleCatalogEvent(String messageId, String eventType, CatalogEventDTO event) {
        if (event == null || event.getEventId() == null) {
            log.warn("活动事件载荷缺少 eventId eventType={} messageId={}", eventType, messageId);
            return;
        }
        transactionTemplate.executeWithoutResult(status -> {
            if (!consumeRecordService.tryConsume(EventMessageConstant.CONSUMER_GROUP_SUBSCRIPTION, messageId)) {
                log.info("活动事件已消费，忽略重复投递 messageId={} eventType={}", messageId, eventType);
                return;
            }
            switch (eventType == null ? "" : eventType) {
                case EventMessageConstant.EVENT_CATALOG_PUBLISHED -> handlePublished(event);
                case EventMessageConstant.EVENT_CATALOG_CHANGED -> handleChanged(event);
                case EventMessageConstant.EVENT_CATALOG_CANCELLED -> handleCancelled(event);
                case EventMessageConstant.EVENT_CATALOG_ENDED -> handleEnded(event);
                default -> log.warn("忽略未知活动事件类型 eventType={}", eventType);
            }
        });
    }

    @Override
    public void handleStockReturnedEvent(String messageId, StockReturnedEventDTO event) {
        if (event == null || event.getEventId() == null) {
            log.warn("库存回流事件缺少 eventId messageId={}", messageId);
            return;
        }
        transactionTemplate.executeWithoutResult(status -> {
            if (!consumeRecordService.tryConsume(
                    EventMessageConstant.CONSUMER_GROUP_SUBSCRIPTION_TICKETING, messageId)) {
                log.info("库存回流事件已消费，忽略重复投递 messageId={}", messageId);
                return;
            }
            LocalDateTime now = TimeUtils.nowUtc();
            LocalDateTime bucket = now.withMinute(now.getMinute() < 30 ? 0 : 30).withSecond(0).withNano(0);
            String bucketStart = bucket.format(DateTimeFormatter.ofPattern("yyyyMMddHHmm"));
            List<Subscription> subscriptions = list(new LambdaQueryWrapper<Subscription>()
                    .eq(Subscription::getTargetType, TARGET_EVENT)
                    .eq(Subscription::getTargetId, event.getEventId())
                    .eq(Subscription::getSubscriptionStatus, STATUS_ACTIVE));
            for (Subscription subscription : subscriptions) {
                Map<String, SubscriptionRule> rules = ruleMap(listRules(subscription.getId()));
                SubscriptionRule stockRule = rules.get(ruleKey(RULE_STOCK_RETURN, 0));
                if (stockRule == null || Boolean.FALSE.equals(stockRule.getEnabled())) {
                    continue;
                }
                Map<String, String> variables = baseVariables(
                        event.getEventTitle() == null ? "" : event.getEventTitle(), "",
                        event.getVenueName() == null ? "" : event.getVenueName(),
                        event.getStartTime(), null, null, null);
                appendNotification(subscription.getUserId(), RULE_STOCK_RETURN, RULE_STOCK_RETURN, variables,
                        TARGET_EVENT, event.getEventId(), "/events/" + event.getEventId(), null,
                        "STOCK_RETURN:" + event.getEventId() + ":" + subscription.getUserId() + ":" + bucketStart);
            }
        });
    }

    private void handlePublished(CatalogEventDTO event) {
        List<Subscription> subscriptions = list(new LambdaQueryWrapper<Subscription>()
                .eq(Subscription::getTargetType, TARGET_ORGANIZER)
                .eq(Subscription::getTargetId, event.getOrganizerId())
                .eq(Subscription::getSubscriptionStatus, STATUS_ACTIVE));
        for (Subscription subscription : subscriptions) {
            Map<String, SubscriptionRule> rules = ruleMap(listRules(subscription.getId()));
            SubscriptionRule rule = rules.get(ruleKey(RULE_ORGANIZER_NEW_EVENT, 0));
            if (rule != null && Boolean.FALSE.equals(rule.getEnabled())) {
                continue;
            }
            Map<String, String> variables = baseVariables(event.getTitle(), event.getOrganizerName(),
                    event.getVenueName(), event.getStartTime(), event.getSaleStartTime(), null, null);
            appendNotification(subscription.getUserId(), RULE_ORGANIZER_NEW_EVENT, RULE_ORGANIZER_NEW_EVENT,
                    variables, TARGET_EVENT, event.getEventId(), "/events/" + event.getEventId(),
                    event.getEventVersion(),
                    "ORGANIZER_NEW_EVENT:" + event.getEventId() + ":" + subscription.getUserId());
        }
    }

    private void handleChanged(CatalogEventDTO event) {
        int version = event.getEventVersion() == null ? 0 : event.getEventVersion();
        List<Subscription> subscriptions = list(new LambdaQueryWrapper<Subscription>()
                .eq(Subscription::getTargetType, TARGET_EVENT)
                .eq(Subscription::getTargetId, event.getEventId())
                .eq(Subscription::getSubscriptionStatus, STATUS_ACTIVE));
        for (Subscription subscription : subscriptions) {
            List<SubscriptionRule> rules = listRules(subscription.getId());
            supersedePendingTasks(subscription.getId(), event.getEventId(), version);
            createTasksFromCatalogEvent(subscription, event, rules);
            Map<String, SubscriptionRule> rulesMap = ruleMap(rules);
            SubscriptionRule changeRule = rulesMap.get(ruleKey(RULE_EVENT_CHANGE, 0));
            if (changeRule != null && Boolean.FALSE.equals(changeRule.getEnabled())) {
                continue;
            }
            String changeSummary = "时间调整为 " + formatTime(event.getStartTime())
                    + "，地点：" + nullToEmpty(event.getVenueName());
            Map<String, String> variables = baseVariables(event.getTitle(), event.getOrganizerName(),
                    event.getVenueName(), event.getStartTime(), event.getSaleStartTime(), null, changeSummary);
            appendNotification(subscription.getUserId(), RULE_EVENT_CHANGE, RULE_EVENT_CHANGE, variables,
                    TARGET_EVENT, event.getEventId(), "/events/" + event.getEventId(), version,
                    "EVENT_CHANGED:" + event.getEventId() + ":" + version + ":" + subscription.getUserId());
        }
    }

    private void handleCancelled(CatalogEventDTO event) {
        int version = event.getEventVersion() == null ? 0 : event.getEventVersion();
        List<Subscription> subscriptions = list(new LambdaQueryWrapper<Subscription>()
                .eq(Subscription::getTargetType, TARGET_EVENT)
                .eq(Subscription::getTargetId, event.getEventId())
                .eq(Subscription::getSubscriptionStatus, STATUS_ACTIVE));
        for (Subscription subscription : subscriptions) {
            cancelPendingTasks(subscription.getId(), event.getEventId(), "CANCELLED");
            Map<String, SubscriptionRule> rulesMap = ruleMap(listRules(subscription.getId()));
            SubscriptionRule cancelRule = rulesMap.get(ruleKey(RULE_EVENT_CANCEL, 0));
            if (cancelRule != null && Boolean.FALSE.equals(cancelRule.getEnabled())) {
                continue;
            }
            Map<String, String> variables = baseVariables(event.getTitle(), event.getOrganizerName(),
                    event.getVenueName(), event.getStartTime(), event.getSaleStartTime(),
                    event.getCancelReason(), null);
            appendNotification(subscription.getUserId(), RULE_EVENT_CANCEL, RULE_EVENT_CANCEL, variables,
                    TARGET_EVENT, event.getEventId(), "/events/" + event.getEventId(), version,
                    "EVENT_CANCELLED:" + event.getEventId() + ":" + version + ":" + subscription.getUserId());
        }
    }

    private void handleEnded(CatalogEventDTO event) {
        List<Subscription> subscriptions = list(new LambdaQueryWrapper<Subscription>()
                .eq(Subscription::getTargetType, TARGET_EVENT)
                .eq(Subscription::getTargetId, event.getEventId())
                .eq(Subscription::getSubscriptionStatus, STATUS_ACTIVE));
        for (Subscription subscription : subscriptions) {
            cancelPendingTasks(subscription.getId(), event.getEventId(), "CANCELLED");
        }
    }

    private void ensureDefaultRules(Subscription subscription) {
        List<SubscriptionRule> existing = listRules(subscription.getId());
        if (!existing.isEmpty()) {
            return;
        }
        LocalDateTime now = TimeUtils.nowUtc();
        List<RuleDefault> defaults = TARGET_EVENT.equals(subscription.getTargetType())
                ? List.of(
                        new RuleDefault(RULE_ON_SALE, ON_SALE_OFFSET_MINUTES, true),
                        new RuleDefault(RULE_EVENT_REMIND, 60, true),
                        new RuleDefault(RULE_EVENT_REMIND, 1440, false),
                        new RuleDefault(RULE_STOCK_RETURN, 0, false),
                        new RuleDefault(RULE_EVENT_CHANGE, 0, true),
                        new RuleDefault(RULE_EVENT_CANCEL, 0, true))
                : List.of(new RuleDefault(RULE_ORGANIZER_NEW_EVENT, 0, true));
        for (RuleDefault item : defaults) {
            SubscriptionRule rule = new SubscriptionRule();
            rule.setSubscriptionId(subscription.getId());
            rule.setRuleCode(item.code());
            rule.setOffsetMinutes(item.offsetMinutes());
            rule.setEnabled(item.enabled());
            rule.setCreateTime(now);
            rule.setUpdateTime(now);
            subscriptionRuleMapper.insert(rule);
        }
    }

    private List<SubscriptionRule> listRules(Long subscriptionId) {
        return subscriptionRuleMapper.selectList(new LambdaQueryWrapper<SubscriptionRule>()
                .eq(SubscriptionRule::getSubscriptionId, subscriptionId)
                .orderByAsc(SubscriptionRule::getId));
    }

    private void createTasksFromSnapshot(Subscription subscription, EventSnapshotDTO snapshot,
                                         List<SubscriptionRule> rules) {
        createTasks(subscription, snapshot.getId(), snapshot.getEventStatus(), snapshot.getStartTime(),
                snapshot.getSaleStartTime(), snapshot.getEventVersion(), rules);
    }

    private void createTasksFromCatalogEvent(Subscription subscription, CatalogEventDTO event,
                                             List<SubscriptionRule> rules) {
        createTasks(subscription, event.getEventId(), event.getEventStatus(), event.getStartTime(),
                event.getSaleStartTime(), event.getEventVersion(), rules);
    }

    private void createTasks(Subscription subscription, Long eventId, String eventStatus, LocalDateTime startTime,
                             LocalDateTime saleStartTime, Integer eventVersion, List<SubscriptionRule> rules) {
        if (!"PUBLISHED".equals(eventStatus) || startTime == null) {
            return;
        }
        LocalDateTime now = TimeUtils.nowUtc();
        int version = eventVersion == null ? 0 : eventVersion;
        for (SubscriptionRule rule : rules) {
            if (!Boolean.TRUE.equals(rule.getEnabled())) {
                continue;
            }
            if (RULE_ON_SALE.equals(rule.getRuleCode())) {
                if (saleStartTime == null || !saleStartTime.isAfter(now) || !startTime.isAfter(now)) {
                    continue;
                }
                LocalDateTime scheduled = saleStartTime.minusMinutes(ON_SALE_OFFSET_MINUTES);
                if (scheduled.isAfter(now)) {
                    insertTaskIfAbsent(subscription, eventId, RULE_ON_SALE, ON_SALE_OFFSET_MINUTES,
                            scheduled, version);
                }
            } else if (RULE_EVENT_REMIND.equals(rule.getRuleCode())) {
                if (!startTime.isAfter(now)) {
                    continue;
                }
                int offset = rule.getOffsetMinutes() == null ? 0 : rule.getOffsetMinutes();
                LocalDateTime scheduled = startTime.minusMinutes(offset);
                if (scheduled.isAfter(now)) {
                    insertTaskIfAbsent(subscription, eventId, RULE_EVENT_REMIND, offset, scheduled, version);
                }
            }
        }
    }

    private void insertTaskIfAbsent(Subscription subscription, Long eventId, String ruleCode, int offsetMinutes,
                                    LocalDateTime scheduledTime, int eventVersion) {
        Long count = reminderTaskMapper.selectCount(new LambdaQueryWrapper<ReminderTask>()
                .eq(ReminderTask::getSubscriptionId, subscription.getId())
                .eq(ReminderTask::getEventId, eventId)
                .eq(ReminderTask::getRuleCode, ruleCode)
                .eq(ReminderTask::getOffsetMinutes, offsetMinutes)
                .eq(ReminderTask::getEventVersion, eventVersion));
        if (count != null && count > 0) {
            return;
        }
        LocalDateTime now = TimeUtils.nowUtc();
        ReminderTask task = new ReminderTask();
        task.setSubscriptionId(subscription.getId());
        task.setUserId(subscription.getUserId());
        task.setEventId(eventId);
        task.setRuleCode(ruleCode);
        task.setOffsetMinutes(offsetMinutes);
        task.setScheduledTime(scheduledTime);
        task.setEventVersion(eventVersion);
        task.setTaskStatus("PENDING");
        task.setCreateTime(now);
        task.setUpdateTime(now);
        reminderTaskMapper.insert(task);
    }

    private void cancelPendingTasks(Long subscriptionId, Long eventId, String status) {
        LocalDateTime now = TimeUtils.nowUtc();
        LambdaUpdateWrapper<ReminderTask> wrapper = new LambdaUpdateWrapper<ReminderTask>()
                .eq(ReminderTask::getSubscriptionId, subscriptionId)
                .eq(ReminderTask::getTaskStatus, "PENDING")
                .set(ReminderTask::getTaskStatus, status)
                .set(ReminderTask::getUpdateTime, now);
        if (eventId != null) {
            wrapper.eq(ReminderTask::getEventId, eventId);
        }
        reminderTaskMapper.update(null, wrapper);
    }

    private void cancelPendingTasksByRule(Long subscriptionId, Long eventId, String ruleCode, int offsetMinutes,
                                          String status) {
        LocalDateTime now = TimeUtils.nowUtc();
        reminderTaskMapper.update(null, new LambdaUpdateWrapper<ReminderTask>()
                .eq(ReminderTask::getSubscriptionId, subscriptionId)
                .eq(ReminderTask::getEventId, eventId)
                .eq(ReminderTask::getRuleCode, ruleCode)
                .eq(ReminderTask::getOffsetMinutes, offsetMinutes)
                .eq(ReminderTask::getTaskStatus, "PENDING")
                .set(ReminderTask::getTaskStatus, status)
                .set(ReminderTask::getUpdateTime, now));
    }

    private void supersedePendingTasks(Long subscriptionId, Long eventId, int newVersion) {
        LocalDateTime now = TimeUtils.nowUtc();
        reminderTaskMapper.update(null, new LambdaUpdateWrapper<ReminderTask>()
                .eq(ReminderTask::getSubscriptionId, subscriptionId)
                .eq(ReminderTask::getEventId, eventId)
                .eq(ReminderTask::getTaskStatus, "PENDING")
                .ne(ReminderTask::getEventVersion, newVersion)
                .set(ReminderTask::getTaskStatus, "SUPERSEDED")
                .set(ReminderTask::getUpdateTime, now));
    }

    private void appendNotification(Long userId, String notificationType, String templateCode,
                                    Map<String, String> variables, String targetType, Long targetId,
                                    String routePath, Integer eventVersion, String dedupeKey) {
        NotificationRequestDTO request = new NotificationRequestDTO();
        request.setUserId(userId);
        request.setNotificationType(notificationType);
        request.setTemplateCode(templateCode);
        request.setVariables(variables);
        request.setTargetType(targetType);
        request.setTargetId(targetId);
        request.setRoutePath(routePath);
        request.setEventVersion(eventVersion);
        request.setDedupeKey(dedupeKey);
        outboxService.append("NOTIFICATION", String.valueOf(userId),
                EventMessageConstant.EVENT_NOTIFICATION_REQUEST, request);
    }

    private Map<String, String> baseVariables(String title, String organizerName, String venueName,
                                              LocalDateTime startTime, LocalDateTime saleStartTime,
                                              String cancelReason, String changeSummary) {
        Map<String, String> variables = new LinkedHashMap<>();
        variables.put("eventTitle", nullToEmpty(title));
        variables.put("organizerName", nullToEmpty(organizerName));
        variables.put("venueName", nullToEmpty(venueName));
        variables.put("startTimeText", formatTime(startTime));
        variables.put("saleStartTimeText", formatTime(saleStartTime));
        variables.put("cancelReason", cancelReason == null ? "" : cancelReason);
        variables.put("changeSummary", changeSummary == null ? "" : changeSummary);
        return variables;
    }

    private String formatTime(LocalDateTime utcTime) {
        if (utcTime == null) {
            return "";
        }
        return utcTime.atZone(ZoneOffset.UTC).withZoneSameInstant(DISPLAY_ZONE).format(DISPLAY_FORMATTER);
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private String normalizeTargetType(String targetType) {
        String type = targetType == null ? "" : targetType.trim().toUpperCase();
        if (!TARGET_EVENT.equals(type) && !TARGET_ORGANIZER.equals(type)) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, "targetType 仅支持 EVENT 或 ORGANIZER");
        }
        return type;
    }

    private Subscription findSubscription(Long userId, String targetType, Long targetId) {
        return getOne(new LambdaQueryWrapper<Subscription>()
                .eq(Subscription::getUserId, userId)
                .eq(Subscription::getTargetType, targetType)
                .eq(Subscription::getTargetId, targetId)
                .last("LIMIT 1"));
    }

    private EventSnapshotDTO fetchEventSnapshot(Long eventId) {
        Result<EventSnapshotDTO> result;
        try {
            result = eventClient.getEventSnapshot(eventId);
        } catch (BizException e) {
            if (ErrorCode.CATALOG_EVENT_NOT_FOUND.getCode().equals(e.getCode())) {
                throw new BizException(ErrorCode.SUBSCRIPTION_TARGET_NOT_FOUND);
            }
            throw e;
        } catch (Exception e) {
            log.warn("调用活动目录获取活动快照失败 eventId={}", eventId, e);
            throw new BizException(ErrorCode.REMOTE_SERVICE_ERROR);
        }
        if (result == null || !"OK".equals(result.getCode()) || result.getData() == null) {
            if (result != null && ErrorCode.CATALOG_EVENT_NOT_FOUND.getCode().equals(result.getCode())) {
                throw new BizException(ErrorCode.SUBSCRIPTION_TARGET_NOT_FOUND);
            }
            throw new BizException(ErrorCode.REMOTE_SERVICE_ERROR,
                    result == null || !StringUtils.hasText(result.getMessage())
                            ? ErrorCode.REMOTE_SERVICE_ERROR.getMessage() : result.getMessage());
        }
        return result.getData();
    }

    private OrganizerBriefDTO fetchOrganizerBrief(Long organizerId) {
        Result<OrganizerBriefDTO> result;
        try {
            result = eventClient.getOrganizerBrief(organizerId);
        } catch (BizException e) {
            if (ErrorCode.CATALOG_ORGANIZER_NOT_FOUND.getCode().equals(e.getCode())) {
                throw new BizException(ErrorCode.SUBSCRIPTION_TARGET_NOT_FOUND);
            }
            throw e;
        } catch (Exception e) {
            log.warn("调用活动目录获取主办方快照失败 organizerId={}", organizerId, e);
            throw new BizException(ErrorCode.REMOTE_SERVICE_ERROR);
        }
        if (result == null || !"OK".equals(result.getCode()) || result.getData() == null) {
            if (result != null && ErrorCode.CATALOG_ORGANIZER_NOT_FOUND.getCode().equals(result.getCode())) {
                throw new BizException(ErrorCode.SUBSCRIPTION_TARGET_NOT_FOUND);
            }
            throw new BizException(ErrorCode.REMOTE_SERVICE_ERROR,
                    result == null || !StringUtils.hasText(result.getMessage())
                            ? ErrorCode.REMOTE_SERVICE_ERROR.getMessage() : result.getMessage());
        }
        return result.getData();
    }

    private Map<Long, EventSnapshotDTO> batchEventSnapshots(List<Long> eventIds) {
        Map<Long, EventSnapshotDTO> map = new HashMap<>();
        if (eventIds == null || eventIds.isEmpty()) {
            return map;
        }
        try {
            EventBatchQueryDTO query = new EventBatchQueryDTO();
            query.setEventIds(eventIds);
            Result<List<EventSnapshotDTO>> result = eventClient.batchGetEventSnapshots(query);
            if (result != null && "OK".equals(result.getCode()) && result.getData() != null) {
                for (EventSnapshotDTO snapshot : result.getData()) {
                    map.put(snapshot.getId(), snapshot);
                }
            }
        } catch (Exception e) {
            log.warn("批量补齐活动快照失败 eventIds={}", eventIds, e);
        }
        return map;
    }

    private Map<Long, OrganizerBriefDTO> batchOrganizerBriefs(List<Long> organizerIds) {
        Map<Long, OrganizerBriefDTO> map = new HashMap<>();
        if (organizerIds == null || organizerIds.isEmpty()) {
            return map;
        }
        try {
            OrganizerBatchQueryDTO query = new OrganizerBatchQueryDTO();
            query.setOrganizerIds(organizerIds);
            Result<List<OrganizerBriefDTO>> result = eventClient.batchGetOrganizerBriefs(query);
            if (result != null && "OK".equals(result.getCode()) && result.getData() != null) {
                for (OrganizerBriefDTO brief : result.getData()) {
                    map.put(brief.getId(), brief);
                }
            }
        } catch (Exception e) {
            log.warn("批量补齐主办方快照失败 organizerIds={}", organizerIds, e);
        }
        return map;
    }

    private TargetSnapshotVO buildEventTarget(EventSnapshotDTO snapshot) {
        if (snapshot == null) {
            return null;
        }
        TargetSnapshotVO vo = new TargetSnapshotVO();
        vo.setId(snapshot.getId());
        vo.setTargetType(TARGET_EVENT);
        vo.setTitle(snapshot.getTitle());
        vo.setCoverUrl(snapshot.getCoverUrl());
        vo.setSubtitle(snapshot.getVenueName());
        vo.setStartTime(snapshot.getStartTime());
        vo.setEndTime(snapshot.getEndTime());
        vo.setSaleStartTime(snapshot.getSaleStartTime());
        vo.setSaleEndTime(snapshot.getSaleEndTime());
        vo.setCityCode(snapshot.getCityCode());
        vo.setVenueName(snapshot.getVenueName());
        vo.setEventVersion(snapshot.getEventVersion());
        vo.setEventStatus(snapshot.getEventStatus());
        vo.setOrganizerName(snapshot.getOrganizerName());
        return vo;
    }

    private TargetSnapshotVO buildOrganizerTarget(OrganizerBriefDTO brief) {
        if (brief == null) {
            return null;
        }
        TargetSnapshotVO vo = new TargetSnapshotVO();
        vo.setId(brief.getId());
        vo.setTargetType(TARGET_ORGANIZER);
        vo.setTitle(brief.getName());
        vo.setCoverUrl(brief.getAvatarUrl());
        vo.setSubtitle(brief.getBio());
        vo.setOrganizerName(brief.getName());
        vo.setOrganizerAvatarUrl(brief.getAvatarUrl());
        vo.setOrganizerBio(brief.getBio());
        return vo;
    }

    private SubscriptionVO toVO(Subscription subscription, List<SubscriptionRule> rules,
                                TargetSnapshotVO targetSnapshot) {
        SubscriptionVO vo = new SubscriptionVO();
        vo.setId(subscription.getId());
        vo.setTargetType(subscription.getTargetType());
        vo.setTargetId(subscription.getTargetId());
        vo.setSubscriptionStatus(subscription.getSubscriptionStatus());
        vo.setCreateTime(subscription.getCreateTime());
        vo.setTarget(targetSnapshot);
        vo.setRules(toRuleVOs(rules));
        return vo;
    }

    private List<RuleVO> toRuleVOs(List<SubscriptionRule> rules) {
        List<RuleVO> result = new ArrayList<>(rules.size());
        for (SubscriptionRule rule : rules) {
            RuleVO vo = new RuleVO();
            vo.setId(rule.getId());
            vo.setRuleCode(rule.getRuleCode());
            vo.setOffsetMinutes(rule.getOffsetMinutes());
            vo.setEnabled(rule.getEnabled());
            vo.setMandatory(MANDATORY_RULES.contains(rule.getRuleCode()));
            result.add(vo);
        }
        return result;
    }

    private Map<String, SubscriptionRule> ruleMap(List<SubscriptionRule> rules) {
        Map<String, SubscriptionRule> map = new HashMap<>();
        for (SubscriptionRule rule : rules) {
            map.put(ruleKey(rule.getRuleCode(), rule.getOffsetMinutes()), rule);
        }
        return map;
    }

    private String ruleKey(String ruleCode, Integer offsetMinutes) {
        return ruleCode + ":" + (offsetMinutes == null ? 0 : offsetMinutes);
    }

    private record RuleDefault(String code, int offsetMinutes, boolean enabled) {
    }
}
