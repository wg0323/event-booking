package com.eventbooking.api.ticketing.fallback;

import com.eventbooking.api.ticketing.SaleControlClient;
import com.eventbooking.api.ticketing.StopSaleRequestDTO;
import com.eventbooking.api.ticketing.StopSaleResultDTO;
import com.eventbooking.common.exception.BizException;
import com.eventbooking.common.exception.ErrorCode;
import com.eventbooking.common.result.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/**
 * 活动停售接口降级：显式失败，触发 AT 全局回滚。
 */
@Slf4j
@Component
public class SaleControlClientFallbackFactory implements FallbackFactory<SaleControlClient> {

    @Override
    public SaleControlClient create(Throwable cause) {
        if (cause instanceof BizException bizException) {
            throw bizException;
        }
        return new SaleControlClient() {
            @Override
            public Result<StopSaleResultDTO> stopSale(StopSaleRequestDTO request) {
                log.warn("ticketing-service 停售降级 eventId={}",
                        request == null ? null : request.getEventId(), cause);
                return Result.fail(ErrorCode.REMOTE_SERVICE_ERROR.getCode(), "票务服务暂不可用");
            }
        };
    }
}
