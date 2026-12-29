package com.eventbooking.order.refund;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.eventbooking.api.catalog.EventClient;
import com.eventbooking.api.catalog.EventSnapshotDTO;
import com.eventbooking.api.notification.NotificationRequestDTO;
import com.eventbooking.api.order.OrderRefundedEventDTO;
import com.eventbooking.api.payment.RefundResultDTO;
import com.eventbooking.api.payment.RefundSubmitDTO;
import com.eventbooking.api.payment.RefundClient;
import com.eventbooking.api.ticketing.TicketRefundClient;
import com.eventbooking.api.ticketing.TicketRefundRequestDTO;
import com.eventbooking.api.ticketing.TicketRefundResultDTO;
import com.eventbooking.common.constant.EventMessageConstant;
import com.eventbooking.common.exception.BizException;
import com.eventbooking.common.util.ResultUtils;
import com.eventbooking.common.util.TimeUtils;
import com.eventbooking.framework.outbox.service.OutboxService;
import com.eventbooking.order.order.entity.TicketOrder;
import com.eventbooking.order.order.mapper.TicketOrderMapper;
import com.eventbooking.order.voucher.entity.VoucherRedemption;
import com.eventbooking.order.voucher.mapper.VoucherMapper;
import com.eventbooking.order.voucher.mapper.VoucherRedemptionMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 退款 Saga 业务动作 Bean（orderRefundSaga 各 ServiceTask 的实现）。
 */
@Slf4j
@Component("orderRefundAction")
@RequiredArgsConstructor
public class OrderRefundAction {

    private static final String ST_PAID = "PAID";
    private static final String ST_CLOSED = "CLOSED";
    private static final String ST_REFUNDING = "REFUNDING";
    private static final String ST_REFUNDED = "REFUNDED";
    private static final DateTimeFormatter DISPLAY_FORMATTER = DateTimeFormatter.ofPattern("M月d日 HH:mm");
    private static final java.time.ZoneId DISPLAY_ZONE = java.time.ZoneId.of("Asia/Shanghai");

    private final TicketOrderMapper ticketOrderMapper;
    private final VoucherMapper voucherMapper;
    private final VoucherRedemptionMapper voucherRedemptionMapper;
    private final RefundClient refundClient;
    private final TicketRefundClient ticketRefundClient;
    private final EventClient eventClient;
    private final OutboxService outboxService;
    private final TransactionTemplate transactionTemplate;

    public boolean markOrderRefunding(Map<String, Object> params) {
        Long orderId = longValue(params.get("orderId"));
        String refundNo = stringValue(params.get("refundNo"));
        if (orderId == null) {
            throw new IllegalArgumentException("退款 Saga 缺少 orderId");
        }
        transactionTemplate.executeWithoutResult(status -> {
            TicketOrder order = ticketOrderMapper.selectById(orderId);
            if (order == null) {
                throw new IllegalStateException("退款订单不存在 orderId=" + orderId);
            }
            if (ST_REFUNDING.equals(order.getOrderStatus()) || ST_REFUNDED.equals(order.getOrderStatus())) {
                return;
            }
            if (!ST_PAID.equals(order.getOrderStatus()) && !ST_CLOSED.equals(order.getOrderStatus())) {
                throw new IllegalStateException("订单状态不允许退款 orderStatus=" + order.getOrderStatus());
            }
            LocalDateTime now = TimeUtils.nowUtc();
            int updated = ticketOrderMapper.update(null, new LambdaUpdateWrapper<TicketOrder>()
                    .eq(TicketOrder::getId, orderId)
                    .in(TicketOrder::getOrderStatus, List.of(ST_PAID, ST_CLOSED))
                    .set(TicketOrder::getOrderStatus, ST_REFUNDING)
                    .set(TicketOrder::getUpdateTime, now));
            if (updated == 0) {
                TicketOrder latest = ticketOrderMapper.selectById(orderId);
                if (latest == null || (!ST_REFUNDING.equals(latest.getOrderStatus())
                        && !ST_REFUNDED.equals(latest.getOrderStatus()))) {
                    throw new IllegalStateException("订单状态已变化，无法标记退款中");
                }
            }
        });
        log.info("退款 Saga 步骤 MarkOrderRefunding 完成 orderId={} refundNo={}", orderId, refundNo);
        return true;
    }

    public boolean compensateMarkOrderRefunding(Map<String, Object> params) {
        Long orderId = longValue(params.get("orderId"));
        String refundNo = stringValue(params.get("refundNo"));
        boolean refundSucceeded = false;
        try {
            RefundResultDTO refund = ResultUtils.requireOk(refundClient.getRefund(refundNo));
            refundSucceeded = refund != null && "SUCCEEDED".equals(refund.getRefundStatus());
        } catch (Exception e) {
            log.warn("补偿查询退款单失败，按未退款成功处理 orderId={} refundNo={} reason={}",
                    orderId, refundNo, e.getMessage());
        }
        if (refundSucceeded) {
            log.warn("退款已成功（pivot 之后），跳过订单状态回滚 orderId={} refundNo={}", orderId, refundNo);
            return true;
        }
        EventSnapshotDTO snapshot = fetchSnapshot(longValue(params.get("eventId")));
        transactionTemplate.executeWithoutResult(status -> {
            TicketOrder order = ticketOrderMapper.selectById(orderId);
            if (order == null || ST_REFUNDED.equals(order.getOrderStatus())
                    || ST_PAID.equals(order.getOrderStatus())) {
                return;
            }
            if (!ST_REFUNDING.equals(order.getOrderStatus())) {
                return;
            }
            String restoreStatus = StringUtils.hasText(order.getCloseReason()) ? ST_CLOSED : ST_PAID;
            LocalDateTime now = TimeUtils.nowUtc();
            int updated = ticketOrderMapper.update(null, new LambdaUpdateWrapper<TicketOrder>()
                    .eq(TicketOrder::getId, orderId)
                    .eq(TicketOrder::getOrderStatus, ST_REFUNDING)
                    .set(TicketOrder::getOrderStatus, restoreStatus)
                    .set(TicketOrder::getUpdateTime, now));
            if (updated == 0) {
                return;
            }
            Long userId = longValue(params.get("userId"));
            if (userId == null) {
                userId = order.getUserId();
            }
            Map<String, String> variables = new LinkedHashMap<>();
            variables.put("eventTitle", snapshot == null ? "" : nullToEmpty(snapshot.getTitle()));
            variables.put("orderNo", order.getOrderNo());
            variables.put("refundNo", nullToEmpty(refundNo));
            variables.put("amount", nullToEmpty(stringValue(params.get("amount"))));
            NotificationRequestDTO request = new NotificationRequestDTO();
            request.setUserId(userId);
            request.setNotificationType("REFUND_FAILED");
            request.setTemplateCode("REFUND_FAILED");
            request.setTargetType("ORDER");
            request.setTargetId(orderId);
            request.setRoutePath("/orders/" + orderId);
            request.setDedupeKey("REFUND_FAILED:" + refundNo);
            request.setVariables(variables);
            outboxService.append("NOTIFICATION", String.valueOf(userId),
                    EventMessageConstant.EVENT_NOTIFICATION_REQUEST, request);
        });
        log.warn("退款 Saga 补偿完成，订单状态已回退 orderId={} refundNo={}", orderId, refundNo);
        return true;
    }

    public boolean submitRefund(Map<String, Object> params) {
        RefundSubmitDTO dto = new RefundSubmitDTO();
        dto.setRefundNo(stringValue(params.get("refundNo")));
        dto.setOrderId(longValue(params.get("orderId")));
        dto.setOrderNo(stringValue(params.get("orderNo")));
        dto.setAmount(new BigDecimal(stringValue(params.get("amount"))));
        dto.setCurrency(stringValue(params.get("currency")));
        dto.setReasonCode(stringValue(params.get("reasonCode")));
        dto.setRequestedBy(stringValue(params.get("requestedBy")));
        RefundResultDTO result = ResultUtils.requireOk(refundClient.submitRefund(dto));
        log.info("退款 Saga 步骤 SubmitRefund 完成 refundNo={} status={}",
                dto.getRefundNo(), result == null ? null : result.getRefundStatus());
        return true;
    }

    public boolean waitRefundSuccess(Map<String, Object> params) {
        String refundNo = stringValue(params.get("refundNo"));
        int maxAttempts = 5;
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            RefundResultDTO result = ResultUtils.requireOk(refundClient.getRefund(refundNo));
            String status = result == null ? null : result.getRefundStatus();
            if ("SUCCEEDED".equals(status)) {
                log.info("退款 Saga 步骤 WaitRefundSuccess 成功 refundNo={}", refundNo);
                return true;
            }
            if ("FAILED".equals(status)) {
                throw new IllegalStateException("渠道退款失败 refundNo=" + refundNo);
            }
            if (attempt < maxAttempts) {
                try {
                    Thread.sleep(800L);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException("等待退款结果被中断");
                }
            }
        }
        throw new IllegalStateException("退款尚未成功，超过轮询次数 refundNo=" + refundNo);
    }

    public boolean voidTicketsAndReturnStock(Map<String, Object> params) {
        TicketRefundRequestDTO request = new TicketRefundRequestDTO();
        request.setOrderId(longValue(params.get("orderId")));
        request.setOrderNo(stringValue(params.get("orderNo")));
        request.setRefundNo(stringValue(params.get("refundNo")));
        TicketRefundResultDTO result = ResultUtils.requireOk(ticketRefundClient.voidAndReturnStock(request));
        if (result == null || !Boolean.TRUE.equals(result.getProcessed())) {
            throw new IllegalStateException("票券作废与库存回库未完成 refundNo=" + request.getRefundNo());
        }
        log.info("退款 Saga 步骤 VoidTicketsAndReturnStock 完成 refundNo={} stockReturned={}",
                request.getRefundNo(), result.getIsStockReturned());
        return true;
    }

    public boolean markOrderRefunded(Map<String, Object> params) {
        Long orderId = longValue(params.get("orderId"));
        String refundNo = stringValue(params.get("refundNo"));
        EventSnapshotDTO snapshot = fetchSnapshot(longValue(params.get("eventId")));
        transactionTemplate.executeWithoutResult(status -> {
            TicketOrder order = ticketOrderMapper.selectById(orderId);
            if (order == null) {
                throw new IllegalStateException("退款订单不存在 orderId=" + orderId);
            }
            if (ST_REFUNDED.equals(order.getOrderStatus())) {
                return;
            }
            LocalDateTime now = TimeUtils.nowUtc();
            int updated = ticketOrderMapper.update(null, new LambdaUpdateWrapper<TicketOrder>()
                    .eq(TicketOrder::getId, orderId)
                    .eq(TicketOrder::getOrderStatus, ST_REFUNDING)
                    .set(TicketOrder::getOrderStatus, ST_REFUNDED)
                    .set(TicketOrder::getUpdateTime, now));
            if (updated == 0) {
                TicketOrder latest = ticketOrderMapper.selectById(orderId);
                if (latest == null || !ST_REFUNDED.equals(latest.getOrderStatus())) {
                    throw new IllegalStateException("订单状态已变化，无法标记已退款");
                }
                return;
            }
            releaseVoucher(order.getVoucherId(), orderId, now);
            BigDecimal refundAmount = new BigDecimal(stringValue(params.get("amount")));
            OrderRefundedEventDTO refundedEvent = new OrderRefundedEventDTO();
            refundedEvent.setOrderId(order.getId());
            refundedEvent.setOrderNo(order.getOrderNo());
            refundedEvent.setUserId(order.getUserId());
            refundedEvent.setEventId(order.getEventId());
            refundedEvent.setRefundNo(refundNo);
            refundedEvent.setRefundAmount(refundAmount);
            refundedEvent.setCurrency(order.getCurrency());
            refundedEvent.setRefundedTime(now);
            outboxService.append("ORDER", String.valueOf(order.getId()),
                    EventMessageConstant.EVENT_ORDER_REFUNDED, refundedEvent);
            Map<String, String> variables = new LinkedHashMap<>();
            variables.put("eventTitle", snapshot == null ? "" : nullToEmpty(snapshot.getTitle()));
            variables.put("orderNo", order.getOrderNo());
            variables.put("refundNo", nullToEmpty(refundNo));
            variables.put("amount", refundAmount.toPlainString());
            NotificationRequestDTO request = new NotificationRequestDTO();
            request.setUserId(order.getUserId());
            request.setNotificationType("REFUND_SUCCEEDED");
            request.setTemplateCode("REFUND_SUCCEEDED");
            request.setTargetType("ORDER");
            request.setTargetId(orderId);
            request.setRoutePath("/orders/" + orderId);
            request.setDedupeKey("REFUND_SUCCEEDED:" + refundNo);
            request.setVariables(variables);
            outboxService.append("NOTIFICATION", String.valueOf(order.getUserId()),
                    EventMessageConstant.EVENT_NOTIFICATION_REQUEST, request);
        });
        log.info("退款 Saga 步骤 MarkOrderRefunded 完成 orderId={} refundNo={}", orderId, refundNo);
        return true;
    }

    private void releaseVoucher(Long voucherId, Long orderId, LocalDateTime now) {
        if (voucherId == null) {
            return;
        }
        int updated = voucherRedemptionMapper.update(null, new LambdaUpdateWrapper<VoucherRedemption>()
                .eq(VoucherRedemption::getVoucherId, voucherId)
                .eq(VoucherRedemption::getOrderId, orderId)
                .in(VoucherRedemption::getRedemptionStatus, List.of("USED", "LOCKED"))
                .set(VoucherRedemption::getRedemptionStatus, "RELEASED")
                .set(VoucherRedemption::getUpdateTime, now));
        if (updated > 0) {
            voucherMapper.update(null, new UpdateWrapper<com.eventbooking.order.voucher.entity.Voucher>()
                    .eq("id", voucherId)
                    .apply("used_count >= 1")
                    .setSql("used_count = used_count - 1")
                    .set("update_time", now));
        }
    }

    private EventSnapshotDTO fetchSnapshot(Long eventId) {
        if (eventId == null) {
            return null;
        }
        try {
            return ResultUtils.requireOk(eventClient.getEventSnapshot(eventId));
        } catch (Exception e) {
            log.warn("退款 Saga 查询活动快照失败，通知省略活动信息 eventId={}", eventId);
            return null;
        }
    }

    private Long longValue(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        String text = String.valueOf(value).trim();
        return text.isEmpty() ? null : Long.valueOf(text);
    }

    private String stringValue(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private String formatStartTime(LocalDateTime startTime) {
        if (startTime == null) {
            return "";
        }
        return startTime.atZone(java.time.ZoneOffset.UTC).withZoneSameInstant(DISPLAY_ZONE)
                .format(DISPLAY_FORMATTER);
    }
}
