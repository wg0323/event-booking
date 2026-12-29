package com.eventbooking.payment.gateway;

import java.math.BigDecimal;
import java.util.Map;

/**
 * 支付渠道适配抽象：业务层仅依赖本接口与统一状态，不感知渠道协议细节。
 */
public interface PaymentGateway {

    /**
     * 是否处于 Mock 模式（仅用于返回客户端标识，不参与渠道分支判断）。
     */
    boolean isMock();

    GatewayCreateResult createPayment(String provider, GatewayPaymentRequest request);

    GatewayPaymentState queryPayment(PaymentTransactionView payment);

    GatewayRefundResult refund(PaymentTransactionView payment, BigDecimal amount, String refundNo,
                               String reasonCode);

    GatewayRefundResult queryRefund(PaymentTransactionView payment, String refundNo);

    VerifiedNotification verifyNotification(String provider, Map<String, String> headers, String body);
}
