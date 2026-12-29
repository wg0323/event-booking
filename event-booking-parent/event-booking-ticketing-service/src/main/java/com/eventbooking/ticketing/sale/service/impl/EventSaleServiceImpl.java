package com.eventbooking.ticketing.sale.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.eventbooking.api.catalog.CatalogEventDTO;
import com.eventbooking.api.notification.NotificationRequestDTO;
import com.eventbooking.api.ticketing.StopSaleRequestDTO;
import com.eventbooking.api.ticketing.StopSaleResultDTO;
import com.eventbooking.common.constant.EventMessageConstant;
import com.eventbooking.common.exception.BizException;
import com.eventbooking.common.exception.ErrorCode;
import com.eventbooking.common.util.TimeUtils;
import com.eventbooking.framework.consume.service.ConsumeRecordService;
import com.eventbooking.framework.outbox.service.OutboxService;
import com.eventbooking.ticketing.sale.entity.EventSaleProjection;
import com.eventbooking.ticketing.sale.mapper.EventSaleProjectionMapper;
import com.eventbooking.ticketing.sale.service.EventSaleService;
import com.eventbooking.ticketing.ticket.entity.Ticket;
import com.eventbooking.ticketing.ticket.entity.TicketType;
import com.eventbooking.ticketing.ticket.mapper.TicketMapper;
import com.eventbooking.ticketing.ticket.mapper.TicketTypeMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 活动售卖投影与停售服务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EventSaleServiceImpl extends ServiceImpl<EventSaleProjectionMapper, EventSaleProjection>
        implements EventSaleService {

    private static final String STATUS_CANCELLED = "CANCELLED";
    private static final DateTimeFormatter DISPLAY_FORMATTER = DateTimeFormatter.ofPattern("M月d日 HH:mm");
    private static final ZoneId DISPLAY_ZONE = ZoneId.of("Asia/Shanghai");

    private final TicketTypeMapper ticketTypeMapper;
    private final TicketMapper ticketMapper;
    private final OutboxService outboxService;
    private final ConsumeRecordService consumeRecordService;

    @Override
    public EventSaleProjection findByEventId(Long eventId) {
        return getOne(new LambdaQueryWrapper<EventSaleProjection>()
                .eq(EventSaleProjection::getEventId, eventId), false);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void handleCatalogEvent(String messageId, String eventType, CatalogEventDTO event) {
        if (event == null || event.getEventId() == null) {
            log.warn("活动事件载荷缺少 eventId eventType={} messageId={}", eventType, messageId);
            return;
        }
        if (!consumeRecordService.tryConsume(EventMessageConstant.CONSUMER_GROUP_TICKETING_CATALOG, messageId)) {
            log.info("票务服务活动事件已消费，忽略重复投递 messageId={} eventType={}", messageId, eventType);
            return;
        }
        int version = event.getEventVersion() == null ? 0 : event.getEventVersion();
        EventSaleProjection projection = findByEventId(event.getEventId());
        if (projection != null && version > 0 && version < valueOrZero(projection.getEventVersion())) {
            log.info("票务服务忽略旧版本活动事件 eventId={} eventType={} version={} currentVersion={}",
                    event.getEventId(), eventType, version, projection.getEventVersion());
            return;
        }
        LocalDateTime now = TimeUtils.nowUtc();
        if (projection == null) {
            projection = new EventSaleProjection();
            projection.setId(event.getEventId());
            projection.setEventId(event.getEventId());
            projection.setCreateTime(now);
        }
        projection.setEventStatus(event.getEventStatus());
        projection.setEventVersion(version);
        projection.setSaleMode("HOT_QUEUE".equals(event.getSaleMode()) ? "HOT_QUEUE" : "NORMAL");
        projection.setTitle(event.getTitle());
        projection.setCoverObjectKey(event.getCoverObjectKey());
        projection.setVenueName(event.getVenueName());
        projection.setStartTime(event.getStartTime());
        projection.setEndTime(event.getEndTime());
        projection.setSaleStartTime(event.getSaleStartTime());
        projection.setSaleEndTime(event.getSaleEndTime());
        projection.setUpdateTime(now);
        if (projection.getSaleMode() == null) {
            projection.setSaleMode("NORMAL");
        }
        if (getById(projection.getId()) == null) {
            save(projection);
        } else {
            updateById(projection);
        }
        if (EventMessageConstant.EVENT_CATALOG_CANCELLED.equals(eventType)) {
            ticketTypeMapper.update(null, new LambdaUpdateWrapper<TicketType>()
                    .eq(TicketType::getEventId, event.getEventId())
                    .eq(TicketType::getTicketTypeStatus, "ACTIVE")
                    .set(TicketType::getTicketTypeStatus, "INACTIVE")
                    .set(TicketType::getUpdateTime, now));
        }
        if (EventMessageConstant.EVENT_CATALOG_CHANGED.equals(eventType)
                || EventMessageConstant.EVENT_CATALOG_CANCELLED.equals(eventType)) {
            notifyTicketHolders(event, eventType, version, projection);
        }
    }

    private void notifyTicketHolders(CatalogEventDTO event, String eventType, int version,
                                     EventSaleProjection projection) {
        List<Ticket> tickets = ticketMapper.selectList(new LambdaQueryWrapper<Ticket>()
                .eq(Ticket::getEventId, event.getEventId())
                .in(Ticket::getTicketStatus, List.of("VALID", "USED")));
        if (tickets.isEmpty()) {
            return;
        }
        Set<Long> userIds = new LinkedHashSet<>();
        for (Ticket ticket : tickets) {
            userIds.add(ticket.getUserId());
        }
        boolean changed = EventMessageConstant.EVENT_CATALOG_CHANGED.equals(eventType);
        String templateCode = changed ? "EVENT_CHANGE" : "EVENT_CANCEL";
        String startTimeText = event.getStartTime() == null ? ""
                : event.getStartTime().atZone(ZoneId.of("UTC")).withZoneSameInstant(DISPLAY_ZONE)
                .format(DISPLAY_FORMATTER);
        for (Long userId : userIds) {
            NotificationRequestDTO request = new NotificationRequestDTO();
            request.setUserId(userId);
            request.setNotificationType(templateCode);
            request.setTemplateCode(templateCode);
            request.setTargetType("EVENT");
            request.setTargetId(event.getEventId());
            request.setRoutePath("/events/" + event.getEventId());
            request.setEventVersion(version);
            request.setDedupeKey((changed ? "EVENT_CHANGED:" : "EVENT_CANCELLED:")
                    + event.getEventId() + ":" + version + ":" + userId);
            java.util.Map<String, String> variables = new java.util.LinkedHashMap<>();
            variables.put("eventTitle", nullToEmpty(event.getTitle()));
            variables.put("venueName", nullToEmpty(event.getVenueName()));
            variables.put("startTimeText", startTimeText);
            variables.put("saleStartTimeText", "");
            variables.put("organizerName", nullToEmpty(event.getOrganizerName()));
            variables.put("cancelReason", nullToEmpty(event.getCancelReason()));
            variables.put("changeSummary", "时间调整为 " + startTimeText + "，地点：" + nullToEmpty(event.getVenueName()));
            request.setVariables(variables);
            outboxService.append("NOTIFICATION", String.valueOf(userId),
                    EventMessageConstant.EVENT_NOTIFICATION_REQUEST, request);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public StopSaleResultDTO stopSale(StopSaleRequestDTO request) {
        if (request == null || request.getEventId() == null) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, "活动 ID 不能为空");
        }
        int version = request.getEventVersion() == null ? 0 : request.getEventVersion();
        LocalDateTime now = TimeUtils.nowUtc();
        EventSaleProjection projection = findByEventId(request.getEventId());
        if (projection == null) {
            projection = new EventSaleProjection();
            projection.setId(request.getEventId());
            projection.setEventId(request.getEventId());
            projection.setSaleMode("NORMAL");
            projection.setCreateTime(now);
        }
        if (projection.getEventVersion() != null && version > 0
                && projection.getEventVersion() > version) {
            return buildStopSaleResult(request.getEventId(), projection.getEventVersion());
        }
        projection.setEventStatus(STATUS_CANCELLED);
        if (version > 0) {
            projection.setEventVersion(version);
        }
        projection.setUpdateTime(now);
        if (getById(projection.getId()) == null) {
            save(projection);
        } else {
            updateById(projection);
        }
        ticketTypeMapper.update(null, new LambdaUpdateWrapper<TicketType>()
                .eq(TicketType::getEventId, request.getEventId())
                .eq(TicketType::getTicketTypeStatus, "ACTIVE")
                .set(TicketType::getTicketTypeStatus, "INACTIVE")
                .set(TicketType::getUpdateTime, now));
        return buildStopSaleResult(request.getEventId(), version);
    }

    private StopSaleResultDTO buildStopSaleResult(Long eventId, Integer version) {
        StopSaleResultDTO result = new StopSaleResultDTO();
        result.setEventId(eventId);
        result.setEventVersion(version);
        result.setStopped(true);
        return result;
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private int valueOrZero(Integer value) {
        return value == null ? 0 : value;
    }
}
