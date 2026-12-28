package com.eventbooking.notification.notification.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.eventbooking.api.notification.NotificationRequestDTO;
import com.eventbooking.notification.notification.entity.Notification;
import com.eventbooking.notification.notification.vo.NotificationPageVO;
import com.eventbooking.notification.notification.vo.ReadAllVO;
import com.eventbooking.notification.notification.vo.UnreadCountVO;

/**
 * 站内通知查询、已读与通知请求消费服务。
 */
public interface NotificationService extends IService<Notification> {

    NotificationPageVO list(Long userId, String cursor, Integer limit, Boolean unreadOnly);

    UnreadCountVO unreadCount(Long userId);

    void markRead(Long userId, Long notificationId);

    ReadAllVO markAllRead(Long userId);

    void consumeNotificationRequest(String messageId, NotificationRequestDTO request);
}
