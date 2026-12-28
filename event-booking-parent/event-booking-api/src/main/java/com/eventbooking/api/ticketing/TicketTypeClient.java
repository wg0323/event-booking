package com.eventbooking.api.ticketing;

import com.eventbooking.api.ticketing.fallback.TicketTypeClientFallbackFactory;
import com.eventbooking.common.result.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

/**
 * 票务服务内部接口：票档摘要批量查询（catalog 调用）。
 */
@FeignClient(name = "event-booking-ticketing-service", path = "/internal/ticket-types",
        fallbackFactory = TicketTypeClientFallbackFactory.class)
public interface TicketTypeClient {

    @PostMapping("/summaries")
    Result<List<EventTicketTypeSummaryDTO>> listSummaries(@RequestBody TicketTypeSummaryQueryDTO query);
}
