package com.eventbooking.payment.payment.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.eventbooking.payment.payment.entity.PaymentWebhookEvent;
import org.apache.ibatis.annotations.Mapper;

/**
 * 支付通知接收记录 Mapper。
 */
@Mapper
public interface PaymentWebhookEventMapper extends BaseMapper<PaymentWebhookEvent> {
}
