package com.eventbooking.api.ticketing.fallback;

import com.eventbooking.api.ticketing.EventTicketTypeSummaryDTO;
import com.eventbooking.api.ticketing.TicketTypeClient;
import com.eventbooking.api.ticketing.TicketTypeSummaryQueryDTO;
import com.eventbooking.common.exception.BizException;
import com.eventbooking.common.exception.ErrorCode;
import com.eventbooking.common.result.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 票档摘要查询降级：显式失败，由 catalog 隐藏价格区。
 */
@Slf4j
@Component
public class TicketTypeClientFallbackFactory implements FallbackFactory<TicketTypeClient> {

    @Override
    public TicketTypeClient create(Throwable cause) {
        if (cause instanceof BizException bizException) {
            throw bizException;
        }
        return new TicketTypeClient() {
            @Override
            public Result<List<EventTicketTypeSummaryDTO>> listSummaries(TicketTypeSummaryQueryDTO query) {
                log.warn("ticketing-service 票档摘要查询降级 eventIds={}",
                        query == null ? null : query.getEventIds(), cause);
                return Result.fail(ErrorCode.CATALOG_TICKET_TYPE_UNAVAILABLE.getCode(),
                        ErrorCode.CATALOG_TICKET_TYPE_UNAVAILABLE.getMessage());
            }
        };
    }
}
