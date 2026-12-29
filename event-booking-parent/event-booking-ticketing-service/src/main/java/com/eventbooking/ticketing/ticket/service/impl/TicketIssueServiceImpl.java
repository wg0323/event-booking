package com.eventbooking.ticketing.ticket.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.eventbooking.api.notification.NotificationRequestDTO;
import com.eventbooking.api.order.OrderPaidEventDTO;
import com.eventbooking.api.ticketing.StockReturnedEventDTO;
import com.eventbooking.api.ticketing.TicketIssuedEventDTO;
import com.eventbooking.api.ticketing.TicketRefundRequestDTO;
import com.eventbooking.api.ticketing.TicketRefundResultDTO;
import com.eventbooking.api.ticketing.TicketVoidedEventDTO;
import com.eventbooking.common.constant.EventMessageConstant;
import com.eventbooking.common.exception.BizException;
import com.eventbooking.common.exception.ErrorCode;
import com.eventbooking.common.util.TimeUtils;
import com.eventbooking.framework.consume.service.ConsumeRecordService;
import com.eventbooking.framework.outbox.service.OutboxService;
import com.eventbooking.framework.storage.service.StorageService;
import com.eventbooking.ticketing.config.TicketSigner;
import com.eventbooking.ticketing.reservation.entity.StockReservation;
import com.eventbooking.ticketing.reservation.mapper.StockReservationMapper;
import com.eventbooking.ticketing.sale.entity.EventSaleProjection;
import com.eventbooking.ticketing.sale.mapper.EventSaleProjectionMapper;
import com.eventbooking.ticketing.ticket.entity.Ticket;
import com.eventbooking.ticketing.ticket.entity.TicketType;
import com.eventbooking.ticketing.ticket.mapper.TicketMapper;
import com.eventbooking.ticketing.ticket.mapper.TicketTypeMapper;
import com.eventbooking.ticketing.ticket.service.TicketIssueService;
import com.eventbooking.ticketing.ticket.vo.TicketVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 出票、退款作废与票券查询服务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TicketIssueServiceImpl extends ServiceImpl<TicketMapper, Ticket> implements TicketIssueService {

    private static final String STATUS_VALID = "VALID";
    private static final String STATUS_USED = "USED";
    private static final String STATUS_REFUNDED = "REFUNDED";
    private static final String STATUS_VOID = "VOID";
    private static final String STATUS_CONFIRMED = "CONFIRMED";
    private static final String STATUS_RESERVED = "RESERVED";
    private static final String STATUS_REFUND_RESERVED = "REFUNDED";
    private static final DateTimeFormatter TICKET_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final DateTimeFormatter DISPLAY_FORMATTER = DateTimeFormatter.ofPattern("M月d日 HH:mm");
    private static final ZoneId DISPLAY_ZONE = ZoneId.of("Asia/Shanghai");
    private static final long TICKET_EXPIRE_GRACE_HOURS = 24L;
    private static final long FALLBACK_EXPIRE_DAYS = 365L;

    private final StockReservationMapper stockReservationMapper;
    private final TicketTypeMapper ticketTypeMapper;
    private final EventSaleProjectionMapper eventSaleProjectionMapper;
    private final OutboxService outboxService;
    private final ConsumeRecordService consumeRecordService;
    private final TicketSigner ticketSigner;
    private final StorageService storageService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void issueTickets(String messageId, OrderPaidEventDTO event) {
        if (event == null || event.getOrderId() == null || !StringUtils.hasText(event.getOrderNo())) {
            throw new IllegalArgumentException("订单支付成功事件缺少 orderId 或 orderNo");
        }
        if (!consumeRecordService.tryConsume(EventMessageConstant.CONSUMER_GROUP_TICKETING_ORDER, messageId)) {
            log.info("出票事件已消费，忽略重复投递 messageId={} orderNo={}", messageId, event.getOrderNo());
            return;
        }
        List<StockReservation> reservations = stockReservationMapper.selectList(
                new LambdaQueryWrapper<StockReservation>()
                        .eq(StockReservation::getOrderNo, event.getOrderNo())
                        .orderByAsc(StockReservation::getId));
        if (reservations.isEmpty()) {
            throw new IllegalStateException("订单无库存预占记录，无法出票 orderNo=" + event.getOrderNo());
        }
        EventSaleProjection projection = eventSaleProjectionMapper.selectOne(
                new LambdaQueryWrapper<EventSaleProjection>()
                        .eq(EventSaleProjection::getEventId, event.getEventId()));
        LocalDateTime now = TimeUtils.nowUtc();
        long issuedEpoch = now.toEpochSecond(ZoneOffset.UTC);
        long expireEpoch = resolveTicketExpireEpoch(projection, now);
        List<Long> allTicketIds = new ArrayList<>();
        boolean notified = false;
        for (StockReservation reservation : reservations) {
            if (STATUS_REFUND_RESERVED.equals(reservation.getReservationStatus())) {
                throw new BizException(ErrorCode.CONFLICT, "预占已退款，无法出票");
            }
            if ("RELEASED".equals(reservation.getReservationStatus())) {
                boolean reReserved = reReserveForLatePayment(reservation, now);
                if (!reReserved) {
                    throw new BizException(ErrorCode.CONFLICT, "库存预占已释放且补预留失败，无法出票");
                }
                reservation = stockReservationMapper.selectById(reservation.getId());
            }
            if (STATUS_RESERVED.equals(reservation.getReservationStatus())) {
                int updated = stockReservationMapper.update(null, new LambdaUpdateWrapper<StockReservation>()
                        .eq(StockReservation::getId, reservation.getId())
                        .eq(StockReservation::getReservationStatus, STATUS_RESERVED)
                        .set(StockReservation::getReservationStatus, STATUS_CONFIRMED)
                        .set(StockReservation::getConfirmedTime, now)
                        .set(StockReservation::getUpdateTime, now));
                if (updated == 0) {
                    throw new BizException(ErrorCode.CONFLICT, "库存预占状态已变化，无法出票");
                }
                int stockUpdated = ticketTypeMapper.update(null, new UpdateWrapper<TicketType>()
                        .eq("id", reservation.getTicketTypeId())
                        .apply("locked_stock >= {0}", reservation.getQuantity())
                        .setSql("locked_stock = locked_stock - " + reservation.getQuantity()
                                + ", sold_stock = sold_stock + " + reservation.getQuantity()
                                + ", version = version + 1")
                        .set("update_time", now));
                if (stockUpdated == 0) {
                    throw new BizException(ErrorCode.CONFLICT, "票档锁定库存异常，无法确认出票");
                }
            } else if (!STATUS_CONFIRMED.equals(reservation.getReservationStatus())) {
                throw new BizException(ErrorCode.CONFLICT, "预占状态不支持出票");
            }
            List<Ticket> existingTickets = baseMapper.selectList(new LambdaQueryWrapper<Ticket>()
                    .eq(Ticket::getOrderId, event.getOrderId())
                    .eq(Ticket::getOrderItemId, reservation.getOrderItemId())
                    .orderByAsc(Ticket::getTicketSeq));
            List<Long> ticketIds = new ArrayList<>();
            if (!existingTickets.isEmpty()) {
                for (Ticket ticket : existingTickets) {
                    ticketIds.add(ticket.getId());
                }
            } else {
                String datePart = LocalDate.now(ZoneId.of("UTC")).format(TICKET_DATE);
                int quantity = reservation.getQuantity() == null ? 0 : reservation.getQuantity();
                for (int seq = 1; seq <= quantity; seq++) {
                    Ticket ticket = new Ticket();
                    ticket.setId(IdWorker.getId());
                    ticket.setOrderId(event.getOrderId());
                    ticket.setOrderNo(event.getOrderNo());
                    ticket.setOrderItemId(reservation.getOrderItemId());
                    ticket.setTicketSeq(seq);
                    ticket.setEventId(event.getEventId());
                    ticket.setTicketTypeId(reservation.getTicketTypeId());
                    ticket.setUserId(event.getUserId());
                    ticket.setTicketStatus(STATUS_VALID);
                    ticket.setIssuedTime(now);
                    ticket.setCreateTime(now);
                    ticket.setUpdateTime(now);
                    String ticketNo = ticketSigner.buildTicketNo(event.getOrderNo(), reservation.getOrderItemId(), seq, datePart);
                    ticket.setTicketNo(ticketNo);
                    ticket.setTicketCode(ticketSigner.signTicketCode(ticket.getId(), ticketNo,
                            event.getEventId(), issuedEpoch, expireEpoch));
                    save(ticket);
                    ticketIds.add(ticket.getId());
                }
            }
            allTicketIds.addAll(ticketIds);
            TicketIssuedEventDTO issued = new TicketIssuedEventDTO();
            issued.setOrderId(event.getOrderId());
            issued.setOrderNo(event.getOrderNo());
            issued.setEventId(event.getEventId());
            issued.setUserId(event.getUserId());
            issued.setTicketTypeId(reservation.getTicketTypeId());
            issued.setQuantity(reservation.getQuantity());
            issued.setTicketIds(ticketIds);
            issued.setIssuedTime(now);
            outboxService.append("TICKET", issued.getOrderNo(),
                    EventMessageConstant.EVENT_TICKETING_TICKET_ISSUED, issued);
            if (!notified) {
                appendTicketIssuedNotification(event, projection, allTicketIds.size(), now);
                notified = true;
            }
        }
        log.info("出票完成 orderNo={} ticketCount={}", event.getOrderNo(), allTicketIds.size());
    }

    /**
     * 晚到支付补票：预占已被关单事件释放后，如票档仍有可售库存则重新占用并确认，
     * 防止 order.closed 与 order.paid 事件乱序导致已支付订单无法出票。
     */
    private boolean reReserveForLatePayment(StockReservation reservation, LocalDateTime now) {
        int quantity = reservation.getQuantity() == null ? 0 : reservation.getQuantity();
        TicketType ticketType = ticketTypeMapper.selectById(reservation.getTicketTypeId());
        if (ticketType == null || !"ACTIVE".equals(ticketType.getTicketTypeStatus())) {
            return false;
        }
        int stockUpdated = ticketTypeMapper.update(null, new UpdateWrapper<TicketType>()
                .eq("id", reservation.getTicketTypeId())
                .eq("ticket_type_status", "ACTIVE")
                .apply("total_stock - sold_stock - locked_stock >= {0}", quantity)
                .setSql("sold_stock = sold_stock + " + quantity + ", version = version + 1")
                .set("update_time", now));
        if (stockUpdated == 0) {
            return false;
        }
        int updated = stockReservationMapper.update(null, new LambdaUpdateWrapper<StockReservation>()
                .eq(StockReservation::getId, reservation.getId())
                .eq(StockReservation::getReservationStatus, "RELEASED")
                .set(StockReservation::getReservationStatus, STATUS_CONFIRMED)
                .set(StockReservation::getConfirmedTime, now)
                .set(StockReservation::getReleasedTime, null)
                .set(StockReservation::getUpdateTime, now));
        if (updated == 0) {
            // 状态被并发修改，回补已扣减的 sold_stock，保持账务一致
            ticketTypeMapper.update(null, new UpdateWrapper<TicketType>()
                    .eq("id", reservation.getTicketTypeId())
                    .apply("sold_stock >= {0}", quantity)
                    .setSql("sold_stock = sold_stock - " + quantity + ", version = version + 1")
                    .set("update_time", now));
            return false;
        }
        log.warn("晚到支付出票检测到已释放预占，已重新占用库存 reservationNo={} quantity={}",
                reservation.getReservationNo(), quantity);
        return true;
    }

    private void appendTicketIssuedNotification(OrderPaidEventDTO event, EventSaleProjection projection,
                                                int ticketCount, LocalDateTime now) {
        NotificationRequestDTO request = new NotificationRequestDTO();
        request.setUserId(event.getUserId());
        request.setNotificationType("TICKET_ISSUED");
        request.setTemplateCode("TICKET_ISSUED");
        request.setTargetType("ORDER");
        request.setTargetId(event.getOrderId());
        request.setRoutePath("/orders/" + event.getOrderId());
        Map<String, String> variables = new LinkedHashMap<>();
        variables.put("eventTitle", projection == null ? "" : nullToEmpty(projection.getTitle()));
        variables.put("venueName", projection == null ? "" : nullToEmpty(projection.getVenueName()));
        variables.put("startTimeText", projection == null ? "" : formatStartTime(projection.getStartTime()));
        variables.put("orderNo", event.getOrderNo());
        variables.put("ticketCount", String.valueOf(ticketCount));
        request.setVariables(variables);
        request.setDedupeKey("TICKET_ISSUED:" + event.getOrderId());
        outboxService.append("NOTIFICATION", String.valueOf(event.getUserId()),
                EventMessageConstant.EVENT_NOTIFICATION_REQUEST, request);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public TicketRefundResultDTO voidAndReturnStock(TicketRefundRequestDTO request) {
        if (request == null || request.getOrderId() == null || !StringUtils.hasText(request.getRefundNo())) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, "退款作废请求缺少 orderId 或 refundNo");
        }
        List<StockReservation> reservations = stockReservationMapper.selectList(
                new LambdaQueryWrapper<StockReservation>()
                        .eq(StockReservation::getOrderId, request.getOrderId())
                        .orderByAsc(StockReservation::getId));
        if (reservations.isEmpty()) {
            throw new BizException(ErrorCode.TICKETING_RESERVATION_NOT_FOUND, "订单无预占记录，无法退款作废");
        }
        boolean allRefunded = reservations.stream()
                .allMatch(item -> STATUS_REFUND_RESERVED.equals(item.getReservationStatus()));
        if (allRefunded) {
            return buildRefundResult(reservations, true);
        }
        EventSaleProjection projection = eventSaleProjectionMapper.selectOne(
                new LambdaQueryWrapper<EventSaleProjection>()
                        .eq(EventSaleProjection::getEventId, reservations.get(0).getEventId()));
        LocalDateTime now = TimeUtils.nowUtc();
        boolean anyStockReturned = false;
        for (StockReservation reservation : reservations) {
            if (STATUS_REFUND_RESERVED.equals(reservation.getReservationStatus())) {
                anyStockReturned = anyStockReturned || isReturnedFlag(reservation);
                continue;
            }
            if (!STATUS_CONFIRMED.equals(reservation.getReservationStatus())) {
                throw new BizException(ErrorCode.CONFLICT, "仅已确认出票的预占支持退款作废");
            }
            TicketType ticketType = ticketTypeMapper.selectById(reservation.getTicketTypeId());
            boolean returnable = isReturnable(projection, ticketType, now);
            int updated = stockReservationMapper.update(null, new LambdaUpdateWrapper<StockReservation>()
                    .eq(StockReservation::getId, reservation.getId())
                    .eq(StockReservation::getReservationStatus, STATUS_CONFIRMED)
                    .set(StockReservation::getReservationStatus, STATUS_REFUND_RESERVED)
                    .set(StockReservation::getRefundNo, request.getRefundNo())
                    .set(StockReservation::getIsStockReturned, returnable ? 1 : 0)
                    .set(StockReservation::getRefundedTime, now)
                    .set(StockReservation::getUpdateTime, now));
            if (updated == 0) {
                StockReservation latest = stockReservationMapper.selectById(reservation.getId());
                if (latest != null && STATUS_REFUND_RESERVED.equals(latest.getReservationStatus())) {
                    anyStockReturned = anyStockReturned || isReturnedFlag(latest);
                    continue;
                }
                throw new BizException(ErrorCode.CONFLICT, "预占状态已变化，无法退款作废");
            }
            int stockUpdated = ticketTypeMapper.update(null, new UpdateWrapper<TicketType>()
                    .eq("id", reservation.getTicketTypeId())
                    .apply("sold_stock >= {0}", reservation.getQuantity())
                    .setSql("sold_stock = sold_stock - " + reservation.getQuantity() + ", version = version + 1")
                    .set("update_time", now));
            if (stockUpdated == 0) {
                log.error("退款作废扣减 sold_stock 失败 ticketTypeId={} quantity={}",
                        reservation.getTicketTypeId(), reservation.getQuantity());
                throw new BizException(ErrorCode.CONFLICT, "票档已售库存异常，无法退款作废");
            }
            List<Ticket> tickets = baseMapper.selectList(new LambdaQueryWrapper<Ticket>()
                    .eq(Ticket::getOrderId, request.getOrderId())
                    .eq(Ticket::getOrderItemId, reservation.getOrderItemId()));
            List<Long> ticketIds = new ArrayList<>();
            for (Ticket ticket : tickets) {
                ticketIds.add(ticket.getId());
            }
            if (!ticketIds.isEmpty()) {
                baseMapper.update(null, new LambdaUpdateWrapper<Ticket>()
                        .in(Ticket::getId, ticketIds)
                        .in(Ticket::getTicketStatus, List.of(STATUS_VALID, STATUS_USED))
                        .set(Ticket::getTicketStatus, STATUS_REFUNDED)
                        .set(Ticket::getUpdateTime, now));
            }
            TicketVoidedEventDTO voided = new TicketVoidedEventDTO();
            voided.setOrderId(request.getOrderId());
            voided.setOrderNo(reservation.getOrderNo());
            voided.setEventId(reservation.getEventId());
            voided.setUserId(reservation.getUserId());
            voided.setRefundNo(request.getRefundNo());
            voided.setTicketIds(ticketIds);
            voided.setVoidedTime(now);
            outboxService.append("TICKET", reservation.getOrderNo(),
                    EventMessageConstant.EVENT_TICKETING_TICKET_VOIDED, voided);
            if (returnable) {
                anyStockReturned = true;
                StockReturnedEventDTO returned = new StockReturnedEventDTO();
                returned.setEventId(reservation.getEventId());
                returned.setTicketTypeId(reservation.getTicketTypeId());
                returned.setQuantity(reservation.getQuantity());
                returned.setRefundNo(request.getRefundNo());
                returned.setEventTitle(projection == null ? null : projection.getTitle());
                returned.setVenueName(projection == null ? null : projection.getVenueName());
                returned.setStartTime(projection == null ? null : projection.getStartTime());
                returned.setReturnedTime(now);
                outboxService.append("TICKET", reservation.getOrderNo(),
                        EventMessageConstant.EVENT_TICKETING_STOCK_RETURNED, returned);
            }
        }
        List<StockReservation> latest = stockReservationMapper.selectList(
                new LambdaQueryWrapper<StockReservation>()
                        .eq(StockReservation::getOrderId, request.getOrderId())
                        .orderByAsc(StockReservation::getId));
        TicketRefundResultDTO result = buildRefundResult(latest, true);
        result.setIsStockReturned(anyStockReturned);
        return result;
    }

    @Override
    public TicketRefundResultDTO getRefundResult(Long orderId) {
        List<StockReservation> reservations = stockReservationMapper.selectList(
                new LambdaQueryWrapper<StockReservation>()
                        .eq(StockReservation::getOrderId, orderId)
                        .orderByAsc(StockReservation::getId));
        boolean allRefunded = !reservations.isEmpty() && reservations.stream()
                .allMatch(item -> STATUS_REFUND_RESERVED.equals(item.getReservationStatus()));
        return buildRefundResult(reservations, allRefunded);
    }

    private TicketRefundResultDTO buildRefundResult(List<StockReservation> reservations, boolean processed) {
        TicketRefundResultDTO result = new TicketRefundResultDTO();
        result.setProcessed(processed);
        if (reservations == null || reservations.isEmpty()) {
            result.setIsStockReturned(false);
            return result;
        }
        StockReservation first = reservations.get(0);
        result.setOrderId(first.getOrderId());
        result.setRefundNo(first.getRefundNo());
        LocalDateTime refundedTime = null;
        boolean anyReturned = false;
        for (StockReservation reservation : reservations) {
            anyReturned = anyReturned || isReturnedFlag(reservation);
            if (reservation.getRefundedTime() != null
                    && (refundedTime == null || reservation.getRefundedTime().isAfter(refundedTime))) {
                refundedTime = reservation.getRefundedTime();
            }
        }
        result.setRefundedTime(refundedTime);
        result.setIsStockReturned(anyReturned);
        return result;
    }

    private boolean isReturnedFlag(StockReservation reservation) {
        return reservation.getIsStockReturned() != null && reservation.getIsStockReturned() == 1;
    }

    private boolean isReturnable(EventSaleProjection projection, TicketType ticketType, LocalDateTime now) {
        if (ticketType == null || !"ACTIVE".equals(ticketType.getTicketTypeStatus())) {
            return false;
        }
        if (ticketType.getSaleStartTime() != null && now.isBefore(ticketType.getSaleStartTime())) {
            return false;
        }
        if (ticketType.getSaleEndTime() != null && now.isAfter(ticketType.getSaleEndTime())) {
            return false;
        }
        if (projection != null) {
            if (!"PUBLISHED".equals(projection.getEventStatus())) {
                return false;
            }
            if (projection.getSaleStartTime() != null && now.isBefore(projection.getSaleStartTime())) {
                return false;
            }
            if (projection.getSaleEndTime() != null && now.isAfter(projection.getSaleEndTime())) {
                return false;
            }
        }
        return true;
    }

    private long resolveTicketExpireEpoch(EventSaleProjection projection, LocalDateTime now) {
        if (projection != null && projection.getEndTime() != null) {
            return projection.getEndTime().plusHours(TICKET_EXPIRE_GRACE_HOURS)
                    .toEpochSecond(ZoneOffset.UTC);
        }
        return now.plusDays(FALLBACK_EXPIRE_DAYS).toEpochSecond(ZoneOffset.UTC);
    }

    @Override
    public List<TicketVO> listMyTickets(Long userId, String status, String cursor, Integer limit) {
        int size = normalizeLimit(limit);
        LambdaQueryWrapper<Ticket> wrapper = new LambdaQueryWrapper<Ticket>()
                .eq(Ticket::getUserId, userId);
        if (StringUtils.hasText(status)) {
            String normalized = status.trim().toUpperCase();
            if (!Set.of(STATUS_VALID, STATUS_USED, STATUS_REFUNDED, STATUS_VOID).contains(normalized)) {
                throw new BizException(ErrorCode.VALIDATION_ERROR, "status 仅支持 VALID/USED/REFUNDED/VOID");
            }
            wrapper.eq(Ticket::getTicketStatus, normalized);
        }
        if (StringUtils.hasText(cursor)) {
            try {
                wrapper.lt(Ticket::getId, Long.valueOf(cursor.trim()));
            } catch (NumberFormatException e) {
                throw new BizException(ErrorCode.VALIDATION_ERROR, "cursor 不合法");
            }
        }
        wrapper.orderByDesc(Ticket::getId).last("LIMIT " + size);
        List<Ticket> tickets = list(wrapper);
        return toVOs(tickets);
    }

    @Override
    public TicketVO getMyTicket(Long userId, Long ticketId) {
        Ticket ticket = getById(ticketId);
        if (ticket == null || !userId.equals(ticket.getUserId())) {
            throw new BizException(ErrorCode.TICKETING_TICKET_NOT_FOUND);
        }
        List<TicketVO> list = toVOs(List.of(ticket));
        return list.isEmpty() ? null : list.get(0);
    }

    @Override
    public List<TicketVO> listByOrder(Long userId, Long orderId) {
        List<Ticket> tickets = list(new LambdaQueryWrapper<Ticket>()
                .eq(Ticket::getOrderId, orderId)
                .eq(Ticket::getUserId, userId)
                .orderByAsc(Ticket::getTicketTypeId)
                .orderByAsc(Ticket::getTicketSeq));
        return toVOs(tickets);
    }

    private List<TicketVO> toVOs(List<Ticket> tickets) {
        if (tickets == null || tickets.isEmpty()) {
            return new ArrayList<>();
        }
        Set<Long> ticketTypeIds = new LinkedHashSet<>();
        Set<Long> eventIds = new LinkedHashSet<>();
        for (Ticket ticket : tickets) {
            ticketTypeIds.add(ticket.getTicketTypeId());
            eventIds.add(ticket.getEventId());
        }
        Map<Long, TicketType> ticketTypeMap = new LinkedHashMap<>();
        if (!ticketTypeIds.isEmpty()) {
            for (TicketType ticketType : ticketTypeMapper.selectBatchIds(ticketTypeIds)) {
                ticketTypeMap.put(ticketType.getId(), ticketType);
            }
        }
        Map<Long, EventSaleProjection> projectionMap = new LinkedHashMap<>();
        if (!eventIds.isEmpty()) {
            for (EventSaleProjection projection : eventSaleProjectionMapper.selectList(
                    new LambdaQueryWrapper<EventSaleProjection>().in(EventSaleProjection::getEventId, eventIds))) {
                projectionMap.put(projection.getEventId(), projection);
            }
        }
        List<TicketVO> result = new ArrayList<>(tickets.size());
        for (Ticket ticket : tickets) {
            TicketVO vo = new TicketVO();
            vo.setId(ticket.getId());
            vo.setTicketNo(ticket.getTicketNo());
            vo.setTicketCode(ticket.getTicketCode());
            vo.setOrderId(ticket.getOrderId());
            vo.setOrderNo(ticket.getOrderNo());
            vo.setEventId(ticket.getEventId());
            vo.setTicketTypeId(ticket.getTicketTypeId());
            TicketType ticketType = ticketTypeMap.get(ticket.getTicketTypeId());
            vo.setTicketTypeName(ticketType == null ? null : ticketType.getName());
            vo.setTicketStatus(ticket.getTicketStatus());
            EventSaleProjection projection = projectionMap.get(ticket.getEventId());
            if (projection != null) {
                vo.setEventTitle(projection.getTitle());
                vo.setVenueName(projection.getVenueName());
                vo.setStartTime(projection.getStartTime());
                vo.setEndTime(projection.getEndTime());
                if (StringUtils.hasText(projection.getCoverObjectKey())) {
                    vo.setCoverUrl(storageService.presignedGetUrl(projection.getCoverObjectKey()));
                }
            }
            vo.setAttendeeName(ticket.getAttendeeName());
            vo.setIssuedTime(ticket.getIssuedTime());
            vo.setUsedTime(ticket.getUsedTime());
            result.add(vo);
        }
        return result;
    }

    private int normalizeLimit(Integer limit) {
        if (limit == null) {
            return 20;
        }
        if (limit < 1 || limit > 50) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, "limit 需在 1~50 之间");
        }
        return limit;
    }

    private String formatStartTime(LocalDateTime startTime) {
        if (startTime == null) {
            return "";
        }
        return startTime.atZone(ZoneOffset.UTC).withZoneSameInstant(DISPLAY_ZONE).format(DISPLAY_FORMATTER);
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
