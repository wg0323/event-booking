package com.evenro.eventbooking.core.common

/** 站内通知 routePath → 应用内跳转目标解析（阶段 1 活动类为 /events/{eventId}）。 */
object RouteResolver {
    private val EVENT_ROUTE_REGEX = Regex("^/?events/([^/?#]+)")

    fun eventIdFromRoutePath(routePath: String?): String? {
        val path = routePath?.trim().orEmpty()
        if (path.isEmpty()) return null
        val match = EVENT_ROUTE_REGEX.find(path) ?: return null
        return match.groupValues[1].takeIf { it.isNotBlank() }
    }
}
