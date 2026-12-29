package com.eventbooking.api.ticketing;

import com.eventbooking.api.ticketing.fallback.StockReservationClientFallbackFactory;
import com.eventbooking.common.result.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * 库存预占内部接口（order → ticketing）：Try、补预留与按订单查询。
 */
@FeignClient(name = "event-booking-ticketing-service", contextId = "stockReservationClient", path = "/internal/ticketing/reservations",
        fallbackFactory = StockReservationClientFallbackFactory.class)
public interface StockReservationClient {

    @PostMapping("/try")
    Result<ReserveResultDTO> tryReserve(@RequestBody ReserveRequestDTO request);

    @PostMapping("/supplement")
    Result<ReserveResultDTO> supplementReserve(@RequestBody ReserveRequestDTO request);

    @GetMapping("/orders/{orderNo}")
    Result<ReservationOrderDTO> getByOrderNo(@PathVariable("orderNo") String orderNo);
}
