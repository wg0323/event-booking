package com.eventbooking.order.order.job;

import com.eventbooking.order.order.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 订单定时任务：超时关单扫描与未完成预占订单核对。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderJobScheduler {

    private final OrderService orderService;

    @Scheduled(fixedDelayString = "${event-booking.order.close-scan-interval-ms:10000}")
    public void closeExpiredAndReconcile() {
        try {
            orderService.closeExpiredOrders();
        } catch (Exception e) {
            log.error("超时关单扫描任务异常", e);
        }
        try {
            orderService.reconcilePendingOrders();
        } catch (Exception e) {
            log.error("未完成预占订单核对任务异常", e);
        }
    }
}
