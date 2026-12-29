package com.eventbooking.api.payment.fallback;

import com.eventbooking.api.payment.RefundClient;
import com.eventbooking.api.payment.RefundResultDTO;
import com.eventbooking.api.payment.RefundSubmitDTO;
import com.eventbooking.common.exception.BizException;
import com.eventbooking.common.exception.ErrorCode;
import com.eventbooking.common.result.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/**
 * 退款接口降级：显式失败，交由 Saga 补偿/重试。
 */
@Slf4j
@Component
public class RefundClientFallbackFactory implements FallbackFactory<RefundClient> {

    @Override
    public RefundClient create(Throwable cause) {
        if (cause instanceof BizException bizException) {
            throw bizException;
        }
        return new RefundClient() {
            @Override
            public Result<RefundResultDTO> submitRefund(RefundSubmitDTO request) {
                log.warn("payment-service 提交退款降级 refundNo={}",
                        request == null ? null : request.getRefundNo(), cause);
                return Result.fail(ErrorCode.REMOTE_SERVICE_ERROR.getCode(), "支付服务暂不可用");
            }

            @Override
            public Result<RefundResultDTO> getRefund(String refundNo) {
                log.warn("payment-service 查询退款降级 refundNo={}", refundNo, cause);
                return Result.fail(ErrorCode.REMOTE_SERVICE_ERROR.getCode(), "支付服务暂不可用");
            }
        };
    }
}
