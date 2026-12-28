package com.eventbooking.subscription.reminder.service;

/**
 * 到期提醒扫描服务。
 */
public interface ReminderScanService {

    /**
     * 扫描到期的 PENDING 提醒任务，条件更新为 SENT 并写入通知请求 Outbox。
     *
     * @return 本次成功发送的提醒数量
     */
    int scanDueReminders();
}
