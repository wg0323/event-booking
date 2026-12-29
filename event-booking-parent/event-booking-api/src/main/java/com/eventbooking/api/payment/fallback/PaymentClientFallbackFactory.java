package com.eventbooking.api.payment.fallback;

import com.eventbooking.api.payment.PaymentClient;
import com.eventbooking.api.payment.PaymentCreateDTO;
import com.eventbooking.api.payment.PaymentCreateResultDTO;
import com.eventbooking.common.exception.BizException;
import com.eventbooking.common.exception.ErrorCode;
import com.eventbooking.common.result.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

/**
 * 支付单创建接口降级：显式失败。
 */
@Slf4j
@Component
public class PaymentClientFallbackFactory implements FallbackFactory<PaymentClient> {

    @Override
    public PaymentClient create(Throwable cause) {
        if (cause instanceof BizException bizException) {
            throw bizException;
        }
        return new PaymentClient() {
            @Override
            public Result<PaymentCreateResultDTO> createPayment(PaymentCreateDTO request) {
                log.warn("payment-service 创建支付单降级 orderNo={}",
                        request == null ? null : request.getOrderNo(), cause);
                return Result.fail(ErrorCode.REMOTE_SERVICE_ERROR.getCode(), "支付服务暂不可用");
            }
        };
    }
}
