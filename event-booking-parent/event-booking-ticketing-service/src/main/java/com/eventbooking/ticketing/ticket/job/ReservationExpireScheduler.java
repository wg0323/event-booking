package com.eventbooking.ticketing.ticket.job;

import com.eventbooking.ticketing.reservation.service.StockReservationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 定时任务：过期预留扫描释放与库存对账。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ReservationExpireScheduler {

    private final StockReservationService stockReservationService;

    @Scheduled(fixedDelayString = "${event-booking.ticketing.reserve-scan-interval-ms:15000}")
    public void releaseExpiredReservations() {
        try {
            int released = stockReservationService.releaseExpired();
            if (released > 0) {
                log.info("过期预留扫描释放完成 count={}", released);
            }
        } catch (Exception e) {
            log.error("过期预留扫描执行异常", e);
        }
    }

    @Scheduled(fixedDelayString = "${event-booking.ticketing.reconcile-interval-ms:300000}")
    public void reconcileStock() {
        try {
            stockReservationService.reconcileAndLog();
        } catch (Exception e) {
            log.error("库存对账任务执行异常", e);
        }
    }
}
