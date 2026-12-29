package com.eventbooking.payment.refund.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.eventbooking.api.payment.RefundResultDTO;
import com.eventbooking.api.payment.RefundSubmitDTO;
import com.eventbooking.common.exception.BizException;
import com.eventbooking.common.exception.ErrorCode;
import com.eventbooking.common.util.TimeUtils;
import com.eventbooking.payment.gateway.GatewayRefundResult;
import com.eventbooking.payment.gateway.PaymentGateway;
import com.eventbooking.payment.gateway.PaymentTransactionView;
import com.eventbooking.payment.gateway.VerifiedNotification;
import com.eventbooking.payment.payment.entity.PaymentTransaction;
import com.eventbooking.payment.payment.mapper.PaymentTransactionMapper;
import com.eventbooking.payment.refund.entity.RefundRecord;
import com.eventbooking.payment.refund.mapper.RefundRecordMapper;
import com.eventbooking.payment.refund.service.RefundService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

/**
 * 退款服务实现：可退金额校验、幂等建单、渠道提交/查询与结果落库。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RefundServiceImpl extends ServiceImpl<RefundRecordMapper, RefundRecord> implements RefundService {

    private static final String STATUS_PENDING = "PENDING";
    private static final String STATUS_PROCESSING = "PROCESSING";
    private static final String STATUS_SUCCEEDED = "SUCCEEDED";
    private static final String STATUS_FAILED = "FAILED";
    private static final Set<String> ACTIVE_REFUND_STATUSES = Set.of(STATUS_PENDING, STATUS_PROCESSING);
    private static final Set<String> TERMINAL_REFUND_STATUSES = Set.of(STATUS_SUCCEEDED, STATUS_FAILED);
    private static final String PAYMENT_STATUS_REFUNDED = "REFUNDED";
    private static final String PAYMENT_STATUS_SUCCEEDED = "SUCCEEDED";

    private final PaymentTransactionMapper paymentTransactionMapper;
    private final PaymentGateway paymentGateway;
    private final TransactionTemplate transactionTemplate;

    @Value("${event-booking.payment.refund-query-delay-seconds:10}")
    private long refundQueryDelaySeconds;

    @Override
    public RefundResultDTO submitRefund(RefundSubmitDTO dto) {
        validateSubmit(dto);
        RefundRecord existing = findByRefundNo(dto.getRefundNo());
        if (existing != null) {
            return toResult(existing);
        }
        PaymentTransaction payment = findRefundablePayment(dto.getOrderId());
        if (payment == null) {
            throw new BizException(ErrorCode.PAYMENT_NOT_FOUND, "订单无成功支付记录，无法退款");
        }
        BigDecimal amount = dto.getAmount().setScale(2, RoundingMode.HALF_UP);
        String currency = StringUtils.hasText(dto.getCurrency())
                ? dto.getCurrency().trim().toUpperCase() : payment.getCurrency();
        if (!payment.getCurrency().equals(currency)) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, "退款币种与支付单不一致");
        }
        BigDecimal refundable = calculateRefundable(payment);
        if (amount.compareTo(refundable) > 0) {
            throw new BizException(ErrorCode.REFUND_AMOUNT_EXCEEDED,
                    "退款金额超过可退金额，可退 " + refundable.toPlainString());
        }
        LocalDateTime now = TimeUtils.nowUtc();
        RefundRecord record = new RefundRecord();
        record.setId(IdWorker.getId());
        record.setRefundNo(dto.getRefundNo());
        record.setOrderId(dto.getOrderId());
        record.setPaymentId(payment.getId());
        record.setAmount(amount);
        record.setCurrency(currency);
        record.setRefundStatus(STATUS_PENDING);
        record.setReasonCode(dto.getReasonCode());
        record.setRequestedBy(dto.getRequestedBy());
        record.setCreateTime(now);
        record.setUpdateTime(now);
        try {
            save(record);
        } catch (DuplicateKeyException e) {
            RefundRecord duplicated = findByRefundNo(dto.getRefundNo());
            if (duplicated != null) {
                return toResult(duplicated);
            }
            throw e;
        }
        try {
            GatewayRefundResult gatewayResult = paymentGateway.refund(toView(payment), amount,
                    dto.getRefundNo(), dto.getReasonCode());
            applyGatewayResult(record, gatewayResult);
        } catch (Exception e) {
            log.error("提交渠道退款失败 refundNo={} orderId={}", dto.getRefundNo(), dto.getOrderId(), e);
            markFailed(record, "REFUND_SUBMIT_FAILED");
            throw new BizException(ErrorCode.REMOTE_SERVICE_ERROR, "退款提交失败，请稍后重试");
        }
        return toResult(getById(record.getId()));
    }

    private void applyGatewayResult(RefundRecord record, GatewayRefundResult gatewayResult) {
        String status = normalizeGatewayStatus(gatewayResult == null ? null : gatewayResult.getStatus());
        LocalDateTime now = TimeUtils.nowUtc();
        if (STATUS_SUCCEEDED.equals(status)) {
            transactionTemplate.executeWithoutResult(tx -> {
                int updated = baseMapper.update(null, new LambdaUpdateWrapper<RefundRecord>()
                        .eq(RefundRecord::getId, record.getId())
                        .in(RefundRecord::getRefundStatus, ACTIVE_REFUND_STATUSES)
                        .set(RefundRecord::getRefundStatus, STATUS_SUCCEEDED)
                        .set(RefundRecord::getProviderRefundId, gatewayResult.getProviderRefundId())
                        .set(RefundRecord::getFinishedTime, now)
                        .set(RefundRecord::getUpdateTime, now));
                if (updated > 0) {
                    markPaymentRefunded(record.getPaymentId(), record.getAmount(), now);
                }
            });
        } else if (STATUS_FAILED.equals(status)) {
            baseMapper.update(null, new LambdaUpdateWrapper<RefundRecord>()
                    .eq(RefundRecord::getId, record.getId())
                    .in(RefundRecord::getRefundStatus, ACTIVE_REFUND_STATUSES)
                    .set(RefundRecord::getRefundStatus, STATUS_FAILED)
                    .set(RefundRecord::getProviderRefundId, gatewayResult.getProviderRefundId())
                    .set(RefundRecord::getFinishedTime, now)
                    .set(RefundRecord::getUpdateTime, now));
        } else {
            baseMapper.update(null, new LambdaUpdateWrapper<RefundRecord>()
                    .eq(RefundRecord::getId, record.getId())
                    .in(RefundRecord::getRefundStatus, ACTIVE_REFUND_STATUSES)
                    .set(RefundRecord::getRefundStatus, STATUS_PROCESSING)
                    .set(RefundRecord::getProviderRefundId, gatewayResult.getProviderRefundId())
                    .set(RefundRecord::getUpdateTime, now));
        }
    }

    private String normalizeGatewayStatus(String status) {
        if (status == null) {
            return STATUS_PROCESSING;
        }
        return switch (status.trim().toUpperCase()) {
            case "SUCCEEDED", "SUCCESS" -> STATUS_SUCCEEDED;
            case "FAILED", "FAIL" -> STATUS_FAILED;
            default -> STATUS_PROCESSING;
        };
    }

    private void markFailed(RefundRecord record, String error) {
        LocalDateTime now = TimeUtils.nowUtc();
        baseMapper.update(null, new LambdaUpdateWrapper<RefundRecord>()
                .eq(RefundRecord::getId, record.getId())
                .in(RefundRecord::getRefundStatus, ACTIVE_REFUND_STATUSES)
                .set(RefundRecord::getRefundStatus, STATUS_FAILED)
                .set(RefundRecord::getFinishedTime, now)
                .set(RefundRecord::getUpdateTime, now));
        log.warn("退款记录置为失败 refundNo={} error={}", record.getRefundNo(), error);
    }

    private void markPaymentRefunded(Long paymentId, BigDecimal refundAmount, LocalDateTime now) {
        PaymentTransaction payment = paymentTransactionMapper.selectById(paymentId);
        if (payment == null) {
            return;
        }
        BigDecimal refundedAmount = payment.getRefundedAmount() == null
                ? BigDecimal.ZERO : payment.getRefundedAmount();
        BigDecimal newRefundedAmount = refundedAmount.add(refundAmount);
        boolean fullyRefunded = newRefundedAmount.compareTo(payment.getAmount()) >= 0;
        int updated = paymentTransactionMapper.update(null, new LambdaUpdateWrapper<PaymentTransaction>()
                .eq(PaymentTransaction::getId, paymentId)
                .eq(PaymentTransaction::getRefundedAmount, refundedAmount)
                .set(PaymentTransaction::getRefundedAmount, newRefundedAmount)
                .set(fullyRefunded, PaymentTransaction::getPaymentStatus, "REFUNDED")
                .set(PaymentTransaction::getUpdateTime, now));
        if (updated == 0) {
            log.warn("更新支付单退款金额发生并发冲突，按重试补偿处理 paymentId={}", paymentId);
        }
    }

    @Override
    public RefundResultDTO getRefund(String refundNo) {
        RefundRecord record = findByRefundNo(refundNo);
        if (record == null) {
            throw new BizException(ErrorCode.REFUND_NOT_FOUND);
        }
        if (ACTIVE_REFUND_STATUSES.contains(record.getRefundStatus())) {
            record = syncOne(record);
        }
        return toResult(record);
    }

    @Override
    public RefundResultDTO getRefundResult(String refundNo) {
        RefundRecord record = findByRefundNo(refundNo);
        return record == null ? null : toResult(record);
    }

    @Override
    public void syncPendingRefunds() {
        LocalDateTime threshold = TimeUtils.nowUtc().minusSeconds(Math.max(1, refundQueryDelaySeconds));
        List<RefundRecord> pending = list(new LambdaQueryWrapper<RefundRecord>()
                .in(RefundRecord::getRefundStatus, ACTIVE_REFUND_STATUSES)
                .le(RefundRecord::getCreateTime, threshold)
                .orderByAsc(RefundRecord::getId)
                .last("LIMIT 20"));
        for (RefundRecord record : pending) {
            try {
                syncOne(record);
            } catch (Exception e) {
                log.warn("退款状态查询异常 refundNo={}", record.getRefundNo(), e);
            }
        }
    }

    private RefundRecord syncOne(RefundRecord record) {
        PaymentTransaction payment = paymentTransactionMapper.selectById(record.getPaymentId());
        if (payment == null) {
            log.warn("退款记录关联支付单不存在 refundNo={} paymentId={}", record.getRefundNo(), record.getPaymentId());
            return record;
        }
        GatewayRefundResult gatewayResult = paymentGateway.queryRefund(toView(payment), record.getRefundNo());
        applyGatewayResult(record, gatewayResult);
        return getById(record.getId());
    }

    @Override
    public String applyRefundNotification(VerifiedNotification notification) {
        if (!StringUtils.hasText(notification.getRefundNo())) {
            return "FAILED:refundNo missing";
        }
        String outcome = transactionTemplate.execute(status -> {
            RefundRecord record = findByRefundNo(notification.getRefundNo());
            if (record == null) {
                return "FAILED:refund not found";
            }
            String currency = notification.getCurrency() == null
                    ? "" : notification.getCurrency().trim().toUpperCase();
            String recordCurrency = record.getCurrency() == null
                    ? "CNY" : record.getCurrency().trim().toUpperCase();
            if (notification.getAmount() != null
                    && notification.getAmount().compareTo(record.getAmount()) != 0) {
                return "FAILED:amount mismatch";
            }
            if (StringUtils.hasText(currency) && !currency.equals(recordCurrency)) {
                return "FAILED:currency mismatch";
            }
            if (TERMINAL_REFUND_STATUSES.contains(record.getRefundStatus())) {
                return "IGNORED:terminal";
            }
            LocalDateTime now = TimeUtils.nowUtc();
            String targetStatus = "REFUND_SUCCESS".equals(notification.getEventType())
                    ? STATUS_SUCCEEDED : STATUS_FAILED;
            int updated = baseMapper.update(null, new LambdaUpdateWrapper<RefundRecord>()
                    .eq(RefundRecord::getId, record.getId())
                    .in(RefundRecord::getRefundStatus, ACTIVE_REFUND_STATUSES)
                    .set(RefundRecord::getRefundStatus, targetStatus)
                    .set(RefundRecord::getProviderRefundId, notification.getProviderRefundId())
                    .set(RefundRecord::getFinishedTime, now)
                    .set(RefundRecord::getUpdateTime, now));
            if (updated == 0) {
                return "IGNORED:status raced";
            }
            if (STATUS_SUCCEEDED.equals(targetStatus)) {
                markPaymentRefunded(record.getPaymentId(), record.getAmount(), now);
            }
            return "PROCESSED";
        });
        return outcome == null ? "IGNORED:empty" : outcome;
    }

    @Override
    public RefundRecord findByRefundNo(String refundNo) {
        if (!StringUtils.hasText(refundNo)) {
            return null;
        }
        return getOne(new LambdaQueryWrapper<RefundRecord>()
                .eq(RefundRecord::getRefundNo, refundNo), false);
    }

    private void validateSubmit(RefundSubmitDTO dto) {
        if (dto == null || !StringUtils.hasText(dto.getRefundNo()) || dto.getOrderId() == null
                || dto.getAmount() == null || dto.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException(ErrorCode.VALIDATION_ERROR, "退款请求参数不完整");
        }
    }

    private PaymentTransaction findRefundablePayment(Long orderId) {
        List<PaymentTransaction> payments = paymentTransactionMapper.selectList(
                new LambdaQueryWrapper<PaymentTransaction>()
                        .eq(PaymentTransaction::getOrderId, orderId)
                        .in(PaymentTransaction::getPaymentStatus, List.of(PAYMENT_STATUS_SUCCEEDED, PAYMENT_STATUS_REFUNDED))
                        .orderByDesc(PaymentTransaction::getId)
                        .last("LIMIT 1"));
        return payments.isEmpty() ? null : payments.get(0);
    }

    private BigDecimal calculateRefundable(PaymentTransaction payment) {
        List<RefundRecord> records = list(new LambdaQueryWrapper<RefundRecord>()
                .eq(RefundRecord::getPaymentId, payment.getId())
                .in(RefundRecord::getRefundStatus, List.of(STATUS_PENDING, STATUS_PROCESSING, STATUS_SUCCEEDED)));
        BigDecimal occupied = BigDecimal.ZERO;
        for (RefundRecord record : records) {
            occupied = occupied.add(record.getAmount() == null ? BigDecimal.ZERO : record.getAmount());
        }
        BigDecimal refundable = payment.getAmount().subtract(occupied);
        return refundable.compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.ZERO : refundable;
    }

    private RefundResultDTO toResult(RefundRecord record) {
        RefundResultDTO dto = new RefundResultDTO();
        dto.setRefundNo(record.getRefundNo());
        dto.setOrderId(record.getOrderId());
        dto.setAmount(record.getAmount());
        dto.setCurrency(record.getCurrency());
        dto.setRefundStatus(record.getRefundStatus());
        dto.setProviderRefundId(record.getProviderRefundId());
        dto.setFinishedTime(record.getFinishedTime());
        return dto;
    }

    private PaymentTransactionView toView(PaymentTransaction payment) {
        PaymentTransactionView view = new PaymentTransactionView();
        view.setPaymentNo(payment.getPaymentNo());
        view.setOrderNo(payment.getOrderNo());
        view.setOrderId(payment.getOrderId());
        view.setProvider(payment.getProvider());
        view.setProviderPaymentId(payment.getProviderPaymentId());
        view.setAmount(payment.getAmount());
        view.setCurrency(payment.getCurrency());
        view.setPaymentStatus(payment.getPaymentStatus());
        return view;
    }
}
