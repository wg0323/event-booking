package com.eventbooking.ticketing.reservation.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.eventbooking.api.order.OrderClosedEventDTO;
import com.eventbooking.api.ticketing.ReservationItemDTO;
import com.eventbooking.api.ticketing.ReservationOrderDTO;
import com.eventbooking.api.ticketing.ReserveItemDTO;
import com.eventbooking.api.ticketing.ReserveRequestDTO;
import com.eventbooking.api.ticketing.ReserveResultDTO;
import com.eventbooking.api.ticketing.ReservedItemDTO;
import com.eventbooking.common.constant.EventMessageConstant;
import com.eventbooking.common.exception.BizException;
import com.eventbooking.common.exception.ErrorCode;
import com.eventbooking.common.util.TimeUtils;
import com.eventbooking.framework.consume.service.ConsumeRecordService;
import com.eventbooking.ticketing.reservation.entity.StockReservation;
import com.eventbooking.ticketing.reservation.mapper.StockReservationMapper;
import com.eventbooking.ticketing.reservation.service.StockReservationService;
import com.eventbooking.ticketing.sale.entity.EventSaleProjection;
import com.eventbooking.ticketing.sale.mapper.EventSaleProjectionMapper;
import com.eventbooking.ticketing.ticket.entity.TicketType;
import com.eventbooking.ticketing.ticket.mapper.TicketTypeMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 库存预占服务实现：条件更新防超卖，预占表承载 Try/Confirm/Cancel 语义。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StockReservationServiceImpl extends ServiceImpl<StockReservationMapper, StockReservation>
        implements StockReservationService {

    private static final String STATUS_RESERVED = "RESERVED";
    private static final String STATUS_CONFIRMED = "CONFIRMED";
    private static final String STATUS_RELEASED = "RELEASED";
    private static final String STATUS_REFUNDED = "REFUNDED";

    private final TicketTypeMapper ticketTypeMapper;
    private final EventSaleProjectionMapper eventSaleProjectionMapper;
    private final ConsumeRecordService consumeRecordService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ReserveResultDTO tryReserve(ReserveRequestDTO request) {
        return reserve(request, false);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ReserveResultDTO supplementReserve(ReserveRequestDTO request) {
        return reserve(request, true);
    }

    private ReserveResultDTO reserve(ReserveRequestDTO request, boolean supplement) {
        validateRequest(request);
        LocalDateTime now = TimeUtils.nowUtc();
        validateEventSale(request.getEventId(), now);
        String currency = null;
        BigDecimal totalAmount = BigDecimal.ZERO;
        List<ReservedItemDTO> reservedItems = new ArrayList<>();
        Set<Long> seenTicketTypes = new HashSet<>();
        for (ReserveItemDTO item : request.getItems()) {
            if (item == null || item.getTicketTypeId() == null || item.getQuantity() == null) {
                throw new BizException(ErrorCode.VALIDATION_ERROR, "票档与数量不能为空");
            }
            if (!seenTicketTypes.add(item.getTicketTypeId())) {
                throw new BizException(ErrorCode.VALIDATION_ERROR, "同一订单不能重复包含相同票档");
            }
            int quantity = item.getQuantity();
            if (quantity <= 0) {
                throw new BizException(ErrorCode.VALIDATION_ERROR, "购买数量必须大于 0");
            }
            TicketType ticketType = ticketTypeMapper.selectById(item.getTicketTypeId());
            if (ticketType == null || !request.getEventId().equals(ticketType.getEventId())) {
                throw new BizException(ErrorCode.TICKET_TYPE_NOT_FOUND);
            }
            validateTicketTypeSale(ticketType, quantity, now);
            if (currency == null) {
                currency = ticketType.getCurrency();
            } else if (!currency.equals(ticketType.getCurrency())) {
                throw new BizException(ErrorCode.VALIDATION_ERROR, "同一订单票档币种必须一致");
            }
            StockReservation existing = findByOrderAndTicketType(request.getOrderNo(), ticketType.getId());
            StockReservation reservation;
            if (existing != null) {
                if (!quantityEqualTo(existing, quantity)) {
                    throw new BizException(ErrorCode.VALIDATION_ERROR, "同一订单票档购买数量不可变更");
                }
                if (STATUS_CONFIRMED.equals(existing.getReservationStatus())) {
                    reservation = existing;
                } else if (STATUS_RESERVED.equals(existing.getReservationStatus())) {
                    if (supplement && request.getExpireTime() != null
                            && (existing.getExpireTime() == null || request.getExpireTime().isAfter(existing.getExpireTime()))) {
                        existing.setExpireTime(request.getExpireTime());
                        existing.setUpdateTime(now);
                        updateById(existing);
                    }
                    reservation = existing;
                } else if (STATUS_RELEASED.equals(existing.getReservationStatus())) {
                    incrementLockedStock(ticketType.getId(), quantity, now);
                    int updated = baseMapper.update(null, new LambdaUpdateWrapper<StockReservation>()
                            .eq(StockReservation::getId, existing.getId())
                            .eq(StockReservation::getReservationStatus, STATUS_RELEASED)
                            .set(StockReservation::getReservationStatus, STATUS_RESERVED)
                            .set(StockReservation::getExpireTime, request.getExpireTime())
                            .set(StockReservation::getReleasedTime, null)
                            .set(StockReservation::getUpdateTime, now));
                    if (updated == 0) {
                        throw new BizException(ErrorCode.TICKETING_STOCK_UNAVAILABLE);
                    }
                    reservation = getById(existing.getId());
                } else {
                    throw new BizException(ErrorCode.TICKETING_TICKET_TYPE_UNAVAILABLE, "该订单票档已退款，不可重复购买");
                }
            } else {
                incrementLockedStock(ticketType.getId(), quantity, now);
                reservation = new StockReservation();
                reservation.setReservationNo("RSV" + IdWorker.getIdStr());
                reservation.setOrderNo(request.getOrderNo());
                reservation.setOrderId(request.getOrderId());
                reservation.setOrderItemId(item.getOrderItemId());
                reservation.setEventId(request.getEventId());
                reservation.setTicketTypeId(ticketType.getId());
                reservation.setUserId(request.getUserId());
                reservation.setQuantity(quantity);
                reservation.setReservationStatus(STATUS_RESERVED);
                reservation.setIsStockReturned(0);
                reservation.setExpireTime(request.getExpireTime());
                reservation.setCreateTime(now);
                reservation.setUpdateTime(now);
                save(reservation);
            }
            BigDecimal unitAmount = ticketType.getPriceAmount().setScale(2, RoundingMode.HALF_UP);
            BigDecimal subtotal = unitAmount.multiply(BigDecimal.valueOf(quantity)).setScale(2, RoundingMode.HALF_UP);
            totalAmount = totalAmount.add(subtotal);
            ReservedItemDTO reservedItem = new ReservedItemDTO();
            reservedItem.setTicketTypeId(ticketType.getId());
            reservedItem.setTicketTypeName(ticketType.getName());
            reservedItem.setUnitAmount(unitAmount);
            reservedItem.setQuantity(quantity);
            reservedItem.setSubtotalAmount(subtotal);
            reservedItem.setReservationNo(reservation.getReservationNo());
            reservedItems.add(reservedItem);
        }
        ReserveResultDTO result = new ReserveResultDTO();
        result.setOrderNo(request.getOrderNo());
        result.setCurrency(currency);
        result.setTotalAmount(totalAmount.setScale(2, RoundingMode.HALF_UP));
        result.setItems(reservedItems);
        return result;
    }

    private void validateRequest(ReserveRequestDTO request) {
        if (request == null || request.getOrderId() == null || !StringUtils.hasText(request.getOrderNo())
                || request.getUserId() == null || request.getEventId() == null
                || request.getItems() == null || request.getItems().isEmpty()) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, "预占请求参数不完整");
        }
    }

    private void validateEventSale(Long eventId, LocalDateTime now) {
        EventSaleProjection projection = eventSaleProjectionMapper.selectOne(
                new LambdaQueryWrapper<EventSaleProjection>().eq(EventSaleProjection::getEventId, eventId));
        if (projection == null) {
            return;
        }
        if (!"PUBLISHED".equals(projection.getEventStatus())) {
            throw new BizException(ErrorCode.TICKETING_EVENT_NOT_ON_SALE);
        }
        if (projection.getSaleStartTime() != null && now.isBefore(projection.getSaleStartTime())) {
            throw new BizException(ErrorCode.TICKETING_EVENT_NOT_ON_SALE, "活动尚未开售");
        }
        if (projection.getSaleEndTime() != null && now.isAfter(projection.getSaleEndTime())) {
            throw new BizException(ErrorCode.TICKETING_EVENT_NOT_ON_SALE, "活动已停止售票");
        }
    }

    private void validateTicketTypeSale(TicketType ticketType, int quantity, LocalDateTime now) {
        if (!"ACTIVE".equals(ticketType.getTicketTypeStatus())) {
            throw new BizException(ErrorCode.TICKETING_TICKET_TYPE_UNAVAILABLE, "票档已停售");
        }
        if (ticketType.getSaleStartTime() != null && now.isBefore(ticketType.getSaleStartTime())) {
            throw new BizException(ErrorCode.TICKETING_TICKET_TYPE_UNAVAILABLE, "票档尚未开售");
        }
        if (ticketType.getSaleEndTime() != null && now.isAfter(ticketType.getSaleEndTime())) {
            throw new BizException(ErrorCode.TICKETING_TICKET_TYPE_UNAVAILABLE, "票档已停止售卖");
        }
        int minPerOrder = ticketType.getMinPerOrder() == null ? 1 : ticketType.getMinPerOrder();
        int maxPerOrder = ticketType.getMaxPerOrder() == null ? 99 : ticketType.getMaxPerOrder();
        if (quantity < minPerOrder || quantity > maxPerOrder) {
            throw new BizException(ErrorCode.TICKETING_QUANTITY_INVALID,
                    "该票档每单可购 " + minPerOrder + "~" + maxPerOrder + " 张");
        }
        int total = valueOrZero(ticketType.getTotalStock());
        int sold = valueOrZero(ticketType.getSoldStock());
        int locked = valueOrZero(ticketType.getLockedStock());
        if (total - sold - locked < quantity) {
            throw new BizException(ErrorCode.TICKETING_STOCK_UNAVAILABLE);
        }
    }

    private void incrementLockedStock(Long ticketTypeId, int quantity, LocalDateTime now) {
        UpdateWrapper<TicketType> wrapper = new UpdateWrapper<TicketType>()
                .eq("id", ticketTypeId)
                .eq("ticket_type_status", "ACTIVE")
                .apply("total_stock - sold_stock - locked_stock >= {0}", quantity)
                .setSql("locked_stock = locked_stock + " + quantity + ", version = version + 1")
                .set("update_time", now);
        int updated = ticketTypeMapper.update(null, wrapper);
        if (updated == 0) {
            throw new BizException(ErrorCode.TICKETING_STOCK_UNAVAILABLE);
        }
    }

    private void decrementLockedStock(Long ticketTypeId, int quantity, LocalDateTime now) {
        UpdateWrapper<TicketType> wrapper = new UpdateWrapper<TicketType>()
                .eq("id", ticketTypeId)
                .apply("locked_stock >= {0}", quantity)
                .setSql("locked_stock = locked_stock - " + quantity + ", version = version + 1")
                .set("update_time", now);
        int updated = ticketTypeMapper.update(null, wrapper);
        if (updated == 0) {
            log.error("释放预占库存失败，locked_stock 不足 ticketTypeId={} quantity={}", ticketTypeId, quantity);
        }
    }

    private boolean quantityEqualTo(StockReservation reservation, int quantity) {
        return reservation.getQuantity() != null && reservation.getQuantity() == quantity;
    }

    private StockReservation findByOrderAndTicketType(String orderNo, Long ticketTypeId) {
        return getOne(new LambdaQueryWrapper<StockReservation>()
                .eq(StockReservation::getOrderNo, orderNo)
                .eq(StockReservation::getTicketTypeId, ticketTypeId), false);
    }

    @Override
    public ReservationOrderDTO getByOrderNo(String orderNo) {
        List<StockReservation> reservations = list(new LambdaQueryWrapper<StockReservation>()
                .eq(StockReservation::getOrderNo, orderNo)
                .orderByAsc(StockReservation::getId));
        ReservationOrderDTO dto = new ReservationOrderDTO();
        dto.setOrderNo(orderNo);
        List<ReservationItemDTO> items = new ArrayList<>();
        if (!reservations.isEmpty()) {
            StockReservation first = reservations.get(0);
            dto.setOrderId(first.getOrderId());
            dto.setEventId(first.getEventId());
            dto.setUserId(first.getUserId());
        }
        for (StockReservation reservation : reservations) {
            ReservationItemDTO item = new ReservationItemDTO();
            item.setReservationNo(reservation.getReservationNo());
            item.setTicketTypeId(reservation.getTicketTypeId());
            item.setQuantity(reservation.getQuantity());
            item.setReservationStatus(reservation.getReservationStatus());
            item.setExpireTime(reservation.getExpireTime());
            item.setOrderNo(reservation.getOrderNo());
            items.add(item);
        }
        dto.setReservations(items);
        return dto;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void releaseByOrderNo(String orderNo) {
        if (!StringUtils.hasText(orderNo)) {
            return;
        }
        List<StockReservation> reservations = list(new LambdaQueryWrapper<StockReservation>()
                .eq(StockReservation::getOrderNo, orderNo)
                .eq(StockReservation::getReservationStatus, STATUS_RESERVED));
        LocalDateTime now = TimeUtils.nowUtc();
        for (StockReservation reservation : reservations) {
            releaseOne(reservation, now);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void handleOrderClosed(String messageId, OrderClosedEventDTO event) {
        if (event == null || !StringUtils.hasText(event.getOrderNo())) {
            log.warn("订单关闭事件缺少 orderNo messageId={}", messageId);
            return;
        }
        if (!consumeRecordService.tryConsume(EventMessageConstant.CONSUMER_GROUP_TICKETING_ORDER, messageId)) {
            log.info("订单关闭事件已消费，忽略重复投递 messageId={}", messageId);
            return;
        }
        releaseByOrderNo(event.getOrderNo());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int releaseExpired() {
        LocalDateTime now = TimeUtils.nowUtc();
        List<StockReservation> expired = list(new LambdaQueryWrapper<StockReservation>()
                .eq(StockReservation::getReservationStatus, STATUS_RESERVED)
                .lt(StockReservation::getExpireTime, now)
                .orderByAsc(StockReservation::getExpireTime)
                .last("LIMIT 100"));
        int count = 0;
        for (StockReservation reservation : expired) {
            if (releaseOne(reservation, now)) {
                count++;
            }
        }
        return count;
    }

    private boolean releaseOne(StockReservation reservation, LocalDateTime now) {
        int updated = baseMapper.update(null, new LambdaUpdateWrapper<StockReservation>()
                .eq(StockReservation::getId, reservation.getId())
                .eq(StockReservation::getReservationStatus, STATUS_RESERVED)
                .set(StockReservation::getReservationStatus, STATUS_RELEASED)
                .set(StockReservation::getReleasedTime, now)
                .set(StockReservation::getUpdateTime, now));
        if (updated == 0) {
            return false;
        }
        decrementLockedStock(reservation.getTicketTypeId(), reservation.getQuantity(), now);
        log.info("已释放过期/关闭订单库存预占 reservationNo={} orderNo={} quantity={}",
                reservation.getReservationNo(), reservation.getOrderNo(), reservation.getQuantity());
        return true;
    }

    @Override
    public void reconcileAndLog() {
        List<TicketType> ticketTypes = ticketTypeMapper.selectList(null);
        for (TicketType ticketType : ticketTypes) {
            Long reserved = baseMapper.selectList(new LambdaQueryWrapper<StockReservation>()
                            .eq(StockReservation::getTicketTypeId, ticketType.getId())
                            .eq(StockReservation::getReservationStatus, STATUS_RESERVED))
                    .stream().mapToLong(item -> item.getQuantity() == null ? 0 : item.getQuantity()).sum();
            int locked = valueOrZero(ticketType.getLockedStock());
            if (reserved != locked) {
                log.warn("库存对账差异 ticketTypeId={} lockedStock={} reservedSum={}",
                        ticketType.getId(), locked, reserved);
            }
        }
    }

    private int valueOrZero(Integer value) {
        return value == null ? 0 : value;
    }
}
