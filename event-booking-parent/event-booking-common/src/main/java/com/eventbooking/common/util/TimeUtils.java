package com.eventbooking.common.util;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

/**
 * 时间工具：业务时间统一使用 UTC LocalDateTime。
 */
public final class TimeUtils {

    private TimeUtils() {
    }

    /**
     * 返回当前 UTC 时间（LocalDateTime 不带时区）。
     */
    public static LocalDateTime nowUtc() {
        return LocalDateTime.now(ZoneOffset.UTC);
    }
}
