package com.evenro.eventbooking.app

import android.net.Uri

/** 应用内路由表（集中管理，feature 只暴露 Route 组合函数）。 */
object AppRoutes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"

    const val SIGN_IN_PATTERN = "sign_in?expired={expired}&reset={reset}"
    fun signIn(expired: Boolean = false, reset: Boolean = false): String =
        "sign_in?expired=$expired&reset=$reset"

    const val SIGN_UP = "sign_up"

    const val VERIFY_EMAIL_PATTERN = "verify_email/{email}?resendAfter={resendAfter}"
    fun verifyEmail(email: String, resendAfterSeconds: Int): String =
        "verify_email/${Uri.encode(email)}?resendAfter=$resendAfterSeconds"

    const val RESET_PASSWORD = "reset_password"
    const val SELECT_INTERESTS = "select_interests"
    const val SELECT_CITY = "select_city"
    const val HOME = "home"
    const val PROFILE = "profile"
    const val EVENTS = "events"
    const val SEARCH = "search"
    const val FILTERS = "filters"

    const val EVENT_DETAIL_PATTERN = "event/{eventId}"
    fun eventDetail(eventId: String): String = "event/${Uri.encode(eventId)}"

    const val ORGANIZER_PATTERN = "organizer/{organizerId}"
    fun organizer(organizerId: String): String = "organizer/${Uri.encode(organizerId)}"

    const val SUBSCRIPTIONS = "subscriptions"
    const val NOTIFICATIONS = "notifications"
    const val EDIT_PROFILE = "edit_profile"

    const val BUY_TICKET_PATTERN = "event/{eventId}/buy"
    fun buyTicket(eventId: String): String = "event/${Uri.encode(eventId)}/buy"

    const val CASHIER_PATTERN = "cashier/{orderId}/{paymentNo}"
    fun cashier(orderId: String, paymentNo: String): String =
        "cashier/${Uri.encode(orderId)}/${Uri.encode(paymentNo)}"

    const val ORDER_DETAIL_PATTERN = "orders/{orderId}"
    fun orderDetail(orderId: String): String = "orders/${Uri.encode(orderId)}"

    const val ORDERS_PATTERN = "orders?tab={tab}"
    fun orders(tab: String = "orders"): String = "orders?tab=$tab"
}
