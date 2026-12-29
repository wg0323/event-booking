package com.eventbooking.api.ticketing;

import com.eventbooking.api.ticketing.fallback.TicketRefundClientFallbackFactory;
import com.eventbooking.common.result.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * 退款作废票券与库存回库内部接口（order Saga → ticketing）。
 */
@FeignClient(name = "event-booking-ticketing-service", contextId = "ticketRefundClient", path = "/internal/ticketing/refunds",
        fallbackFactory = TicketRefundClientFallbackFactory.class)
public interface TicketRefundClient {

    @PostMapping("/void-and-return-stock")
    Result<TicketRefundResultDTO> voidAndReturnStock(@RequestBody TicketRefundRequestDTO request);

    @GetMapping("/orders/{orderId}")
    Result<TicketRefundResultDTO> getByOrderId(@PathVariable("orderId") Long orderId);
}
