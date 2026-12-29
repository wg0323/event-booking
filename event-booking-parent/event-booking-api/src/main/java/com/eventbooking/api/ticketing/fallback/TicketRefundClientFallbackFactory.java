package com.eventbooking.api.ticketing.fallback;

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
 * 退款作废票券接口降级：显式失败。
 */
@Slf4j
@Component
public class TicketRefundClientFallbackFactory implements FallbackFactory<TicketRefundClient> {

    @Override
    public TicketRefundClient create(Throwable cause) {
        if (cause instanceof BizException bizException) {
            throw bizException;
        }
        return new TicketRefundClient() {
            @Override
            public Result<TicketRefundResultDTO> voidAndReturnStock(TicketRefundRequestDTO request) {
                log.warn("ticketing-service 退款作废降级 refundNo={}",
                        request == null ? null : request.getRefundNo(), cause);
                return Result.fail(ErrorCode.REMOTE_SERVICE_ERROR.getCode(), "票务服务暂不可用");
            }

            @Override
            public Result<TicketRefundResultDTO> getByOrderId(Long orderId) {
                log.warn("ticketing-service 退款结果查询降级 orderId={}", orderId, cause);
                return Result.fail(ErrorCode.REMOTE_SERVICE_ERROR.getCode(), "票务服务暂不可用");
            }
        };
    }
}
