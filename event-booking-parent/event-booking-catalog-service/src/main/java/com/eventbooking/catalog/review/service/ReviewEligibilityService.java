package com.eventbooking.catalog.review.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.eventbooking.api.order.OrderPaidEventDTO;
import com.eventbooking.api.order.OrderRefundedEventDTO;
import com.eventbooking.catalog.review.entity.ReviewEligibility;

/**
 * 评价资格投影服务（消费 order.order.paid / order.order.refunded）。
 */
public interface ReviewEligibilityService extends IService<ReviewEligibility> {

    void handleOrderPaid(String messageId, OrderPaidEventDTO event);

    void handleOrderRefunded(String messageId, OrderRefundedEventDTO event);
}
