package com.eventbooking.common.constant;

/**
 * 事件驱动 / Outbox / RabbitMQ 公共常量。
 */
public final class EventMessageConstant {

    /** 领域事件主题交换机 */
    public static final String EXCHANGE = "event-booking.events";

    /** 死信交换机 */
    public static final String DLX_EXCHANGE = "event-booking.dlx";

    /** 死信队列 */
    public static final String DEAD_QUEUE = "event-booking.dead";

    /** 死信路由键 */
    public static final String DEAD_ROUTING_KEY = "dead";

    /** 订阅服务消费活动事件队列 */
    public static final String QUEUE_SUBSCRIPTION_CATALOG = "event-booking.subscription.catalog";

    /** 通知服务消费通知请求队列 */
    public static final String QUEUE_NOTIFICATION_REQUEST = "event-booking.notification.request";

    /** 订单服务消费支付事件队列 */
    public static final String QUEUE_ORDER_PAYMENT = "event-booking.order.payment";

    /** 订单服务消费活动事件队列 */
    public static final String QUEUE_ORDER_CATALOG = "event-booking.order.catalog";

    /** 票务服务消费订单事件队列 */
    public static final String QUEUE_TICKETING_ORDER = "event-booking.ticketing.order";

    /** 票务服务消费活动事件队列 */
    public static final String QUEUE_TICKETING_CATALOG = "event-booking.ticketing.catalog";

    /** 订阅服务消费票务交票/库存回流事件队列 */
    public static final String QUEUE_SUBSCRIPTION_TICKETING = "event-booking.subscription.ticketing";

    /** 活动目录服务消费订单事件队列 */
    public static final String QUEUE_CATALOG_ORDER = "event-booking.catalog.order";

    /** 消息头：Outbox 消息 ID */
    public static final String HEADER_MESSAGE_ID = "messageId";

    /** 消息头：事件类型 */
    public static final String HEADER_EVENT_TYPE = "eventType";

    public static final String EVENT_CATALOG_PUBLISHED = "catalog.event.published";
    public static final String EVENT_CATALOG_CHANGED = "catalog.event.changed";
    public static final String EVENT_CATALOG_CANCELLED = "catalog.event.cancelled";
    public static final String EVENT_CATALOG_ENDED = "catalog.event.ended";
    public static final String EVENT_NOTIFICATION_REQUEST = "notification.request.created";
    public static final String EVENT_PAYMENT_SUCCEEDED = "payment.payment.succeeded";
    public static final String EVENT_PAYMENT_FAILED = "payment.payment.failed";
    public static final String EVENT_ORDER_PAID = "order.order.paid";
    public static final String EVENT_ORDER_CLOSED = "order.order.closed";
    public static final String EVENT_ORDER_REFUNDED = "order.order.refunded";
    public static final String EVENT_TICKETING_TICKET_ISSUED = "ticketing.ticket.issued";
    public static final String EVENT_TICKETING_TICKET_VOIDED = "ticketing.ticket.voided";
    public static final String EVENT_TICKETING_STOCK_RETURNED = "ticketing.stock.returned";

    /** 订阅服务消费组 */
    public static final String CONSUMER_GROUP_SUBSCRIPTION = "event-booking-subscription-service";
    /** 通知服务消费组 */
    public static final String CONSUMER_GROUP_NOTIFICATION = "event-booking-notification-service";
    /** 订单服务消费组（支付事件） */
    public static final String CONSUMER_GROUP_ORDER_PAYMENT = "event-booking-order-service.payment";
    /** 订单服务消费组（活动事件） */
    public static final String CONSUMER_GROUP_ORDER_CATALOG = "event-booking-order-service.catalog";
    /** 票务服务消费组（订单事件） */
    public static final String CONSUMER_GROUP_TICKETING_ORDER = "event-booking-ticketing-service.order";
    /** 票务服务消费组（活动事件） */
    public static final String CONSUMER_GROUP_TICKETING_CATALOG = "event-booking-ticketing-service.catalog";
    /** 订阅服务消费组（票务事件） */
    public static final String CONSUMER_GROUP_SUBSCRIPTION_TICKETING = "event-booking-subscription-service.ticketing";
    /** 活动目录服务消费组（订单事件） */
    public static final String CONSUMER_GROUP_CATALOG_ORDER = "event-booking-catalog-service.order";

    public static final String EMAIL_TEMPLATE_VERIFY = "VERIFY_EMAIL";
    public static final String EMAIL_TEMPLATE_RESET_PASSWORD = "RESET_PASSWORD";

    private EventMessageConstant() {
    }
}
