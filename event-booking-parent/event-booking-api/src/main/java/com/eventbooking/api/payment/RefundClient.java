package com.eventbooking.api.payment;

import com.eventbooking.api.payment.fallback.RefundClientFallbackFactory;
import com.eventbooking.common.result.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * 退款提交与查询内部接口（order Saga → payment）。
 */
@FeignClient(name = "event-booking-payment-service", contextId = "refundClient", path = "/internal/refunds",
        fallbackFactory = RefundClientFallbackFactory.class)
public interface RefundClient {

    @PostMapping
    Result<RefundResultDTO> submitRefund(@RequestBody RefundSubmitDTO request);

    @GetMapping("/{refundNo}")
    Result<RefundResultDTO> getRefund(@PathVariable("refundNo") String refundNo);
}
