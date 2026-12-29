package com.eventbooking.payment.gateway;

import com.eventbooking.common.exception.BizException;
import com.eventbooking.common.exception.ErrorCode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.util.Map;

/**
 * 真实渠道适配器占位装配：未配置微信/支付宝商户凭据时显式失败。
 * 上线前接入微信支付 API v3 与支付宝开放平台 APP 支付 SDK/签名验签后替换本实现。
 */
@Slf4j
public class ChannelPaymentGateway implements PaymentGateway {

    private final ObjectMapper objectMapper;

    public ChannelPaymentGateway(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean isMock() {
        return false;
    }

    @Override
    public GatewayCreateResult createPayment(String provider, GatewayPaymentRequest request) {
        throw new BizException(ErrorCode.REMOTE_SERVICE_ERROR, provider + " 支付渠道商户配置未完成，暂不可用");
    }

    @Override
    public GatewayPaymentState queryPayment(PaymentTransactionView payment) {
        throw new BizException(ErrorCode.REMOTE_SERVICE_ERROR, payment.getProvider() + " 支付渠道商户配置未完成，暂不可用");
    }

    @Override
    public GatewayRefundResult refund(PaymentTransactionView payment, BigDecimal amount, String refundNo,
                                      String reasonCode) {
        throw new BizException(ErrorCode.REMOTE_SERVICE_ERROR, payment.getProvider() + " 支付渠道商户配置未完成，暂不可用");
    }

    @Override
    public GatewayRefundResult queryRefund(PaymentTransactionView payment, String refundNo) {
        throw new BizException(ErrorCode.REMOTE_SERVICE_ERROR, payment.getProvider() + " 支付渠道商户配置未完成，暂不可用");
    }

    @Override
    public VerifiedNotification verifyNotification(String provider, Map<String, String> headers, String body) {
        throw new BizException(ErrorCode.PAYMENT_SIGNATURE_INVALID);
    }
}
