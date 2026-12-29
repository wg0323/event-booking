package com.eventbooking.payment.payment.job;

import com.eventbooking.payment.payment.service.PaymentService;
import com.eventbooking.payment.refund.service.RefundService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 定时补偿任务：支付主动查单与退款状态查询。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentSyncScheduler {

    private final PaymentService paymentService;
    private final RefundService refundService;

    @Scheduled(fixedDelayString = "${event-booking.payment.sync-interval-ms:5000}")
    public void sync() {
        try {
            paymentService.syncPendingPayments();
        } catch (Exception e) {
            log.error("支付主动查单补偿任务异常", e);
        }
        try {
            refundService.syncPendingRefunds();
        } catch (Exception e) {
            log.error("退款状态查询补偿任务异常", e);
        }
    }
}
