package com.eventbooking.framework.security;

/**
 * 当前登录用户提供者（幂等切面与业务层使用）。
 */
public interface CurrentUserProvider {

    /**
     * 返回当前登录用户的稳定 ID；未登录或内部服务调用返回 null。
     */
    String getUserId();
}
