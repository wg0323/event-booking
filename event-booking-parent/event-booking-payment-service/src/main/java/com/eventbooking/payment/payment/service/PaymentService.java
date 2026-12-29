package com.eventbooking.payment.payment.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.eventbooking.api.payment.PaymentCreateDTO;
import com.eventbooking.api.payment.PaymentCreateResultDTO;
import com.eventbooking.payment.payment.entity.PaymentTransaction;

import java.util.Map;

/**
 * 支付单服务：创建支付单、通知处理、主动查单补偿。
 */
public interface PaymentService extends IService<PaymentTransaction> {

    PaymentCreateResultDTO createPayment(PaymentCreateDTO dto);

    void handleWebhook(String provider, Map<String, String> headers, String body);

    void syncPendingPayments();

    PaymentTransaction findByPaymentNo(String paymentNo);
}
