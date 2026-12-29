package com.eventbooking.order.order.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.eventbooking.api.catalog.CatalogEventDTO;
import com.eventbooking.api.catalog.EventBatchQueryDTO;
import com.eventbooking.api.catalog.EventClient;
import com.eventbooking.api.catalog.EventSnapshotDTO;
import com.eventbooking.api.notification.NotificationRequestDTO;
import com.eventbooking.api.order.OrderClosedEventDTO;
import com.eventbooking.api.order.OrderPaidEventDTO;
import com.eventbooking.api.payment.PaymentCreateDTO;
import com.eventbooking.api.payment.PaymentCreateResultDTO;
import com.eventbooking.api.payment.PaymentFailedEventDTO;
import com.eventbooking.api.payment.PaymentSucceededEventDTO;
import com.eventbooking.api.payment.PaymentClient;
import com.eventbooking.api.ticketing.ReserveItemDTO;
import com.eventbooking.api.ticketing.ReserveRequestDTO;
import com.eventbooking.api.ticketing.ReserveResultDTO;
import com.eventbooking.api.ticketing.ReservedItemDTO;
import com.eventbooking.api.ticketing.ReservationOrderDTO;
import com.eventbooking.api.ticketing.ReservationItemDTO;
import com.eventbooking.api.ticketing.StockReservationClient;
import com.eventbooking.common.constant.EventMessageConstant;
import com.eventbooking.common.exception.BizException;
import com.eventbooking.common.exception.ErrorCode;
import com.eventbooking.common.result.Result;
import com.eventbooking.common.util.ResultUtils;
import com.eventbooking.common.util.TimeUtils;
import com.eventbooking.framework.consume.service.ConsumeRecordService;
import com.eventbooking.framework.outbox.service.OutboxService;
import com.eventbooking.order.order.dto.CreateOrderDTO;
import com.eventbooking.order.order.dto.OrderItemCreateDTO;
import com.eventbooking.order.order.dto.PayOrderDTO;
import com.eventbooking.order.order.entity.OrderItem;
import com.eventbooking.order.order.entity.TicketOrder;
import com.eventbooking.order.order.mapper.OrderItemMapper;
import com.eventbooking.order.order.mapper.TicketOrderMapper;
import com.eventbooking.order.order.service.OrderService;
import com.eventbooking.order.order.vo.OrderItemVO;
import com.eventbooking.order.order.vo.OrderPageVO;
import com.eventbooking.order.order.vo.OrderVO;
import com.eventbooking.order.order.vo.PayVO;
import com.eventbooking.order.voucher.dto.VoucherValidateDTO;
import com.eventbooking.order.voucher.entity.Voucher;
import com.eventbooking.order.voucher.entity.VoucherRedemption;
import com.eventbooking.order.voucher.mapper.VoucherMapper;
import com.eventbooking.order.voucher.mapper.VoucherRedemptionMapper;
import com.eventbooking.order.voucher.vo.VoucherValidateVO;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import io.seata.saga.engine.StateMachineEngine;
import io.seata.saga.statelang.domain.StateMachineInstance;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 订单交易服务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderServiceImpl extends ServiceImpl<TicketOrderMapper, TicketOrder> implements OrderService {

    private static final String ST_INIT = "INIT";
    private static final String ST_RESERVING = "RESERVING";
    private static final String ST_PENDING_PAYMENT = "PENDING_PAYMENT";
    private static final String ST_PAID = "PAID";
    private static final String ST_CLOSED = "CLOSED";
    private static final String ST_FAILED = "FAILED";
    private static final String ST_REFUNDING = "REFUNDING";
    private static final String ST_REFUNDED = "REFUNDED";
    private static final String REDEMPTION_LOCKED = "LOCKED";
    private static final String REDEMPTION_USED = "USED";
    private static final String REDEMPTION_RELEASED = "RELEASED";
    private static final String VOUCHER_ACTIVE = "ACTIVE";
    private static final DateTimeFormatter DISPLAY_FORMATTER = DateTimeFormatter.ofPattern("M月d日 HH:mm");
    private static final java.time.ZoneId DISPLAY_ZONE = java.time.ZoneId.of("Asia/Shanghai");
    private static final String REFUND_SAGA_NAME = "orderRefundSaga";

    private final OrderItemMapper orderItemMapper;
    private final VoucherMapper voucherMapper;
    private final VoucherRedemptionMapper voucherRedemptionMapper;
    private final EventClient eventClient;
    private final StockReservationClient stockReservationClient;
    private final PaymentClient paymentClient;
    private final OutboxService outboxService;
    private final ConsumeRecordService consumeRecordService;
    private final TransactionTemplate transactionTemplate;
    private final StateMachineEngine stateMachineEngine;
    private final ObjectMapper objectMapper;

    @Value("${event-booking.order.pay-timeout-minutes:10}")
    private long payTimeoutMinutes;

    @Value("${event-booking.order.reservation-grace-minutes:2}")
    private long reservationGraceMinutes;

    @Value("${event-booking.order.saga-tenant-id:0001}")
    private String sagaTenantId;

    @Override
    public OrderVO createOrder(Long userId, String idempotencyKey, CreateOrderDTO dto) {
        if (!StringUtils.hasText(idempotencyKey)) {
            throw new BizException(ErrorCode.IDEMPOTENCY_BAD_REQUEST);
        }
        validateCreateOrder(dto);
        TicketOrder existing = getOne(new LambdaQueryWrapper<TicketOrder>()
                .eq(TicketOrder::getUserId, userId)
                .eq(TicketOrder::getIdempotencyKey, idempotencyKey), false);
        if (existing != null) {
            if (ST_CLOSED.equals(existing.getOrderStatus()) && "STOCK_UNAVAILABLE".equals(existing.getCloseReason())) {
                throw new BizException(ErrorCode.TICKETING_STOCK_UNAVAILABLE);
            }
            return buildOrderVO(existing, listItems(existing.getId()), fetchSnapshot(existing.getEventId()));
        }
        EventSnapshotDTO event = ResultUtils.requireOk(eventClient.getEventSnapshot(dto.getEventId()));
        LocalDateTime now = TimeUtils.nowUtc();
        validateEventForPurchase(event, now);
        long orderId = IdWorker.getId();
        String orderNo = "ORD" + orderId;
        LocalDateTime expireTime = now.plusMinutes(payTimeoutMinutes);
        String currency = "CNY";
        List<OrderItem> items = new ArrayList<>();
        int itemCount = 0;
        for (OrderItemCreateDTO itemDto : dto.getItems()) {
            OrderItem item = new OrderItem();
            item.setId(IdWorker.getId());
            item.setOrderId(orderId);
            item.setTicketTypeId(itemDto.getTicketTypeId());
            item.setQuantity(itemDto.getQuantity());
            item.setUnitAmount(BigDecimal.ZERO);
            item.setSubtotalAmount(BigDecimal.ZERO);
            item.setCreateTime(now);
            item.setUpdateTime(now);
            items.add(item);
            itemCount += itemDto.getQuantity();
        }
        TicketOrder order = new TicketOrder();
        order.setId(orderId);
        order.setOrderNo(orderNo);
        order.setUserId(userId);
        order.setEventId(dto.getEventId());
        order.setOrganizerId(event.getOrganizerId());
        order.setOrganizerUserId(event.getOrganizerUserId());
        order.setOrderStatus(ST_INIT);
        order.setSaleMode("NORMAL");
        order.setItemCount(itemCount);
        order.setTotalAmount(BigDecimal.ZERO);
        order.setDiscountAmount(BigDecimal.ZERO);
        order.setPayableAmount(BigDecimal.ZERO);
        order.setPaidAmount(BigDecimal.ZERO);
        order.setCurrency(currency);
        order.setIdempotencyKey(idempotencyKey);
        order.setExpireTime(expireTime);
        order.setCreateTime(now);
        order.setUpdateTime(now);
        try {
            transactionTemplate.executeWithoutResult(status -> {
                save(order);
                for (OrderItem item : items) {
                    orderItemMapper.insert(item);
                }
            });
        } catch (org.springframework.dao.DuplicateKeyException e) {
            TicketOrder duplicated = getOne(new LambdaQueryWrapper<TicketOrder>()
                    .eq(TicketOrder::getUserId, userId)
                    .eq(TicketOrder::getIdempotencyKey, idempotencyKey), false);
            if (duplicated != null) {
                return buildOrderVO(duplicated, listItems(duplicated.getId()), event);
            }
            throw e;
        }
        update(null, new LambdaUpdateWrapper<TicketOrder>()
                .eq(TicketOrder::getId, orderId)
                .eq(TicketOrder::getOrderStatus, ST_INIT)
                .set(TicketOrder::getOrderStatus, ST_RESERVING)
                .set(TicketOrder::getUpdateTime, TimeUtils.nowUtc()));
        ReserveRequestDTO reserveRequest = new ReserveRequestDTO();
        reserveRequest.setOrderId(orderId);
        reserveRequest.setOrderNo(orderNo);
        reserveRequest.setUserId(userId);
        reserveRequest.setEventId(dto.getEventId());
        reserveRequest.setExpireTime(expireTime.plusMinutes(reservationGraceMinutes));
        List<ReserveItemDTO> reserveItems = new ArrayList<>();
        for (OrderItem item : items) {
            ReserveItemDTO reserveItem = new ReserveItemDTO();
            reserveItem.setOrderItemId(item.getId());
            reserveItem.setTicketTypeId(item.getTicketTypeId());
            reserveItem.setQuantity(item.getQuantity());
            reserveItems.add(reserveItem);
        }
        reserveRequest.setItems(reserveItems);
        ReserveResultDTO reserveResult;
        try {
            reserveResult = ResultUtils.requireOk(stockReservationClient.tryReserve(reserveRequest));
        } catch (BizException e) {
            if (e.getHttpStatus() >= 400 && e.getHttpStatus() < 500) {
                String reason = ErrorCode.TICKETING_STOCK_UNAVAILABLE.getCode().equals(e.getCode())
                        ? "STOCK_UNAVAILABLE" : "PURCHASE_FAILED";
                closeUnpaidOrder(orderId, reason, true);
            } else {
                log.warn("预占库存结果未知，订单保持 RESERVING orderNo={}", orderNo, e);
            }
            throw e;
        }
        BigDecimal totalAmount = reserveResult.getTotalAmount() == null
                ? BigDecimal.ZERO : reserveResult.getTotalAmount().setScale(2, RoundingMode.HALF_UP);
        String resultCurrency = StringUtils.hasText(reserveResult.getCurrency())
                ? reserveResult.getCurrency() : currency;
        Voucher voucher = null;
        BigDecimal discountAmount = BigDecimal.ZERO;
        if (StringUtils.hasText(dto.getVoucherCode())) {
            VoucherEvaluation evaluation = evaluateVoucher(dto.getVoucherCode(), dto.getEventId(),
                    totalAmount, userId, TimeUtils.nowUtc());
            if (!evaluation.valid) {
                closeUnpaidOrder(orderId, "PURCHASE_FAILED", true);
                throw new BizException(ErrorCode.ORDER_VOUCHER_INVALID, evaluation.message);
            }
            voucher = evaluation.voucher;
            discountAmount = evaluation.discountAmount;
        }
        BigDecimal payableAmount = totalAmount.subtract(discountAmount);
        if (payableAmount.compareTo(BigDecimal.ZERO) < 0) {
            payableAmount = BigDecimal.ZERO;
        }
        Map<Long, ReservedItemDTO> reservedByType = new HashMap<>();
        for (ReservedItemDTO reserved : reserveResult.getItems()) {
            reservedByType.put(reserved.getTicketTypeId(), reserved);
        }
        Voucher finalVoucher = voucher;
        BigDecimal finalDiscountAmount = discountAmount;
        BigDecimal finalPayableAmount = payableAmount;
        String finalCurrency = resultCurrency;
        int finalItemCount = itemCount;
        try {
            transactionTemplate.executeWithoutResult(status -> {
                LocalDateTime nowInTx = TimeUtils.nowUtc();
                int updated = baseMapper.update(null, new LambdaUpdateWrapper<TicketOrder>()
                        .eq(TicketOrder::getId, orderId)
                        .in(TicketOrder::getOrderStatus, List.of(ST_INIT, ST_RESERVING))
                        .set(TicketOrder::getOrderStatus, ST_PENDING_PAYMENT)
                        .set(TicketOrder::getItemCount, finalItemCount)
                        .set(TicketOrder::getTotalAmount, totalAmount)
                        .set(TicketOrder::getDiscountAmount, finalDiscountAmount)
                        .set(TicketOrder::getPayableAmount, finalPayableAmount)
                        .set(TicketOrder::getCurrency, finalCurrency)
                        .set(TicketOrder::getVoucherId, finalVoucher == null ? null : finalVoucher.getId())
                        .set(TicketOrder::getVoucherCode, finalVoucher == null ? null : finalVoucher.getCode())
                        .set(TicketOrder::getUpdateTime, nowInTx));
                if (updated == 0) {
                    throw new BizException(ErrorCode.ORDER_STATE_INVALID, "订单状态已变化，请重新下单");
                }
                for (OrderItem item : items) {
                    ReservedItemDTO reserved = reservedByType.get(item.getTicketTypeId());
                    if (reserved == null) {
                        continue;
                    }
                    item.setTicketTypeName(reserved.getTicketTypeName());
                    item.setUnitAmount(reserved.getUnitAmount());
                    item.setSubtotalAmount(reserved.getSubtotalAmount());
                    item.setUpdateTime(nowInTx);
                    orderItemMapper.updateById(item);
                }
                if (finalVoucher != null) {
                    lockVoucher(finalVoucher, userId, orderId, finalDiscountAmount, nowInTx);
                }
            });
        } catch (BizException e) {
            if (ErrorCode.ORDER_VOUCHER_INVALID.getCode().equals(e.getCode())) {
                closeUnpaidOrder(orderId, "PURCHASE_FAILED", true);
            }
            throw e;
        }
        TicketOrder created = getById(orderId);
        return buildOrderVO(created, listItems(orderId), event, reserveResult.getItems());
    }

    private void validateCreateOrder(CreateOrderDTO dto) {
        if (dto == null || dto.getEventId() == null || dto.getItems() == null || dto.getItems().isEmpty()) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, "下单参数不完整");
        }
        Set<Long> seen = new HashSet<>();
        for (OrderItemCreateDTO item : dto.getItems()) {
            if (item == null || item.getTicketTypeId() == null || item.getQuantity() == null
                    || item.getQuantity() <= 0) {
                throw new BizException(ErrorCode.VALIDATION_ERROR, "票档与数量不合法");
            }
            if (!seen.add(item.getTicketTypeId())) {
                throw new BizException(ErrorCode.VALIDATION_ERROR, "同一订单不能重复包含相同票档");
            }
        }
    }

    private void validateEventForPurchase(EventSnapshotDTO event, LocalDateTime now) {
        if (!"PUBLISHED".equals(event.getEventStatus())) {
            throw new BizException(ErrorCode.TICKETING_EVENT_NOT_ON_SALE);
        }
        if (event.getSaleStartTime() != null && now.isBefore(event.getSaleStartTime())) {
            throw new BizException(ErrorCode.TICKETING_EVENT_NOT_ON_SALE, "活动尚未开售");
        }
        if (event.getSaleEndTime() != null && now.isAfter(event.getSaleEndTime())) {
            throw new BizException(ErrorCode.TICKETING_EVENT_NOT_ON_SALE, "活动已停止售票");
        }
        if (event.getEndTime() != null && !event.getEndTime().isAfter(now)) {
            throw new BizException(ErrorCode.TICKETING_EVENT_NOT_ON_SALE, "活动已结束");
        }
    }

    private void lockVoucher(Voucher voucher, Long userId, Long orderId, BigDecimal discountAmount,
                             LocalDateTime now) {
        int updated = voucherMapper.update(null, new UpdateWrapper<Voucher>()
                .eq("id", voucher.getId())
                .eq("voucher_status", VOUCHER_ACTIVE)
                .apply("used_count < total_quota")
                .setSql("used_count = used_count + 1")
                .set("update_time", now));
        if (updated == 0) {
            throw new BizException(ErrorCode.ORDER_VOUCHER_INVALID, "优惠码已被领完");
        }
        VoucherRedemption redemption = new VoucherRedemption();
        redemption.setId(IdWorker.getId());
        redemption.setVoucherId(voucher.getId());
        redemption.setUserId(userId);
        redemption.setOrderId(orderId);
        redemption.setDiscountAmount(discountAmount);
        redemption.setRedemptionStatus(REDEMPTION_LOCKED);
        redemption.setCreateTime(now);
        redemption.setUpdateTime(now);
        voucherRedemptionMapper.insert(redemption);
    }

    private void markVoucherUsed(Long voucherId, Long orderId, LocalDateTime now) {
        if (voucherId == null) {
            return;
        }
        voucherRedemptionMapper.update(null, new LambdaUpdateWrapper<VoucherRedemption>()
                .eq(VoucherRedemption::getVoucherId, voucherId)
                .eq(VoucherRedemption::getOrderId, orderId)
                .eq(VoucherRedemption::getRedemptionStatus, REDEMPTION_LOCKED)
                .set(VoucherRedemption::getRedemptionStatus, REDEMPTION_USED)
                .set(VoucherRedemption::getUpdateTime, now));
    }

    private void releaseVoucher(Long voucherId, Long orderId, String expectedStatus, LocalDateTime now) {
        if (voucherId == null) {
            return;
        }
        int updated = voucherRedemptionMapper.update(null, new LambdaUpdateWrapper<VoucherRedemption>()
                .eq(VoucherRedemption::getVoucherId, voucherId)
                .eq(VoucherRedemption::getOrderId, orderId)
                .eq(VoucherRedemption::getRedemptionStatus, expectedStatus)
                .set(VoucherRedemption::getRedemptionStatus, REDEMPTION_RELEASED)
                .set(VoucherRedemption::getUpdateTime, now));
        if (updated > 0) {
            voucherMapper.update(null, new UpdateWrapper<Voucher>()
                    .eq("id", voucherId)
                    .apply("used_count >= 1")
                    .setSql("used_count = used_count - 1")
                    .set("update_time", now));
        }
    }

    private void restoreVoucherUsedAfterLatePaid(Long voucherId, Long orderId, LocalDateTime now) {
        if (voucherId == null) {
            return;
        }
        int updated = voucherRedemptionMapper.update(null, new LambdaUpdateWrapper<VoucherRedemption>()
                .eq(VoucherRedemption::getVoucherId, voucherId)
                .eq(VoucherRedemption::getOrderId, orderId)
                .eq(VoucherRedemption::getRedemptionStatus, REDEMPTION_RELEASED)
                .set(VoucherRedemption::getRedemptionStatus, REDEMPTION_USED)
                .set(VoucherRedemption::getUpdateTime, now));
        if (updated > 0) {
            voucherMapper.update(null, new UpdateWrapper<Voucher>()
                    .eq("id", voucherId)
                    .setSql("used_count = used_count + 1")
                    .set("update_time", now));
        }
    }

    private void closeUnpaidOrder(Long orderId, String reason, boolean writeOutbox) {
        transactionTemplate.executeWithoutResult(status -> {
            TicketOrder order = getById(orderId);
            if (order == null) {
                return;
            }
            LocalDateTime now = TimeUtils.nowUtc();
            int updated = baseMapper.update(null, new LambdaUpdateWrapper<TicketOrder>()
                    .eq(TicketOrder::getId, orderId)
                    .in(TicketOrder::getOrderStatus, List.of(ST_INIT, ST_RESERVING, ST_PENDING_PAYMENT))
                    .set(TicketOrder::getOrderStatus, ST_CLOSED)
                    .set(TicketOrder::getClosedTime, now)
                    .set(TicketOrder::getCloseReason, reason)
                    .set(TicketOrder::getUpdateTime, now));
            if (updated == 0) {
                return;
            }
            releaseVoucher(order.getVoucherId(), orderId, REDEMPTION_LOCKED, now);
            if (writeOutbox) {
                appendOrderClosedEvent(getById(orderId), now);
            }
        });
    }

    private void appendOrderClosedEvent(TicketOrder order, LocalDateTime now) {
        OrderClosedEventDTO event = new OrderClosedEventDTO();
        event.setOrderId(order.getId());
        event.setOrderNo(order.getOrderNo());
        event.setUserId(order.getUserId());
        event.setEventId(order.getEventId());
        event.setCloseReason(order.getCloseReason());
        event.setClosedTime(now);
        outboxService.append("ORDER", String.valueOf(order.getId()),
                EventMessageConstant.EVENT_ORDER_CLOSED, event);
    }

    @Override
    public PayVO payOrder(Long userId, Long orderId, String idempotencyKey, PayOrderDTO dto) {
        TicketOrder order = getById(orderId);
        if (order == null || !userId.equals(order.getUserId())) {
            throw new BizException(ErrorCode.ORDER_NOT_FOUND);
        }
        if (ST_PAID.equals(order.getOrderStatus()) || ST_REFUNDING.equals(order.getOrderStatus())
                || ST_REFUNDED.equals(order.getOrderStatus())) {
            throw new BizException(ErrorCode.ORDER_NOT_PAYABLE, "订单已支付");
        }
        if (!ST_PENDING_PAYMENT.equals(order.getOrderStatus())) {
            throw new BizException(ErrorCode.ORDER_STATE_INVALID, "订单当前状态不可支付");
        }
        LocalDateTime now = TimeUtils.nowUtc();
        if (order.getExpireTime() != null && now.isAfter(order.getExpireTime())) {
            closeUnpaidOrder(orderId, "PAY_TIMEOUT", true);
            throw new BizException(ErrorCode.ORDER_PAY_EXPIRED);
        }
        String channel = dto == null || dto.getChannel() == null ? "" : dto.getChannel().trim().toUpperCase();
        if (!"WECHAT".equals(channel) && !"ALIPAY".equals(channel)) {
            throw new BizException(ErrorCode.PAYMENT_PROVIDER_UNSUPPORTED);
        }
        if (!StringUtils.hasText(idempotencyKey)) {
            throw new BizException(ErrorCode.IDEMPOTENCY_BAD_REQUEST);
        }
        PaymentCreateDTO paymentCreate = new PaymentCreateDTO();
        paymentCreate.setOrderId(order.getId());
        paymentCreate.setOrderNo(order.getOrderNo());
        paymentCreate.setUserId(userId);
        paymentCreate.setAmount(order.getPayableAmount());
        paymentCreate.setCurrency(order.getCurrency());
        paymentCreate.setChannel(channel);
        paymentCreate.setIdempotencyKey(order.getOrderNo() + ":" + idempotencyKey);
        paymentCreate.setExpireTime(order.getExpireTime());
        PaymentCreateResultDTO paymentResult = ResultUtils.requireOk(paymentClient.createPayment(paymentCreate));
        if ("SUCCEEDED".equals(paymentResult.getPaymentStatus())) {
            markPaidInternally(orderId, paymentResult.getPaymentNo(), paymentResult.getAmount(), now);
        }
        PayVO vo = new PayVO();
        vo.setOrderId(order.getId());
        vo.setOrderNo(order.getOrderNo());
        vo.setPaymentNo(paymentResult.getPaymentNo());
        vo.setChannel(paymentResult.getProvider());
        vo.setPaymentStatus(paymentResult.getPaymentStatus());
        vo.setAmount(paymentResult.getAmount());
        vo.setMock(paymentResult.getMock());
        vo.setPayParams(paymentResult.getClientPayload());
        vo.setExpireTime(order.getExpireTime());
        return vo;
    }

    private void markPaidInternally(Long orderId, String paymentNo, BigDecimal paidAmount, LocalDateTime paidTime) {
        EventSnapshotDTO snapshot = null;
        TicketOrder snapshotOrder = getById(orderId);
        if (snapshotOrder != null) {
            snapshot = fetchSnapshot(snapshotOrder.getEventId());
        }
        EventSnapshotDTO eventSnapshot = snapshot;
        String outcome = transactionTemplate.execute(status -> {
            TicketOrder order = getById(orderId);
            if (order == null) {
                return "MISSING";
            }
            if (ST_PAID.equals(order.getOrderStatus())) {
                return "IGNORED";
            }
            LocalDateTime now = TimeUtils.nowUtc();
            int updated = baseMapper.update(null, new LambdaUpdateWrapper<TicketOrder>()
                    .eq(TicketOrder::getId, orderId)
                    .eq(TicketOrder::getOrderStatus, ST_PENDING_PAYMENT)
                    .set(TicketOrder::getOrderStatus, ST_PAID)
                    .set(TicketOrder::getPaidAmount, paidAmount == null ? order.getPayableAmount() : paidAmount)
                    .set(TicketOrder::getPaidPaymentNo, paymentNo)
                    .set(TicketOrder::getPaidTime, paidTime == null ? now : paidTime)
                    .set(TicketOrder::getUpdateTime, now));
            if (updated == 0) {
                return "IGNORED";
            }
            markVoucherUsed(order.getVoucherId(), orderId, now);
            appendOrderPaidArtifacts(getById(orderId), eventSnapshot, now);
            return "PAID";
        });
        log.info("订单支付完成 orderId={} outcome={}", orderId, outcome);
    }

    private void appendOrderPaidArtifacts(TicketOrder order, EventSnapshotDTO snapshot, LocalDateTime now) {
        OrderPaidEventDTO paidEvent = new OrderPaidEventDTO();
        paidEvent.setOrderId(order.getId());
        paidEvent.setOrderNo(order.getOrderNo());
        paidEvent.setUserId(order.getUserId());
        paidEvent.setEventId(order.getEventId());
        paidEvent.setOrganizerId(order.getOrganizerId());
        paidEvent.setOrganizerUserId(order.getOrganizerUserId());
        paidEvent.setPaidAmount(order.getPaidAmount());
        paidEvent.setCurrency(order.getCurrency());
        paidEvent.setPaidTime(order.getPaidTime());
        outboxService.append("ORDER", String.valueOf(order.getId()),
                EventMessageConstant.EVENT_ORDER_PAID, paidEvent);
        Map<String, String> variables = buildEventVariables(snapshot);
        variables.put("amount", order.getPaidAmount() == null ? "0.00" : order.getPaidAmount().toPlainString());
        variables.put("orderNo", order.getOrderNo());
        appendNotification(order.getUserId(), "ORDER_PAID", "ORDER_PAID", "ORDER", order.getId(),
                "/orders/" + order.getId(), "ORDER_PAID:" + order.getId(), variables);
        if (order.getOrganizerUserId() != null) {
            Map<String, String> orgVariables = new LinkedHashMap<>(variables);
            orgVariables.put("amount", order.getPayableAmount() == null
                    ? "0.00" : order.getPayableAmount().toPlainString());
            appendNotification(order.getOrganizerUserId(), "ORGANIZER_NEW_BOOKING", "ORGANIZER_NEW_BOOKING",
                    "EVENT", order.getEventId(), "/events/" + order.getEventId(),
                    "ORGANIZER_NEW_BOOKING:" + order.getId(), orgVariables);
        }
    }

    private Map<String, String> buildEventVariables(EventSnapshotDTO snapshot) {
        Map<String, String> variables = new LinkedHashMap<>();
        variables.put("eventTitle", snapshot == null ? "" : nullToEmpty(snapshot.getTitle()));
        variables.put("venueName", snapshot == null ? "" : nullToEmpty(snapshot.getVenueName()));
        variables.put("startTimeText", snapshot == null ? "" : formatStartTime(snapshot.getStartTime()));
        variables.put("saleStartTimeText", snapshot == null ? "" : formatStartTime(snapshot.getSaleStartTime()));
        variables.put("organizerName", snapshot == null ? "" : nullToEmpty(snapshot.getOrganizerName()));
        return variables;
    }

    private void appendNotification(Long userId, String type, String templateCode, String targetType,
                                    Long targetId, String routePath, String dedupeKey,
                                    Map<String, String> variables) {
        if (userId == null) {
            return;
        }
        NotificationRequestDTO request = new NotificationRequestDTO();
        request.setUserId(userId);
        request.setNotificationType(type);
        request.setTemplateCode(templateCode);
        request.setTargetType(targetType);
        request.setTargetId(targetId);
        request.setRoutePath(routePath);
        request.setDedupeKey(dedupeKey);
        request.setVariables(variables);
        outboxService.append("NOTIFICATION", String.valueOf(userId),
                EventMessageConstant.EVENT_NOTIFICATION_REQUEST, request);
    }

    @Override
    public void handlePaymentSucceeded(String messageId, PaymentSucceededEventDTO event) {
        if (event == null || event.getOrderId() == null) {
            return;
        }
        TicketOrder observed = getById(event.getOrderId());
        if (observed == null) {
            log.warn("支付成功事件对应订单不存在 orderId={} paymentNo={}", event.getOrderId(), event.getPaymentNo());
            return;
        }
        if (ST_CLOSED.equals(observed.getOrderStatus())) {
            handleLatePayment(messageId, event);
            return;
        }
        if (ST_PAID.equals(observed.getOrderStatus()) || ST_REFUNDING.equals(observed.getOrderStatus())
                || ST_REFUNDED.equals(observed.getOrderStatus())) {
            if (event.getPaymentNo() != null && event.getPaymentNo().equals(observed.getPaidPaymentNo())) {
                log.info("支付成功事件重复投递，忽略 orderId={} paymentNo={}", event.getOrderId(), event.getPaymentNo());
            } else {
                log.error("订单已支付但收到另一笔支付成功事件，需人工核对退款 orderId={} paidPaymentNo={} newPaymentNo={}",
                        event.getOrderId(), observed.getPaidPaymentNo(), event.getPaymentNo());
            }
            return;
        }
        if (!ST_PENDING_PAYMENT.equals(observed.getOrderStatus())) {
            log.warn("订单状态 {} 收到支付成功事件，暂不处理 orderId={}", observed.getOrderStatus(), event.getOrderId());
            return;
        }
        EventSnapshotDTO snapshot = fetchSnapshot(observed.getEventId());
        String outcome = transactionTemplate.execute(status -> {
            TicketOrder order = getById(event.getOrderId());
            if (order == null || !ST_PENDING_PAYMENT.equals(order.getOrderStatus())) {
                return "STATE:" + (order == null ? "MISSING" : order.getOrderStatus());
            }
            if (!consumeRecordService.tryConsume(EventMessageConstant.CONSUMER_GROUP_ORDER_PAYMENT, messageId)) {
                return "DUP";
            }
            if (!validatePaidAmount(order, event)) {
                return "AMOUNT_MISMATCH";
            }
            LocalDateTime paidTime = event.getPaidTime() == null ? TimeUtils.nowUtc() : event.getPaidTime();
            LocalDateTime now = TimeUtils.nowUtc();
            int updated = baseMapper.update(null, new LambdaUpdateWrapper<TicketOrder>()
                    .eq(TicketOrder::getId, order.getId())
                    .eq(TicketOrder::getOrderStatus, ST_PENDING_PAYMENT)
                    .set(TicketOrder::getOrderStatus, ST_PAID)
                    .set(TicketOrder::getPaidAmount, event.getAmount())
                    .set(TicketOrder::getPaidPaymentNo, event.getPaymentNo())
                    .set(TicketOrder::getPaidTime, paidTime)
                    .set(TicketOrder::getUpdateTime, now));
            if (updated == 0) {
                return "IGNORED";
            }
            markVoucherUsed(order.getVoucherId(), order.getId(), now);
            appendOrderPaidArtifacts(getById(order.getId()), snapshot, now);
            return "PAID";
        });
        log.info("消费支付成功事件 orderId={} paymentNo={} outcome={}",
                event.getOrderId(), event.getPaymentNo(), outcome);
        if (outcome != null && outcome.startsWith("STATE:CLOSED")) {
            handleLatePayment(messageId, event);
        }
    }

    private boolean validatePaidAmount(TicketOrder order, PaymentSucceededEventDTO event) {
        if (event.getAmount() == null || order.getPayableAmount() == null
                || event.getAmount().compareTo(order.getPayableAmount()) != 0) {
            log.error("支付金额与订单应付金额不一致 orderId={} payable={} paid={}",
                    order.getId(), order.getPayableAmount(), event.getAmount());
            return false;
        }
        if (StringUtils.hasText(event.getCurrency())
                && !event.getCurrency().trim().toUpperCase().equals(order.getCurrency())) {
            log.error("支付币种与订单币种不一致 orderId={} orderCurrency={} paidCurrency={}",
                    order.getId(), order.getCurrency(), event.getCurrency());
            return false;
        }
        return true;
    }

    private void handleLatePayment(String messageId, PaymentSucceededEventDTO event) {
        TicketOrder order = getById(event.getOrderId());
        if (order == null || !ST_CLOSED.equals(order.getOrderStatus())) {
            return;
        }
        List<OrderItem> items = listItems(order.getId());
        ReserveRequestDTO request = new ReserveRequestDTO();
        request.setOrderId(order.getId());
        request.setOrderNo(order.getOrderNo());
        request.setUserId(order.getUserId());
        request.setEventId(order.getEventId());
        request.setExpireTime(TimeUtils.nowUtc().plusMinutes(reservationGraceMinutes));
        List<ReserveItemDTO> reserveItems = new ArrayList<>();
        for (OrderItem item : items) {
            ReserveItemDTO reserveItem = new ReserveItemDTO();
            reserveItem.setOrderItemId(item.getId());
            reserveItem.setTicketTypeId(item.getTicketTypeId());
            reserveItem.setQuantity(item.getQuantity());
            reserveItems.add(reserveItem);
        }
        request.setItems(reserveItems);
        boolean supplemented = false;
        try {
            Result<ReserveResultDTO> result = stockReservationClient.supplementReserve(request);
            if (result != null && "OK".equals(result.getCode()) && result.getData() != null) {
                supplemented = true;
            }
        } catch (BizException e) {
            log.warn("晚期支付补预留失败 orderId={} code={} message={}", order.getId(), e.getCode(), e.getMessage());
        } catch (Exception e) {
            log.warn("晚期支付补预留异常，稍后重试 orderId={}", order.getId(), e);
            throw new IllegalStateException("晚期支付补预留异常", e);
        }
        if (supplemented) {
            EventSnapshotDTO snapshot = fetchSnapshot(order.getEventId());
            transactionTemplate.executeWithoutResult(status -> {
                if (!consumeRecordService.tryConsume(EventMessageConstant.CONSUMER_GROUP_ORDER_PAYMENT, messageId)) {
                    return;
                }
                TicketOrder latest = getById(order.getId());
                if (latest == null || !ST_CLOSED.equals(latest.getOrderStatus())) {
                    return;
                }
                LocalDateTime now = TimeUtils.nowUtc();
                LocalDateTime paidTime = event.getPaidTime() == null ? now : event.getPaidTime();
                int updated = baseMapper.update(null, new LambdaUpdateWrapper<TicketOrder>()
                        .eq(TicketOrder::getId, latest.getId())
                        .eq(TicketOrder::getOrderStatus, ST_CLOSED)
                        .set(TicketOrder::getOrderStatus, ST_PAID)
                        .set(TicketOrder::getPaidAmount, event.getAmount())
                        .set(TicketOrder::getPaidPaymentNo, event.getPaymentNo())
                        .set(TicketOrder::getPaidTime, paidTime)
                        .set(TicketOrder::getCloseReason, null)
                        .set(TicketOrder::getClosedTime, null)
                        .set(TicketOrder::getUpdateTime, now));
                if (updated == 0) {
                    return;
                }
                restoreVoucherUsedAfterLatePaid(latest.getVoucherId(), latest.getId(), now);
                appendOrderPaidArtifacts(getById(latest.getId()), snapshot, now);
            });
            log.info("晚期支付补预留成功并恢复订单 orderId={} paymentNo={}", order.getId(), event.getPaymentNo());
            return;
        }
        transactionTemplate.executeWithoutResult(status -> {
            TicketOrder latest = getById(order.getId());
            if (latest == null) {
                return;
            }
            baseMapper.update(null, new LambdaUpdateWrapper<TicketOrder>()
                    .eq(TicketOrder::getId, latest.getId())
                    .set(TicketOrder::getPaidAmount, event.getAmount())
                    .set(TicketOrder::getPaidPaymentNo, event.getPaymentNo())
                    .set(TicketOrder::getPaidTime, event.getPaidTime() == null ? TimeUtils.nowUtc() : event.getPaidTime())
                    .set(TicketOrder::getUpdateTime, TimeUtils.nowUtc()));
        });
        startRefund(order.getId(), "LATE_PAYMENT", "SYSTEM", event.getAmount());
    }

    @Override
    public void handlePaymentFailed(String messageId, PaymentFailedEventDTO event) {
        if (event == null) {
            return;
        }
        boolean first = consumeRecordService.tryConsume(EventMessageConstant.CONSUMER_GROUP_ORDER_PAYMENT, messageId);
        if (first) {
            log.info("收到支付失败事件，订单保持待支付 orderId={} paymentNo={} code={}",
                    event.getOrderId(), event.getPaymentNo(), event.getFailureCode());
        }
    }

    @Override
    public void handleCatalogEvent(String messageId, String eventType, CatalogEventDTO event) {
        if (event == null || event.getEventId() == null) {
            return;
        }
        if (!EventMessageConstant.EVENT_CATALOG_CANCELLED.equals(eventType)) {
            return;
        }
        List<TicketOrder> unpaidOrders = list(new LambdaQueryWrapper<TicketOrder>()
                .eq(TicketOrder::getEventId, event.getEventId())
                .in(TicketOrder::getOrderStatus, List.of(ST_INIT, ST_RESERVING, ST_PENDING_PAYMENT))
                .orderByAsc(TicketOrder::getId));
        for (TicketOrder order : unpaidOrders) {
            closeUnpaidOrder(order.getId(), "EVENT_CANCELLED", true);
        }
        List<TicketOrder> paidOrders = list(new LambdaQueryWrapper<TicketOrder>()
                .eq(TicketOrder::getEventId, event.getEventId())
                .eq(TicketOrder::getOrderStatus, ST_PAID)
                .orderByAsc(TicketOrder::getId));
        boolean anyFailure = false;
        for (TicketOrder order : paidOrders) {
            try {
                startRefund(order.getId(), "EVENT_CANCELLED", "SYSTEM", null);
            } catch (Exception e) {
                anyFailure = true;
                log.error("活动取消启动订单退款 Saga 失败，待重试 orderId={} eventId={}",
                        order.getId(), event.getEventId(), e);
            }
        }
        if (anyFailure) {
            throw new IllegalStateException("活动取消退款编排存在失败订单，需要重试");
        }
    }

    @Override
    public String startRefund(Long orderId, String reasonCode, String requestedBy) {
        return startRefund(orderId, reasonCode, requestedBy, null);
    }

    private String startRefund(Long orderId, String reasonCode, String requestedBy, BigDecimal amountOverride) {
        TicketOrder order = getById(orderId);
        if (order == null) {
            throw new BizException(ErrorCode.ORDER_NOT_FOUND);
        }
        boolean refundableStatus = ST_PAID.equals(order.getOrderStatus())
                || (ST_CLOSED.equals(order.getOrderStatus()) && amountOverride != null);
        if (!refundableStatus) {
            throw new BizException(ErrorCode.ORDER_STATE_INVALID, "订单当前状态不可发起退款");
        }
        BigDecimal refundAmount = amountOverride != null ? amountOverride : order.getPaidAmount();
        if (refundAmount == null && order.getPayableAmount() != null) {
            refundAmount = order.getPayableAmount();
        }
        if (refundAmount == null || refundAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, "退款金额必须大于 0");
        }
        String refundNo = "RF" + IdWorker.getIdStr();
        String businessKey = orderId + ":" + refundNo;
        Map<String, Object> inner = new LinkedHashMap<>();
        inner.put("orderId", String.valueOf(order.getId()));
        inner.put("orderNo", order.getOrderNo());
        inner.put("refundNo", refundNo);
        inner.put("amount", refundAmount.toPlainString());
        inner.put("currency", order.getCurrency());
        inner.put("reasonCode", reasonCode == null ? "FULL_REFUND" : reasonCode);
        inner.put("requestedBy", requestedBy == null ? "SYSTEM" : requestedBy);
        inner.put("userId", order.getUserId() == null ? null : String.valueOf(order.getUserId()));
        inner.put("eventId", order.getEventId() == null ? null : String.valueOf(order.getEventId()));
        Map<String, Object> startParams = new HashMap<>();
        startParams.put("params", inner);
        try {
            StateMachineInstance instance = stateMachineEngine.startWithBusinessKey(
                    REFUND_SAGA_NAME, sagaTenantId, businessKey, startParams);
            log.info("退款 Saga 启动 orderId={} refundNo={} status={}",
                    orderId, refundNo, instance == null ? null : instance.getStatus());
        } catch (Exception e) {
            log.error("退款 Saga 启动异常 orderId={} refundNo={}", orderId, refundNo, e);
            throw new BizException(ErrorCode.REMOTE_SERVICE_ERROR, "退款编排启动失败，请稍后重试");
        }
        return refundNo;
    }

    @Override
    public OrderVO getOrder(Long userId, Long orderId) {
        TicketOrder order = getById(orderId);
        if (order == null || !userId.equals(order.getUserId())) {
            throw new BizException(ErrorCode.ORDER_NOT_FOUND);
        }
        return buildOrderVO(order, listItems(orderId), fetchSnapshot(order.getEventId()));
    }

    @Override
    public OrderPageVO listOrders(Long userId, String status, String cursor, Integer limit) {
        int size = normalizeLimit(limit);
        LambdaQueryWrapper<TicketOrder> wrapper = new LambdaQueryWrapper<TicketOrder>()
                .eq(TicketOrder::getUserId, userId);
        applyStatusFilter(wrapper, status);
        if (StringUtils.hasText(cursor)) {
            try {
                wrapper.lt(TicketOrder::getId, Long.valueOf(cursor.trim()));
            } catch (NumberFormatException e) {
                throw new BizException(ErrorCode.VALIDATION_ERROR, "cursor 不合法");
            }
        }
        wrapper.orderByDesc(TicketOrder::getId).last("LIMIT " + (size + 1));
        List<TicketOrder> records = list(wrapper);
        return buildOrderPage(records, size);
    }

    @Override
    public OrderPageVO listOrganizerOrders(Long userId, Long eventId, String status, String cursor, Integer limit) {
        EventSnapshotDTO snapshot = ResultUtils.requireOk(eventClient.getEventSnapshot(eventId));
        Boolean owner = ResultUtils.requireOk(eventClient.isOrganizerOwner(snapshot.getOrganizerId(), userId));
        if (!Boolean.TRUE.equals(owner)) {
            throw new BizException(ErrorCode.FORBIDDEN, "无权查看该活动订单");
        }
        int size = normalizeLimit(limit);
        LambdaQueryWrapper<TicketOrder> wrapper = new LambdaQueryWrapper<TicketOrder>()
                .eq(TicketOrder::getEventId, eventId);
        applyStatusFilter(wrapper, status);
        if (StringUtils.hasText(cursor)) {
            try {
                wrapper.lt(TicketOrder::getId, Long.valueOf(cursor.trim()));
            } catch (NumberFormatException e) {
                throw new BizException(ErrorCode.VALIDATION_ERROR, "cursor 不合法");
            }
        }
        wrapper.orderByDesc(TicketOrder::getId).last("LIMIT " + (size + 1));
        List<TicketOrder> records = list(wrapper);
        return buildOrderPage(records, size);
    }

    private OrderPageVO buildOrderPage(List<TicketOrder> records, int size) {
        boolean hasMore = records.size() > size;
        List<TicketOrder> pageRecords = hasMore ? records.subList(0, size) : records;
        Map<Long, EventSnapshotDTO> snapshots = fetchSnapshots(pageRecords.stream()
                .map(TicketOrder::getEventId).collect(LinkedHashSet::new, Set::add, Set::addAll));
        Map<Long, List<OrderItem>> itemsByOrder = loadItemsByOrder(pageRecords.stream()
                .map(TicketOrder::getId).toList());
        List<OrderVO> items = new ArrayList<>();
        for (TicketOrder order : pageRecords) {
            items.add(buildOrderVO(order, itemsByOrder.getOrDefault(order.getId(), new ArrayList<>()),
                    snapshots.get(order.getEventId())));
        }
        OrderPageVO page = new OrderPageVO();
        page.setItems(items);
        page.setHasMore(hasMore);
        page.setNextCursor(hasMore && !items.isEmpty() ? String.valueOf(items.get(items.size() - 1).getId()) : null);
        return page;
    }

    private void applyStatusFilter(LambdaQueryWrapper<TicketOrder> wrapper, String status) {
        if (!StringUtils.hasText(status)) {
            return;
        }
        String normalized = status.trim().toUpperCase();
        switch (normalized) {
            case "PENDING_PAYMENT" -> wrapper.in(TicketOrder::getOrderStatus,
                    List.of(ST_INIT, ST_RESERVING, ST_PENDING_PAYMENT));
            case "PAID" -> wrapper.eq(TicketOrder::getOrderStatus, ST_PAID);
            case "CLOSED" -> wrapper.in(TicketOrder::getOrderStatus, List.of(ST_CLOSED, ST_FAILED));
            case "REFUNDING" -> wrapper.eq(TicketOrder::getOrderStatus, ST_REFUNDING);
            case "REFUNDED" -> wrapper.eq(TicketOrder::getOrderStatus, ST_REFUNDED);
            default -> throw new BizException(ErrorCode.VALIDATION_ERROR,
                    "status 仅支持 PENDING_PAYMENT/PAID/CLOSED/REFUNDING/REFUNDED");
        }
    }

    @Override
    public OrderVO cancelOrder(Long userId, Long orderId) {
        TicketOrder order = getById(orderId);
        if (order == null || !userId.equals(order.getUserId())) {
            throw new BizException(ErrorCode.ORDER_NOT_FOUND);
        }
        if (ST_PAID.equals(order.getOrderStatus()) || ST_REFUNDING.equals(order.getOrderStatus())
                || ST_REFUNDED.equals(order.getOrderStatus())) {
            throw new BizException(ErrorCode.ORDER_STATE_INVALID, "已支付订单不可取消");
        }
        if (ST_CLOSED.equals(order.getOrderStatus())) {
            return buildOrderVO(order, listItems(orderId), fetchSnapshot(order.getEventId()));
        }
        if (!ST_PENDING_PAYMENT.equals(order.getOrderStatus())) {
            throw new BizException(ErrorCode.ORDER_STATE_INVALID);
        }
        closeOrderOnCancel(orderId);
        return buildOrderVO(getById(orderId), listItems(orderId), fetchSnapshot(order.getEventId()));
    }

    private void closeOrderOnCancel(Long orderId) {
        transactionTemplate.executeWithoutResult(status -> {
            TicketOrder order = getById(orderId);
            if (order == null || !ST_PENDING_PAYMENT.equals(order.getOrderStatus())) {
                return;
            }
            LocalDateTime now = TimeUtils.nowUtc();
            int updated = baseMapper.update(null, new LambdaUpdateWrapper<TicketOrder>()
                    .eq(TicketOrder::getId, orderId)
                    .eq(TicketOrder::getOrderStatus, ST_PENDING_PAYMENT)
                    .set(TicketOrder::getOrderStatus, ST_CLOSED)
                    .set(TicketOrder::getClosedTime, now)
                    .set(TicketOrder::getCloseReason, "USER_CANCEL")
                    .set(TicketOrder::getUpdateTime, now));
            if (updated == 0) {
                return;
            }
            releaseVoucher(order.getVoucherId(), orderId, REDEMPTION_LOCKED, now);
            appendOrderClosedEvent(getById(orderId), now);
        });
    }

    @Override
    public VoucherValidateVO validateVoucher(Long userId, VoucherValidateDTO dto) {
        BigDecimal amount = dto == null || dto.getAmount() == null ? BigDecimal.ZERO : dto.getAmount();
        VoucherEvaluation evaluation = dto == null ? VoucherEvaluation.invalid("请求参数不完整")
                : evaluateVoucher(dto.getCode(), dto.getEventId(), amount, userId, TimeUtils.nowUtc());
        VoucherValidateVO vo = new VoucherValidateVO();
        vo.setValid(evaluation.valid);
        vo.setMessage(evaluation.message);
        if (evaluation.voucher != null) {
            vo.setCode(evaluation.voucher.getCode());
            vo.setName(evaluation.voucher.getName());
            vo.setDiscountType(evaluation.voucher.getDiscountType());
            vo.setDiscountValue(evaluation.voucher.getDiscountValue());
            vo.setMinSpendAmount(evaluation.voucher.getMinSpendAmount());
        }
        vo.setDiscountAmount(evaluation.valid ? evaluation.discountAmount : BigDecimal.ZERO);
        return vo;
    }

    private VoucherEvaluation evaluateVoucher(String rawCode, Long eventId, BigDecimal totalAmount, Long userId,
                                              LocalDateTime now) {
        if (!StringUtils.hasText(rawCode)) {
            return VoucherEvaluation.invalid("请输入优惠码");
        }
        String code = rawCode.trim().toUpperCase();
        Voucher voucher = voucherMapper.selectOne(new LambdaQueryWrapper<Voucher>()
                .eq(Voucher::getCode, code), false);
        if (voucher == null) {
            return VoucherEvaluation.invalid("优惠码不存在");
        }
        if (!VOUCHER_ACTIVE.equals(voucher.getVoucherStatus())) {
            return VoucherEvaluation.invalid("优惠码已停用");
        }
        if (voucher.getValidFrom() != null && now.isBefore(voucher.getValidFrom())) {
            return VoucherEvaluation.invalid("优惠码尚未生效");
        }
        if (voucher.getValidTo() != null && now.isAfter(voucher.getValidTo())) {
            return VoucherEvaluation.invalid("优惠码已过期");
        }
        if (voucher.getScopeEventId() != null && !voucher.getScopeEventId().equals(eventId)) {
            return VoucherEvaluation.invalid("该优惠码不适用于当前活动");
        }
        int totalQuota = valueOrZero(voucher.getTotalQuota());
        int usedCount = valueOrZero(voucher.getUsedCount());
        if (usedCount >= totalQuota) {
            return VoucherEvaluation.invalid("优惠码已被领完");
        }
        int perUserLimit = voucher.getPerUserLimit() == null ? 1 : voucher.getPerUserLimit();
        Long usedByUser = voucherRedemptionMapper.selectCount(new LambdaQueryWrapper<VoucherRedemption>()
                .eq(VoucherRedemption::getUserId, userId)
                .eq(VoucherRedemption::getVoucherId, voucher.getId())
                .in(VoucherRedemption::getRedemptionStatus, List.of(REDEMPTION_LOCKED, REDEMPTION_USED)));
        if (usedByUser != null && usedByUser >= perUserLimit) {
            return VoucherEvaluation.invalid("已达到每人使用上限");
        }
        BigDecimal minSpend = voucher.getMinSpendAmount() == null ? BigDecimal.ZERO : voucher.getMinSpendAmount();
        if (totalAmount.compareTo(minSpend) < 0) {
            return VoucherEvaluation.invalid("未达到优惠码使用门槛（满 " + minSpend.toPlainString() + " 元可用）");
        }
        BigDecimal discount = computeDiscount(voucher, totalAmount);
        return VoucherEvaluation.valid(voucher, discount);
    }

    private BigDecimal computeDiscount(Voucher voucher, BigDecimal totalAmount) {
        return com.eventbooking.order.voucher.util.VoucherCalculator.calculate(
                voucher.getDiscountType(), voucher.getDiscountValue(),
                voucher.getMaxDiscountAmount(), totalAmount);
    }

    @Override
    public void closeExpiredOrders() {
        LocalDateTime now = TimeUtils.nowUtc();
        List<TicketOrder> expired = list(new LambdaQueryWrapper<TicketOrder>()
                .eq(TicketOrder::getOrderStatus, ST_PENDING_PAYMENT)
                .lt(TicketOrder::getExpireTime, now)
                .orderByAsc(TicketOrder::getExpireTime)
                .last("LIMIT 100"));
        for (TicketOrder candidate : expired) {
            try {
                transactionTemplate.executeWithoutResult(status -> {
                    TicketOrder order = getById(candidate.getId());
                    if (order == null || !ST_PENDING_PAYMENT.equals(order.getOrderStatus())) {
                        return;
                    }
                    if (order.getExpireTime() != null && !order.getExpireTime().isBefore(now)) {
                        return;
                    }
                    LocalDateTime closeTime = TimeUtils.nowUtc();
                    int updated = baseMapper.update(null, new LambdaUpdateWrapper<TicketOrder>()
                            .eq(TicketOrder::getId, order.getId())
                            .eq(TicketOrder::getOrderStatus, ST_PENDING_PAYMENT)
                            .set(TicketOrder::getOrderStatus, ST_CLOSED)
                            .set(TicketOrder::getClosedTime, closeTime)
                            .set(TicketOrder::getCloseReason, "PAY_TIMEOUT")
                            .set(TicketOrder::getUpdateTime, closeTime));
                    if (updated == 0) {
                        return;
                    }
                    releaseVoucher(order.getVoucherId(), order.getId(), REDEMPTION_LOCKED, closeTime);
                    appendOrderClosedEvent(getById(order.getId()), closeTime);
                    log.info("订单超时关闭 orderNo={}", order.getOrderNo());
                });
            } catch (Exception e) {
                log.error("超时关单异常 orderId={}", candidate.getId(), e);
            }
        }
    }

    @Override
    public void reconcilePendingOrders() {
        LocalDateTime threshold = TimeUtils.nowUtc().minusMinutes(Math.max(1, payTimeoutMinutes));
        List<TicketOrder> pending = list(new LambdaQueryWrapper<TicketOrder>()
                .in(TicketOrder::getOrderStatus, List.of(ST_INIT, ST_RESERVING))
                .lt(TicketOrder::getCreateTime, threshold)
                .orderByAsc(TicketOrder::getId)
                .last("LIMIT 50"));
        for (TicketOrder order : pending) {
            try {
                ReservationOrderDTO reservation = ResultUtils.requireOk(
                        stockReservationClient.getByOrderNo(order.getOrderNo()));
                boolean hasActiveReservation = false;
                if (reservation != null && reservation.getReservations() != null) {
                    for (ReservationItemDTO item : reservation.getReservations()) {
                        if ("RESERVED".equals(item.getReservationStatus())
                                || "CONFIRMED".equals(item.getReservationStatus())) {
                            hasActiveReservation = true;
                            break;
                        }
                    }
                }
                if (!hasActiveReservation) {
                    closeUnpaidOrder(order.getId(), "STOCK_UNAVAILABLE", true);
                    log.info("核对未完成预占订单并关闭 orderNo={}", order.getOrderNo());
                } else {
                    log.warn("订单长期处于 {} 状态但存在有效预占，需人工核对 orderNo={}",
                            order.getOrderStatus(), order.getOrderNo());
                }
            } catch (Exception e) {
                log.warn("核对未完成预占订单异常 orderNo={}", order.getOrderNo(), e);
            }
        }
    }

    @Override
    public void forceExpireForDev(Long orderId) {
        TicketOrder order = getById(orderId);
        if (order == null) {
            throw new BizException(ErrorCode.ORDER_NOT_FOUND);
        }
        LocalDateTime now = TimeUtils.nowUtc();
        baseMapper.update(null, new LambdaUpdateWrapper<TicketOrder>()
                .eq(TicketOrder::getId, orderId)
                .in(TicketOrder::getOrderStatus, List.of(ST_INIT, ST_RESERVING, ST_PENDING_PAYMENT))
                .set(TicketOrder::getExpireTime, now.minusSeconds(1))
                .set(TicketOrder::getUpdateTime, now));
    }

    private OrderVO buildOrderVO(TicketOrder order, List<OrderItem> items, EventSnapshotDTO snapshot) {
        return buildOrderVO(order, items, snapshot, null);
    }

    private OrderVO buildOrderVO(TicketOrder order, List<OrderItem> items, EventSnapshotDTO snapshot,
                                 List<ReservedItemDTO> reservedItems) {
        OrderVO vo = new OrderVO();
        vo.setId(order.getId());
        vo.setOrderNo(order.getOrderNo());
        String externalStatus = toExternalStatus(order.getOrderStatus());
        vo.setOrderStatus(externalStatus);
        boolean canPay = ST_PENDING_PAYMENT.equals(order.getOrderStatus())
                && (order.getExpireTime() == null || order.getExpireTime().isAfter(TimeUtils.nowUtc()));
        vo.setCanPay(canPay);
        vo.setCloseReason(order.getCloseReason());
        vo.setEventId(order.getEventId());
        if (snapshot != null) {
            vo.setEventTitle(snapshot.getTitle());
            vo.setCoverUrl(snapshot.getCoverUrl());
            vo.setVenueName(snapshot.getVenueName());
            vo.setStartTime(snapshot.getStartTime());
            vo.setEndTime(snapshot.getEndTime());
        }
        List<OrderItemVO> itemVOs = new ArrayList<>();
        if (items != null) {
            for (OrderItem item : items) {
                OrderItemVO itemVO = new OrderItemVO();
                itemVO.setTicketTypeId(item.getTicketTypeId());
                itemVO.setTicketTypeName(item.getTicketTypeName());
                itemVO.setQuantity(item.getQuantity());
                itemVO.setUnitAmount(item.getUnitAmount());
                itemVO.setSubtotalAmount(item.getSubtotalAmount());
                if (reservedItems != null) {
                    for (ReservedItemDTO reserved : reservedItems) {
                        if (item.getTicketTypeId().equals(reserved.getTicketTypeId())) {
                            itemVO.setTicketTypeName(reserved.getTicketTypeName());
                            itemVO.setUnitAmount(reserved.getUnitAmount());
                            itemVO.setSubtotalAmount(reserved.getSubtotalAmount());
                            break;
                        }
                    }
                }
                itemVOs.add(itemVO);
            }
        }
        vo.setItems(itemVOs);
        vo.setItemCount(order.getItemCount());
        vo.setTotalAmount(order.getTotalAmount());
        vo.setDiscountAmount(order.getDiscountAmount());
        vo.setPayableAmount(order.getPayableAmount());
        vo.setPaidAmount(order.getPaidAmount());
        vo.setCurrency(order.getCurrency());
        vo.setVoucherCode(order.getVoucherCode());
        vo.setExpireTime(order.getExpireTime());
        vo.setPaidTime(order.getPaidTime());
        vo.setClosedTime(order.getClosedTime());
        vo.setCreateTime(order.getCreateTime());
        return vo;
    }

    private String toExternalStatus(String internalStatus) {
        if (internalStatus == null) {
            return "PENDING_PAYMENT";
        }
        return switch (internalStatus) {
            case ST_INIT, ST_RESERVING, ST_PENDING_PAYMENT -> "PENDING_PAYMENT";
            case ST_PAID -> "PAID";
            case ST_CLOSED, ST_FAILED -> "CLOSED";
            case ST_REFUNDING -> "REFUNDING";
            case ST_REFUNDED -> "REFUNDED";
            default -> "PENDING_PAYMENT";
        };
    }

    private List<OrderItem> listItems(Long orderId) {
        return orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>()
                .eq(OrderItem::getOrderId, orderId)
                .orderByAsc(OrderItem::getId));
    }

    private Map<Long, List<OrderItem>> loadItemsByOrder(List<Long> orderIds) {
        Map<Long, List<OrderItem>> result = new LinkedHashMap<>();
        if (orderIds == null || orderIds.isEmpty()) {
            return result;
        }
        List<OrderItem> items = orderItemMapper.selectList(new LambdaQueryWrapper<OrderItem>()
                .in(OrderItem::getOrderId, orderIds)
                .orderByAsc(OrderItem::getId));
        for (OrderItem item : items) {
            result.computeIfAbsent(item.getOrderId(), key -> new ArrayList<>()).add(item);
        }
        return result;
    }

    private EventSnapshotDTO fetchSnapshot(Long eventId) {
        if (eventId == null) {
            return null;
        }
        Map<Long, EventSnapshotDTO> snapshots = fetchSnapshots(List.of(eventId));
        return snapshots.get(eventId);
    }

    private Map<Long, EventSnapshotDTO> fetchSnapshots(Collection<Long> eventIds) {
        Map<Long, EventSnapshotDTO> result = new HashMap<>();
        if (eventIds == null || eventIds.isEmpty()) {
            return result;
        }
        try {
            EventBatchQueryDTO query = new EventBatchQueryDTO();
            query.setEventIds(new ArrayList<>(eventIds));
            Result<List<EventSnapshotDTO>> response = eventClient.batchGetEventSnapshots(query);
            if (response != null && "OK".equals(response.getCode()) && response.getData() != null) {
                for (EventSnapshotDTO snapshot : response.getData()) {
                    result.put(snapshot.getId(), snapshot);
                }
            }
        } catch (Exception e) {
            log.warn("批量查询活动快照失败，订单视图省略活动信息", e);
        }
        return result;
    }

    private int normalizeLimit(Integer limit) {
        if (limit == null) {
            return 10;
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
        return startTime.atZone(java.time.ZoneOffset.UTC).withZoneSameInstant(DISPLAY_ZONE)
                .format(DISPLAY_FORMATTER);
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private int valueOrZero(Integer value) {
        return value == null ? 0 : value;
    }

    private static final class VoucherEvaluation {
        private final boolean valid;
        private final String message;
        private final Voucher voucher;
        private final BigDecimal discountAmount;

        private VoucherEvaluation(boolean valid, String message, Voucher voucher, BigDecimal discountAmount) {
            this.valid = valid;
            this.message = message;
            this.voucher = voucher;
            this.discountAmount = discountAmount;
        }

        private static VoucherEvaluation valid(Voucher voucher, BigDecimal discountAmount) {
            return new VoucherEvaluation(true, null, voucher, discountAmount);
        }

        private static VoucherEvaluation invalid(String message) {
            return new VoucherEvaluation(false, message, null, BigDecimal.ZERO);
        }
    }
}
