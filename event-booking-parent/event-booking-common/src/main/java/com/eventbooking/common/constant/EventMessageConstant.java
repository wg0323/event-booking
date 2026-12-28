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

    /** 消息头：Outbox 消息 ID */
    public static final String HEADER_MESSAGE_ID = "messageId";

    /** 消息头：事件类型 */
    public static final String HEADER_EVENT_TYPE = "eventType";

    public static final String EVENT_CATALOG_PUBLISHED = "catalog.event.published";
    public static final String EVENT_CATALOG_CHANGED = "catalog.event.changed";
    public static final String EVENT_CATALOG_CANCELLED = "catalog.event.cancelled";
    public static final String EVENT_CATALOG_ENDED = "catalog.event.ended";
    public static final String EVENT_NOTIFICATION_REQUEST = "notification.request.created";

    /** 订阅服务消费组 */
    public static final String CONSUMER_GROUP_SUBSCRIPTION = "event-booking-subscription-service";
    /** 通知服务消费组 */
    public static final String CONSUMER_GROUP_NOTIFICATION = "event-booking-notification-service";

    public static final String EMAIL_TEMPLATE_VERIFY = "VERIFY_EMAIL";
    public static final String EMAIL_TEMPLATE_RESET_PASSWORD = "RESET_PASSWORD";

    private EventMessageConstant() {
    }
}
