package com.eventbooking.payment.gateway;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 支付网关 Bean 装配：dev/local 启用 Mock，生产启用真实渠道适配器（分 profile）。
 */
@Slf4j
@Configuration
public class PaymentGatewayConfig {

    @Bean
    public PaymentGateway paymentGateway(
            MockControlService mockControlService,
            ObjectMapper objectMapper,
            @Value("${event-booking.payment.mock.enabled:false}") boolean mockEnabled,
            @Value("${event-booking.payment.mock.secret:}") String mockSecret,
            @Value("${security.jwt.secret:}") String jwtSecret) {
        if (mockEnabled) {
            log.info("支付渠道使用 Mock 网关（仅开发/测试启用）");
            return new MockPaymentGateway(mockControlService, objectMapper, mockSecret, jwtSecret);
        }
        log.warn("真实支付渠道适配器未配置商户凭据时，支付下单将显式失败；上线前需完成微信/支付宝配置与联调");
        return new ChannelPaymentGateway(objectMapper);
    }
}
