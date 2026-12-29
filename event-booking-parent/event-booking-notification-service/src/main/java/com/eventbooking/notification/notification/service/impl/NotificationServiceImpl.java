package com.eventbooking.notification.notification.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.eventbooking.api.notification.NotificationRequestDTO;
import com.eventbooking.common.constant.EventMessageConstant;
import com.eventbooking.common.exception.BizException;
import com.eventbooking.common.exception.ErrorCode;
import com.eventbooking.common.util.TimeUtils;
import com.eventbooking.framework.consume.service.ConsumeRecordService;
import com.eventbooking.notification.notification.entity.Notification;
import com.eventbooking.notification.notification.mapper.NotificationMapper;
import com.eventbooking.notification.notification.service.NotificationService;
import com.eventbooking.notification.notification.vo.NotificationPageVO;
import com.eventbooking.notification.notification.vo.NotificationVO;
import com.eventbooking.notification.notification.vo.ReadAllVO;
import com.eventbooking.notification.notification.vo.UnreadCountVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 站内通知服务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationServiceImpl extends ServiceImpl<NotificationMapper, Notification>
        implements NotificationService {

    private static final int DEFAULT_LIMIT = 20;
    private static final int MAX_LIMIT = 50;

    private final ConsumeRecordService consumeRecordService;

    @Override
    public NotificationPageVO list(Long userId, String cursor, Integer limit, Boolean unreadOnly) {
        int size = normalizeLimit(limit);
        Long cursorId = null;
        if (StringUtils.hasText(cursor)) {
            try {
                cursorId = Long.valueOf(cursor.trim());
            } catch (NumberFormatException e) {
                throw new BizException(ErrorCode.VALIDATION_ERROR, "cursor 不合法");
            }
        }
        LambdaQueryWrapper<Notification> wrapper = new LambdaQueryWrapper<Notification>()
                .eq(Notification::getUserId, userId);
        if (Boolean.TRUE.equals(unreadOnly)) {
            wrapper.eq(Notification::getReadFlag, false);
        }
        if (cursorId != null) {
            wrapper.lt(Notification::getId, cursorId);
        }
        wrapper.orderByDesc(Notification::getCreateTime).orderByDesc(Notification::getId)
                .last("LIMIT " + (size + 1));
        List<Notification> records = list(wrapper);
        boolean hasMore = records.size() > size;
        List<Notification> pageRecords = hasMore ? records.subList(0, size) : records;
        List<NotificationVO> items = new ArrayList<>(pageRecords.size());
        for (Notification record : pageRecords) {
            items.add(toVO(record));
        }
        NotificationPageVO vo = new NotificationPageVO();
        vo.setItems(items);
        vo.setHasMore(hasMore);
        vo.setNextCursor(hasMore && !items.isEmpty()
                ? String.valueOf(items.get(items.size() - 1).getId()) : null);
        vo.setUnreadCount(countUnread(userId));
        return vo;
    }

    @Override
    public UnreadCountVO unreadCount(Long userId) {
        UnreadCountVO vo = new UnreadCountVO();
        vo.setUnreadCount(countUnread(userId));
        return vo;
    }

    @Override
    public void markRead(Long userId, Long notificationId) {
        Notification notification = getById(notificationId);
        if (notification == null || !notification.getUserId().equals(userId)) {
            throw new BizException(ErrorCode.NOTIFICATION_NOT_FOUND);
        }
        if (Boolean.TRUE.equals(notification.getReadFlag())) {
            return;
        }
        LocalDateTime now = TimeUtils.nowUtc();
        update(null, new LambdaUpdateWrapper<Notification>()
                .eq(Notification::getId, notificationId)
                .eq(Notification::getUserId, userId)
                .eq(Notification::getReadFlag, false)
                .set(Notification::getReadFlag, true)
                .set(Notification::getReadTime, now)
                .set(Notification::getUpdateTime, now));
    }

    @Override
    public ReadAllVO markAllRead(Long userId) {
        LocalDateTime now = TimeUtils.nowUtc();
        int updated = baseMapper.update(null, new LambdaUpdateWrapper<Notification>()
                .eq(Notification::getUserId, userId)
                .eq(Notification::getReadFlag, false)
                .set(Notification::getReadFlag, true)
                .set(Notification::getReadTime, now)
                .set(Notification::getUpdateTime, now));
        ReadAllVO vo = new ReadAllVO();
        vo.setUpdatedCount(updated);
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void consumeNotificationRequest(String messageId, NotificationRequestDTO request) {
        if (request == null || request.getUserId() == null || !StringUtils.hasText(request.getDedupeKey())) {
            throw new IllegalArgumentException("通知请求载荷缺少 userId 或 dedupeKey");
        }
        if (!consumeRecordService.tryConsume(EventMessageConstant.CONSUMER_GROUP_NOTIFICATION, messageId)) {
            log.info("通知请求消息已消费，忽略重复投递 messageId={}", messageId);
            return;
        }
        Map<String, String> variables = request.getVariables() == null ? Map.of() : request.getVariables();
        RenderedNotification rendered = render(request.getTemplateCode(), variables);
        LocalDateTime now = TimeUtils.nowUtc();
        Notification notification = new Notification();
        notification.setUserId(request.getUserId());
        notification.setNotificationType(StringUtils.hasText(request.getNotificationType())
                ? request.getNotificationType() : request.getTemplateCode());
        notification.setTemplateCode(request.getTemplateCode());
        notification.setTitle(rendered.title);
        notification.setContent(rendered.content);
        notification.setTargetType(request.getTargetType());
        notification.setTargetId(request.getTargetId());
        notification.setRoutePath(request.getRoutePath());
        notification.setEventVersion(request.getEventVersion());
        notification.setDedupeKey(request.getDedupeKey());
        notification.setReadFlag(false);
        notification.setCreateTime(now);
        notification.setUpdateTime(now);
        try {
            save(notification);
        } catch (DuplicateKeyException e) {
            log.info("通知按去重键命中已存在记录，忽略 userId={} dedupeKey={}",
                    request.getUserId(), request.getDedupeKey());
        }
    }

    private RenderedNotification render(String templateCode, Map<String, String> variables) {
        String code = templateCode == null ? "" : templateCode;
        String eventTitle = value(variables, "eventTitle");
        String startTimeText = value(variables, "startTimeText");
        String saleStartTimeText = value(variables, "saleStartTimeText");
        String venueName = value(variables, "venueName");
        String organizerName = value(variables, "organizerName");
        String cancelReason = value(variables, "cancelReason");
        String changeSummary = value(variables, "changeSummary");
        return switch (code) {
            case "ON_SALE" -> new RenderedNotification(
                    "《" + eventTitle + "》即将开售",
                    "活动将于 " + saleStartTimeText + " 开售，可提前查看活动详情与票档。");
            case "EVENT_REMIND" -> new RenderedNotification(
                    "《" + eventTitle + "》即将开始",
                    "活动将在 " + startTimeText + " 于" + venueName + "开场，记得提前安排出行。");
            case "EVENT_CHANGE" -> new RenderedNotification(
                    "《" + eventTitle + "》场次信息有调整",
                    "活动信息已更新：" + changeSummary + "，点击查看最新详情。");
            case "EVENT_CANCEL" -> new RenderedNotification(
                    "《" + eventTitle + "》已取消",
                    "主办方已取消本活动" + (cancelReason.isEmpty() ? "" : "（" + cancelReason + "）")
                            + "，点击查看详情。");
            case "ORGANIZER_NEW_EVENT" -> new RenderedNotification(
                    organizerName + " 发布了新活动",
                    "《" + eventTitle + "》现已发布，" + startTimeText + " 在" + venueName + "见。");
            case "STOCK_RETURN" -> new RenderedNotification(
                    "《" + eventTitle + "》有票回流",
                    "你订阅的活动新增可售票，点击查看票档与余票。");
            case "ORDER_PAID" -> new RenderedNotification(
                    "购票成功",
                    "《" + eventTitle + "》订单 " + value(variables, "orderNo") + " 已支付成功，实付 ¥"
                            + value(variables, "amount") + "，电子票正在生成，可在订单详情查看。");
            case "TICKET_ISSUED" -> new RenderedNotification(
                    "电子票已生成",
                    "《" + eventTitle + "》共 " + value(variables, "ticketCount")
                            + " 张电子票已发放，" + startTimeText + " 在" + venueName + "使用，点击查看票券。");
            case "REFUND_SUCCEEDED" -> new RenderedNotification(
                    "退款成功",
                    "《" + eventTitle + "》订单 " + value(variables, "orderNo") + " 退款 ¥"
                            + value(variables, "amount") + " 已原路退回，票券已作废。");
            case "REFUND_FAILED" -> new RenderedNotification(
                    "退款处理中",
                    "《" + eventTitle + "》订单 " + value(variables, "orderNo")
                            + " 的退款暂未成功，平台将尽快人工处理，请留意后续通知。");
            case "ORGANIZER_NEW_BOOKING" -> new RenderedNotification(
                    "新订单通知",
                    "《" + eventTitle + "》新增一笔已支付订单，金额 ¥" + value(variables, "amount")
                            + "，请及时查看订单。");
            default -> new RenderedNotification(
                    value(variables, "title").isEmpty() ? "活动通知" : value(variables, "title"),
                    value(variables, "content"));
        };
    }

    private String value(Map<String, String> variables, String key) {
        String value = variables.get(key);
        return value == null ? "" : value;
    }

    private NotificationVO toVO(Notification record) {
        NotificationVO vo = new NotificationVO();
        vo.setId(record.getId());
        vo.setNotificationType(record.getNotificationType());
        vo.setTemplateCode(record.getTemplateCode());
        vo.setTitle(record.getTitle());
        vo.setContent(record.getContent());
        vo.setTargetType(record.getTargetType());
        vo.setTargetId(record.getTargetId());
        vo.setRoutePath(record.getRoutePath());
        vo.setEventVersion(record.getEventVersion());
        vo.setRead(record.getReadFlag());
        vo.setCreateTime(record.getCreateTime());
        vo.setReadTime(record.getReadTime());
        return vo;
    }

    private int countUnread(Long userId) {
        Long count = baseMapper.selectCount(new LambdaQueryWrapper<Notification>()
                .eq(Notification::getUserId, userId)
                .eq(Notification::getReadFlag, false));
        return count == null ? 0 : count.intValue();
    }

    private int normalizeLimit(Integer limit) {
        if (limit == null) {
            return DEFAULT_LIMIT;
        }
        if (limit < 1 || limit > MAX_LIMIT) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, "limit 需在 1~" + MAX_LIMIT + " 之间");
        }
        return limit;
    }

    private record RenderedNotification(String title, String content) {
    }
}
