package com.eventbooking.notification.mail.service;

import com.eventbooking.api.notification.EmailSendDTO;

/**
 * 事务邮件发送服务。
 */
public interface EmailService {

    void sendEmail(EmailSendDTO dto);
}
