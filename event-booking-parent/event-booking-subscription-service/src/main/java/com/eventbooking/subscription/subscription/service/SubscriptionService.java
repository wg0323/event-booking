package com.eventbooking.subscription.subscription.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.eventbooking.api.catalog.CatalogEventDTO;
import com.eventbooking.api.ticketing.StockReturnedEventDTO;
import com.eventbooking.subscription.subscription.dto.RuleUpdateDTO;
import com.eventbooking.subscription.subscription.entity.Subscription;
import com.eventbooking.subscription.subscription.vo.SubscriberCountVO;
import com.eventbooking.subscription.subscription.vo.SubscriptionListVO;
import com.eventbooking.subscription.subscription.vo.SubscriptionStatusVO;
import com.eventbooking.subscription.subscription.vo.SubscriptionVO;

/**
 * 订阅与提醒规则服务。
 */
public interface SubscriptionService extends IService<Subscription> {

    SubscriptionVO subscribe(Long userId, String targetType, Long targetId);

    void unsubscribe(Long userId, String targetType, Long targetId);

    SubscriptionListVO listSubscriptions(Long userId, String targetType);

    SubscriptionStatusVO status(Long userId, String targetType, Long targetId);

    SubscriptionVO updateRules(Long userId, Long subscriptionId, RuleUpdateDTO dto);

    SubscriberCountVO countOrganizerSubscribers(Long organizerId);

    void handleCatalogEvent(String messageId, String eventType, CatalogEventDTO event);

    void handleStockReturnedEvent(String messageId, StockReturnedEventDTO event);
}
