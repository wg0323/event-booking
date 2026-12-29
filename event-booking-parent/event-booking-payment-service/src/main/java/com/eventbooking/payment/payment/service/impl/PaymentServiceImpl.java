package com.eventbooking.payment.payment.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.eventbooking.api.payment.PaymentCreateDTO;
import com.eventbooking.api.payment.PaymentCreateResultDTO;
import com.eventbooking.api.payment.PaymentFailedEventDTO;
import com.eventbooking.api.payment.PaymentSucceededEventDTO;
import com.eventbooking.common.constant.EventMessageConstant;
import com.eventbooking.common.exception.BizException;
import com.eventbooking.common.exception.ErrorCode;
import com.eventbooking.common.util.TimeUtils;
import com.eventbooking.framework.outbox.service.OutboxService;
import com.eventbooking.payment.gateway.GatewayCreateResult;
import com.eventbooking.payment.gateway.GatewayPaymentRequest;
import com.eventbooking.payment.gateway.GatewayPaymentState;
import com.eventbooking.payment.gateway.PaymentGateway;
import com.eventbooking.payment.gateway.PaymentTransactionView;
import com.eventbooking.payment.gateway.VerifiedNotification;
import com.eventbooking.payment.payment.entity.PaymentTransaction;
import com.eventbooking.payment.payment.entity.PaymentWebhookEvent;
import com.eventbooking.payment.payment.mapper.PaymentTransactionMapper;
import com.eventbooking.payment.payment.mapper.PaymentWebhookEventMapper;
import com.eventbooking.payment.payment.service.PaymentService;
import com.eventbooking.payment.refund.service.RefundService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 支付单服务实现：Mock/真实适配器统一经 PaymentGateway，状态推进使用条件更新。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentServiceImpl extends ServiceImpl<PaymentTransactionMapper, PaymentTransaction>
        implements PaymentService {

    private static final String STATUS_CREATED = "CREATED";
    private static final String STATUS_PROCESSING = "PROCESSING";
    private static final String STATUS_SUCCEEDED = "SUCCEEDED";
    private static final String STATUS_FAILED = "FAILED";
    private static final String STATUS_REFUNDED = "REFUNDED";
    private static final Set<String> SUPPORTED_PROVIDERS = Set.of("WECHAT", "ALIPAY");
    private static final Set<String> SUPPORTED_EVENTS = Set.of(
            "PAYMENT_SUCCESS", "PAYMENT_FAILED", "REFUND_SUCCESS", "REFUND_FAILED");
    private static final Set<String> PENDING_STATUSES = Set.of(STATUS_CREATED, STATUS_PROCESSING);

    private final PaymentWebhookEventMapper webhookEventMapper;
    private final PaymentGateway paymentGateway;
    private final RefundService refundService;
    private final OutboxService outboxService;
    private final TransactionTemplate transactionTemplate;
    private final ObjectMapper objectMapper;

    @org.springframework.beans.factory.annotation.Value("${event-booking.payment.query-delay-seconds:10}")
    private long queryDelaySeconds;

    @Override
    public PaymentCreateResultDTO createPayment(PaymentCreateDTO dto) {
        validateCreate(dto);
        PaymentTransaction existing = getOne(new LambdaQueryWrapper<PaymentTransaction>()
                .eq(PaymentTransaction::getIdempotencyKey, dto.getIdempotencyKey()), false);
        if (existing != null) {
            return toResult(existing);
        }
        String provider = dto.getChannel().trim().toUpperCase();
        BigDecimal amount = dto.getAmount().setScale(2, RoundingMode.HALF_UP);
        String currency = StringUtils.hasText(dto.getCurrency()) ? dto.getCurrency().trim().toUpperCase() : "CNY";
        LocalDateTime now = TimeUtils.nowUtc();
        long id = IdWorker.getId();
        String paymentNo = "PAY" + id;
        PaymentTransaction transaction = new PaymentTransaction();
        transaction.setId(id);
        transaction.setPaymentNo(paymentNo);
        transaction.setOrderId(dto.getOrderId());
        transaction.setOrderNo(dto.getOrderNo());
        transaction.setUserId(dto.getUserId());
        transaction.setProvider(provider);
        transaction.setAmount(amount);
        transaction.setCurrency(currency);
        transaction.setPaymentStatus(STATUS_CREATED);
        transaction.setIdempotencyKey(dto.getIdempotencyKey());
        transaction.setExpireTime(dto.getExpireTime());
        transaction.setRefundedAmount(BigDecimal.ZERO);
        transaction.setCreateTime(now);
        transaction.setUpdateTime(now);
        try {
            save(transaction);
        } catch (DuplicateKeyException e) {
            PaymentTransaction duplicated = getOne(new LambdaQueryWrapper<PaymentTransaction>()
                    .eq(PaymentTransaction::getIdempotencyKey, dto.getIdempotencyKey()), false);
            if (duplicated != null) {
                return toResult(duplicated);
            }
            throw e;
        }
        if (amount.compareTo(BigDecimal.ZERO) == 0) {
            LocalDateTime paidTime = TimeUtils.nowUtc();
            update(null, new LambdaUpdateWrapper<PaymentTransaction>()
                    .eq(PaymentTransaction::getId, id)
                    .set(PaymentTransaction::getPaymentStatus, STATUS_SUCCEEDED)
                    .set(PaymentTransaction::getProviderPaymentId, "ZERO_" + paymentNo)
                    .set(PaymentTransaction::getPaidTime, paidTime)
                    .set(PaymentTransaction::getUpdateTime, paidTime));
            return toResult(getById(id));
        }
        try {
            GatewayCreateResult gatewayResult = paymentGateway.createPayment(provider, toGatewayRequest(transaction));
            String payloadJson = objectMapper.writeValueAsString(gatewayResult.getClientPayload() == null
                    ? Map.of() : gatewayResult.getClientPayload());
            LocalDateTime updatedTime = TimeUtils.nowUtc();
            update(null, new LambdaUpdateWrapper<PaymentTransaction>()
                    .eq(PaymentTransaction::getId, id)
                    .eq(PaymentTransaction::getPaymentStatus, STATUS_CREATED)
                    .set(PaymentTransaction::getPaymentStatus, STATUS_PROCESSING)
                    .set(PaymentTransaction::getProviderPaymentId, gatewayResult.getProviderTradeNo())
                    .set(PaymentTransaction::getClientPayload, payloadJson)
                    .set(PaymentTransaction::getUpdateTime, updatedTime));
            return toResult(getById(id));
        } catch (Exception e) {
            log.error("创建支付单调用渠道失败 paymentNo={} provider={}", paymentNo, provider, e);
            LocalDateTime failedTime = TimeUtils.nowUtc();
            update(null, new LambdaUpdateWrapper<PaymentTransaction>()
                    .eq(PaymentTransaction::getId, id)
                    .eq(PaymentTransaction::getPaymentStatus, STATUS_CREATED)
                    .set(PaymentTransaction::getPaymentStatus, STATUS_FAILED)
                    .set(PaymentTransaction::getFailureCode, "CREATE_PAYMENT_FAILED")
                    .set(PaymentTransaction::getUpdateTime, failedTime));
            throw new BizException(ErrorCode.REMOTE_SERVICE_ERROR, "支付渠道下单失败，请稍后重试");
        }
    }

    private void validateCreate(PaymentCreateDTO dto) {
        if (dto == null || dto.getOrderId() == null || !StringUtils.hasText(dto.getOrderNo())
                || dto.getUserId() == null || dto.getAmount() == null
                || !StringUtils.hasText(dto.getChannel()) || !StringUtils.hasText(dto.getIdempotencyKey())) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, "创建支付单参数不完整");
        }
        if (dto.getAmount().compareTo(BigDecimal.ZERO) < 0) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, "支付金额不能为负数");
        }
        if (!SUPPORTED_PROVIDERS.contains(dto.getChannel().trim().toUpperCase())) {
            throw new BizException(ErrorCode.PAYMENT_PROVIDER_UNSUPPORTED);
        }
    }

    @Override
    public void handleWebhook(String provider, Map<String, String> headers, String body) {
        String normalizedProvider = provider == null ? "" : provider.trim().toUpperCase();
        if (!SUPPORTED_PROVIDERS.contains(normalizedProvider)) {
            throw new BizException(ErrorCode.PAYMENT_PROVIDER_UNSUPPORTED);
        }
        VerifiedNotification notification = paymentGateway.verifyNotification(normalizedProvider, headers, body);
        notification.setProvider(normalizedProvider);
        if (!SUPPORTED_EVENTS.contains(notification.getEventType())) {
            throw new BizException(ErrorCode.PAYMENT_NOTIFICATION_INVALID, "不支持的支付通知事件类型");
        }
        PaymentWebhookEvent existing = webhookEventMapper.selectOne(new LambdaQueryWrapper<PaymentWebhookEvent>()
                .eq(PaymentWebhookEvent::getProvider, normalizedProvider)
                .eq(PaymentWebhookEvent::getProviderEventId, notification.getProviderEventId()), false);
        if (existing != null && !"FAILED".equals(existing.getProcessStatus())) {
            log.info("支付通知已处理，直接确认 provider={} eventId={} status={}",
                    normalizedProvider, notification.getProviderEventId(), existing.getProcessStatus());
            return;
        }
        LocalDateTime now = TimeUtils.nowUtc();
        PaymentWebhookEvent event = existing == null ? new PaymentWebhookEvent() : existing;
        if (existing == null) {
            event.setId(IdWorker.getId());
            event.setProvider(normalizedProvider);
            event.setProviderEventId(notification.getProviderEventId());
            event.setEventType(notification.getEventType());
            event.setPayload(body == null ? "" : body);
            event.setProcessStatus("RECEIVED");
            event.setCreateTime(now);
            event.setUpdateTime(now);
            try {
                webhookEventMapper.insert(event);
            } catch (DuplicateKeyException e) {
                log.info("支付通知并发重复到达，忽略 provider={} eventId={}",
                        normalizedProvider, notification.getProviderEventId());
                return;
            }
        } else {
            event.setProcessStatus("RECEIVED");
            event.setErrorMessage(null);
            event.setUpdateTime(now);
            webhookEventMapper.updateById(event);
        }
        String outcome;
        try {
            if (notification.getEventType().startsWith("PAYMENT_")) {
                outcome = processPaymentNotification(notification);
            } else {
                outcome = refundService.applyRefundNotification(notification);
            }
        } catch (Exception e) {
            log.error("支付通知处理异常 provider={} eventId={} eventType={}",
                    normalizedProvider, notification.getProviderEventId(), notification.getEventType(), e);
            markEvent(event, "FAILED", truncate(e.getMessage(), 500));
            throw e;
        }
        if (outcome.startsWith("FAILED")) {
            markEvent(event, "FAILED", truncate(outcome, 500));
        } else if (outcome.startsWith("IGNORED")) {
            markEvent(event, "IGNORED", truncate(outcome, 500));
        } else {
            markEvent(event, "PROCESSED", null);
        }
    }

    private void markEvent(PaymentWebhookEvent event, String status, String errorMessage) {
        event.setProcessStatus(status);
        event.setErrorMessage(errorMessage);
        event.setUpdateTime(TimeUtils.nowUtc());
        webhookEventMapper.updateById(event);
    }

    private String processPaymentNotification(VerifiedNotification notification) {
        String outcome = transactionTemplate.execute(status -> {
            PaymentTransaction transaction = findByPaymentNo(notification.getPaymentNo());
            if (transaction == null) {
                return "FAILED:payment not found";
            }
            if (!transaction.getProvider().equals(notification.getProvider())) {
                return "FAILED:provider mismatch";
            }
            if ("PAYMENT_FAILED".equals(notification.getEventType())) {
                return applyFailed(transaction, "CHANNEL_PAYMENT_FAILED", notification.getOccurredTime());
            }
            if (notification.getAmount() == null || notification.getAmount().compareTo(transaction.getAmount()) != 0) {
                return "FAILED:amount mismatch";
            }
            String notificationCurrency = notification.getCurrency() == null
                    ? "" : notification.getCurrency().trim().toUpperCase();
            if (!notificationCurrency.equals(transaction.getCurrency())) {
                return "FAILED:currency mismatch";
            }
            return applySucceeded(transaction, notification.getProviderPaymentId(),
                    notification.getOccurredTime());
        });
        return outcome == null ? "IGNORED:empty" : outcome;
    }

    private String applySucceeded(PaymentTransaction transaction, String providerPaymentId,
                                  LocalDateTime paidTime) {
        if (STATUS_SUCCEEDED.equals(transaction.getPaymentStatus())
                || STATUS_REFUNDED.equals(transaction.getPaymentStatus())) {
            return "IGNORED:already succeeded";
        }
        if (!PENDING_STATUSES.contains(transaction.getPaymentStatus())) {
            return "IGNORED:terminal " + transaction.getPaymentStatus();
        }
        LocalDateTime effectivePaidTime = paidTime == null ? TimeUtils.nowUtc() : paidTime;
        String effectiveProviderPaymentId = providerPaymentId;
        if (!StringUtils.hasText(effectiveProviderPaymentId)) {
            effectiveProviderPaymentId = "MOCK_" + transaction.getPaymentNo();
        }
        int updated = baseMapper.update(null, new LambdaUpdateWrapper<PaymentTransaction>()
                .eq(PaymentTransaction::getId, transaction.getId())
                .in(PaymentTransaction::getPaymentStatus, PENDING_STATUSES)
                .set(PaymentTransaction::getPaymentStatus, STATUS_SUCCEEDED)
                .set(PaymentTransaction::getProviderPaymentId, effectiveProviderPaymentId)
                .set(PaymentTransaction::getPaidTime, effectivePaidTime)
                .set(PaymentTransaction::getFailureCode, null)
                .set(PaymentTransaction::getUpdateTime, TimeUtils.nowUtc()));
        if (updated == 0) {
            return "IGNORED:status raced";
        }
        PaymentSucceededEventDTO event = new PaymentSucceededEventDTO();
        event.setPaymentNo(transaction.getPaymentNo());
        event.setOrderId(transaction.getOrderId());
        event.setOrderNo(transaction.getOrderNo());
        event.setUserId(transaction.getUserId());
        event.setAmount(transaction.getAmount());
        event.setCurrency(transaction.getCurrency());
        event.setProvider(transaction.getProvider());
        event.setProviderPaymentId(effectiveProviderPaymentId);
        event.setPaidTime(effectivePaidTime);
        outboxService.append("PAYMENT", transaction.getPaymentNo(),
                EventMessageConstant.EVENT_PAYMENT_SUCCEEDED, event);
        log.info("支付成功入账 paymentNo={} orderNo={} amount={}",
                transaction.getPaymentNo(), transaction.getOrderNo(), transaction.getAmount());
        return "PROCESSED";
    }

    private String applyFailed(PaymentTransaction transaction, String failureCode, LocalDateTime failedTime) {
        if (STATUS_SUCCEEDED.equals(transaction.getPaymentStatus())
                || STATUS_REFUNDED.equals(transaction.getPaymentStatus())) {
            return "IGNORED:late failure after success";
        }
        if (STATUS_FAILED.equals(transaction.getPaymentStatus())) {
            return "IGNORED:already failed";
        }
        if (!PENDING_STATUSES.contains(transaction.getPaymentStatus())) {
            return "IGNORED:terminal " + transaction.getPaymentStatus();
        }
        int updated = baseMapper.update(null, new LambdaUpdateWrapper<PaymentTransaction>()
                .eq(PaymentTransaction::getId, transaction.getId())
                .in(PaymentTransaction::getPaymentStatus, PENDING_STATUSES)
                .set(PaymentTransaction::getPaymentStatus, STATUS_FAILED)
                .set(PaymentTransaction::getFailureCode, failureCode)
                .set(PaymentTransaction::getUpdateTime, TimeUtils.nowUtc()));
        if (updated == 0) {
            return "IGNORED:status raced";
        }
        PaymentFailedEventDTO event = new PaymentFailedEventDTO();
        event.setPaymentNo(transaction.getPaymentNo());
        event.setOrderId(transaction.getOrderId());
        event.setOrderNo(transaction.getOrderNo());
        event.setUserId(transaction.getUserId());
        event.setFailureCode(failureCode);
        event.setFailedTime(failedTime == null ? TimeUtils.nowUtc() : failedTime);
        outboxService.append("PAYMENT", transaction.getPaymentNo(),
                EventMessageConstant.EVENT_PAYMENT_FAILED, event);
        log.info("支付失败记录 paymentNo={} orderNo={} code={}",
                transaction.getPaymentNo(), transaction.getOrderNo(), failureCode);
        return "PROCESSED";
    }

    @Override
    public void syncPendingPayments() {
        LocalDateTime threshold = TimeUtils.nowUtc().minusSeconds(Math.max(1, queryDelaySeconds));
        List<PaymentTransaction> pending = list(new LambdaQueryWrapper<PaymentTransaction>()
                .in(PaymentTransaction::getPaymentStatus, PENDING_STATUSES)
                .le(PaymentTransaction::getCreateTime, threshold)
                .orderByAsc(PaymentTransaction::getId)
                .last("LIMIT 20"));
        for (PaymentTransaction transaction : pending) {
            try {
                GatewayPaymentState state = paymentGateway.queryPayment(toView(transaction));
                if (state == GatewayPaymentState.SUCCESS) {
                    transactionTemplate.executeWithoutResult(status -> {
                        PaymentTransaction latest = getById(transaction.getId());
                        if (latest == null || !PENDING_STATUSES.contains(latest.getPaymentStatus())) {
                            return;
                        }
                        String tradeNo = paymentGateway.isMock()
                                ? (StringUtils.hasText(latest.getProviderPaymentId())
                                ? latest.getProviderPaymentId() : "MOCK_" + latest.getPaymentNo())
                                : latest.getProviderPaymentId();
                        applySucceeded(latest, tradeNo, TimeUtils.nowUtc());
                    });
                } else if (state == GatewayPaymentState.FAIL) {
                    transactionTemplate.executeWithoutResult(status -> {
                        PaymentTransaction latest = getById(transaction.getId());
                        if (latest == null) {
                            return;
                        }
                        applyFailed(latest, "CHANNEL_QUERY_FAILED", TimeUtils.nowUtc());
                    });
                }
            } catch (Exception e) {
                log.warn("支付主动查单异常 paymentNo={}", transaction.getPaymentNo(), e);
            }
        }
    }

    @Override
    public PaymentTransaction findByPaymentNo(String paymentNo) {
        if (!StringUtils.hasText(paymentNo)) {
            return null;
        }
        return getOne(new LambdaQueryWrapper<PaymentTransaction>()
                .eq(PaymentTransaction::getPaymentNo, paymentNo), false);
    }

    private PaymentCreateResultDTO toResult(PaymentTransaction transaction) {
        PaymentCreateResultDTO result = new PaymentCreateResultDTO();
        result.setPaymentNo(transaction.getPaymentNo());
        result.setOrderId(transaction.getOrderId());
        result.setProvider(transaction.getProvider());
        result.setPaymentStatus(transaction.getPaymentStatus());
        result.setAmount(transaction.getAmount());
        result.setCurrency(transaction.getCurrency());
        result.setProviderTradeNo(transaction.getProviderPaymentId());
        result.setMock(paymentGateway.isMock());
        Map<String, String> clientPayload = new LinkedHashMap<>();
        if (StringUtils.hasText(transaction.getClientPayload())) {
            try {
                clientPayload = objectMapper.readValue(transaction.getClientPayload(),
                        new TypeReference<Map<String, String>>() {
                        });
            } catch (Exception e) {
                log.warn("解析支付调起参数失败 paymentNo={}", transaction.getPaymentNo());
            }
        }
        result.setClientPayload(clientPayload);
        return result;
    }

    private GatewayPaymentRequest toGatewayRequest(PaymentTransaction transaction) {
        GatewayPaymentRequest request = new GatewayPaymentRequest();
        request.setPaymentNo(transaction.getPaymentNo());
        request.setOrderNo(transaction.getOrderNo());
        request.setUserId(transaction.getUserId());
        request.setAmount(transaction.getAmount());
        request.setCurrency(transaction.getCurrency());
        request.setDescription("活动门票订单 " + transaction.getOrderNo());
        request.setExpireTime(transaction.getExpireTime());
        return request;
    }

    private PaymentTransactionView toView(PaymentTransaction transaction) {
        PaymentTransactionView view = new PaymentTransactionView();
        view.setPaymentNo(transaction.getPaymentNo());
        view.setOrderNo(transaction.getOrderNo());
        view.setOrderId(transaction.getOrderId());
        view.setProvider(transaction.getProvider());
        view.setProviderPaymentId(transaction.getProviderPaymentId());
        view.setAmount(transaction.getAmount());
        view.setCurrency(transaction.getCurrency());
        view.setPaymentStatus(transaction.getPaymentStatus());
        return view;
    }

    private String truncate(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}
