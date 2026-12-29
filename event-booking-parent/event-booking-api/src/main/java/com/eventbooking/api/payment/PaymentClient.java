package com.eventbooking.api.payment;

import com.eventbooking.api.payment.fallback.PaymentClientFallbackFactory;
import com.eventbooking.common.result.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * 支付单创建内部接口（order → payment）。
 */
@FeignClient(name = "event-booking-payment-service", contextId = "paymentClient", path = "/internal/payments",
        fallbackFactory = PaymentClientFallbackFactory.class)
public interface PaymentClient {

    @PostMapping
    Result<PaymentCreateResultDTO> createPayment(@RequestBody PaymentCreateDTO request);
}
