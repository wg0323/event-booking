package com.eventbooking.api.ticketing.fallback;

import com.eventbooking.api.ticketing.ReservationOrderDTO;
import com.eventbooking.api.ticketing.ReserveRequestDTO;
import com.eventbooking.api.ticketing.ReserveResultDTO;
import com.eventbooking.api.ticketing.SaleControlClient;
import com.eventbooking.api.ticketing.StockReservationClient;
import com.eventbooking.api.ticketing.StopSaleRequestDTO;
import com.eventbooking.api.ticketing.StopSaleResultDTO;
import com.eventbooking.api.ticketing.TicketRefundClient;
import com.eventbooking.api.ticketing.TicketRefundRequestDTO;
import com.eventbooking.api.ticketing.TicketRefundResultDTO;
import com.eventbooking.common.exception.BizException;
import com.eventbooking.common.exception.ErrorCode;
import com.eventbooking.common.result.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/**
 * 票务内部写接口降级：显式失败，禁止吞异常当成功。
 */
@Slf4j
@Component
public class StockReservationClientFallbackFactory
        implements FallbackFactory<StockReservationClient> {

    @Override
    public StockReservationClient create(Throwable cause) {
        if (cause instanceof BizException bizException) {
            throw bizException;
        }
        return new StockReservationClient() {
            @Override
            public Result<ReserveResultDTO> tryReserve(ReserveRequestDTO request) {
                log.warn("ticketing-service 预占库存降级 orderNo={}",
                        request == null ? null : request.getOrderNo(), cause);
                return Result.fail(ErrorCode.REMOTE_SERVICE_ERROR.getCode(), "票务服务暂不可用");
            }

            @Override
            public Result<ReserveResultDTO> supplementReserve(ReserveRequestDTO request) {
                log.warn("ticketing-service 补预留降级 orderNo={}",
                        request == null ? null : request.getOrderNo(), cause);
                return Result.fail(ErrorCode.REMOTE_SERVICE_ERROR.getCode(), "票务服务暂不可用");
            }

            @Override
            public Result<ReservationOrderDTO> getByOrderNo(String orderNo) {
                log.warn("ticketing-service 预占查询降级 orderNo={}", orderNo, cause);
                return Result.fail(ErrorCode.REMOTE_SERVICE_ERROR.getCode(), "票务服务暂不可用");
            }
        };
    }
}
