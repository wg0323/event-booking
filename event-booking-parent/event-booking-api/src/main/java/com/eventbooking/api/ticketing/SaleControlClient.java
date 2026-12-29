package com.eventbooking.api.ticketing;

import com.eventbooking.api.ticketing.fallback.SaleControlClientFallbackFactory;
import com.eventbooking.common.result.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * 活动停售内部接口（catalog 活动取消时调用，Seata AT 分支）。
 */
@FeignClient(name = "event-booking-ticketing-service", contextId = "saleControlClient", path = "/internal/ticketing/sale-control",
        fallbackFactory = SaleControlClientFallbackFactory.class)
public interface SaleControlClient {

    @PostMapping("/stop-sale")
    Result<StopSaleResultDTO> stopSale(@RequestBody StopSaleRequestDTO request);
}
