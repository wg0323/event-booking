package com.eventbooking.order.order.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.eventbooking.api.catalog.CatalogEventDTO;
import com.eventbooking.api.payment.PaymentFailedEventDTO;
import com.eventbooking.api.payment.PaymentSucceededEventDTO;
import com.eventbooking.order.order.dto.CreateOrderDTO;
import com.eventbooking.order.order.dto.PayOrderDTO;
import com.eventbooking.order.order.entity.TicketOrder;
import com.eventbooking.order.order.vo.OrderPageVO;
import com.eventbooking.order.order.vo.OrderVO;
import com.eventbooking.order.order.vo.PayVO;
import com.eventbooking.order.voucher.dto.VoucherValidateDTO;
import com.eventbooking.order.voucher.vo.VoucherValidateVO;

/**
 * 订单交易服务：下单、支付发起、查询、取消、优惠码校验、事件消费与补偿扫描。
 */
public interface OrderService extends IService<TicketOrder> {

    OrderVO createOrder(Long userId, String idempotencyKey, CreateOrderDTO dto);

    PayVO payOrder(Long userId, Long orderId, String idempotencyKey, PayOrderDTO dto);

    OrderVO getOrder(Long userId, Long orderId);

    OrderPageVO listOrders(Long userId, String status, String cursor, Integer limit);

    OrderVO cancelOrder(Long userId, Long orderId);

    VoucherValidateVO validateVoucher(Long userId, VoucherValidateDTO dto);

    OrderPageVO listOrganizerOrders(Long userId, Long eventId, String status, String cursor, Integer limit);

    String startRefund(Long orderId, String reasonCode, String requestedBy);

    void handlePaymentSucceeded(String messageId, PaymentSucceededEventDTO event);

    void handlePaymentFailed(String messageId, PaymentFailedEventDTO event);

    void handleCatalogEvent(String messageId, String eventType, CatalogEventDTO event);

    void closeExpiredOrders();

    void reconcilePendingOrders();

    void forceExpireForDev(Long orderId);
}
