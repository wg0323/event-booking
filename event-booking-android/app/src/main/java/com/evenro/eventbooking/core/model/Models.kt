package com.evenro.eventbooking.core.model

/** 领域模型（与网络 DTO 隔离，UI 只消费这些类型）。 */

data class UserProfile(
    val id: String,
    val email: String,
    val displayName: String,
    val avatarUrl: String? = null,
    val birthDate: String? = null,
    val cityCode: String? = null,
    val cityName: String? = null,
    val countryCode: String? = null,
    val bio: String? = null,
    val interests: List<String> = emptyList(),
    val onboardingCompleted: Boolean = false,
    val emailVerified: Boolean = false,
)

data class AuthSession(
    val accessToken: String,
    val refreshToken: String,
    val expiresInSeconds: Long,
    val user: UserProfile,
)

data class EventSummary(
    val id: String,
    val title: String,
    val categoryCode: String,
    val coverUrl: String?,
    val startTime: String?,
    val endTime: String?,
    val saleStartTime: String?,
    val saleEndTime: String?,
    val venueName: String?,
    val address: String?,
    val cityCode: String?,
    val organizerId: String,
    val organizerName: String?,
    val priceMin: String?,
    val priceMax: String?,
    val currency: String = "CNY",
    val priceAvailable: Boolean = true,
    val eventStatus: String = "PUBLISHED",
    val eventVersion: Int = 0,
) {
    val isCancelled: Boolean get() = eventStatus.equals("CANCELLED", ignoreCase = true)
    val isEnded: Boolean get() = eventStatus.equals("ENDED", ignoreCase = true)
    val isPast: Boolean get() = isCancelled || isEnded

    /** 列表展示的地点：优先“城市名·场馆”。 */
    fun venueDisplay(cityName: String?): String {
        val city = cityName?.takeIf { it.isNotBlank() } ?: cityCode?.let { CatalogOptions.findCity(it) }?.nameForDisplay()
        val venue = venueName?.takeIf { it.isNotBlank() }
        return when {
            city != null && venue != null -> "$city·$venue"
            venue != null -> venue
            city != null -> city
            else -> "地点待定"
        }
    }
}

/** 仅用于拼接展示（真正上屏的城市名会走资源；此值与资源一致）。 */
private fun CityOption.nameForDisplay(): String = fallbackCityNames[code].orEmpty()

private val fallbackCityNames = mapOf(
    "310000" to "上海", "110000" to "北京", "440300" to "深圳", "440100" to "广州",
    "330100" to "杭州", "510100" to "成都", "420100" to "武汉", "320100" to "南京",
    "610100" to "西安", "500000" to "重庆", "320500" to "苏州", "430100" to "长沙",
    "350200" to "厦门", "120000" to "天津", "370200" to "青岛",
)

data class EventPage(
    val items: List<EventSummary>,
    val total: Int,
    val nextCursor: String?,
    val hasMore: Boolean,
)

data class OrganizerBrief(
    val id: String,
    val name: String,
    val avatarUrl: String? = null,
    val bio: String? = null,
)

data class TicketType(
    val id: String,
    val eventId: String,
    val name: String,
    val description: String? = null,
    val priceAmount: String? = null,
    val currency: String = "CNY",
    val saleStartTime: String? = null,
    val saleEndTime: String? = null,
    val minPerOrder: Int = 1,
    val maxPerOrder: Int = 4,
    val saleStatus: String = "ON_SALE",
    val remainingStock: Int? = null,
    val active: Boolean = true,
)

data class EventDetail(
    val summary: EventSummary,
    val description: String = "",
    val cancelReason: String? = null,
    val organizer: OrganizerBrief,
    val galleryUrls: List<String> = emptyList(),
    val ticketTypes: List<TicketType> = emptyList(),
)

data class Organizer(
    val id: String,
    val name: String,
    val bio: String? = null,
    val avatarUrl: String? = null,
    val organizerStatus: String = "APPROVED",
    val eventCount: Int = 0,
)

enum class TargetType(val apiValue: String) {
    EVENT("EVENT"),
    ORGANIZER("ORGANIZER"),
    ;

    companion object {
        fun fromApiValue(value: String?): TargetType? =
            entries.firstOrNull { it.apiValue.equals(value?.trim(), ignoreCase = true) }
    }
}

data class TargetSnapshot(
    val id: String,
    val targetType: String,
    val title: String?,
    val coverUrl: String? = null,
    val subtitle: String? = null,
    val startTime: String? = null,
    val endTime: String? = null,
    val saleStartTime: String? = null,
    val saleEndTime: String? = null,
    val cityCode: String? = null,
    val venueName: String? = null,
    val eventVersion: Int? = null,
    val eventStatus: String? = null,
    val organizerName: String? = null,
    val organizerAvatarUrl: String? = null,
    val organizerBio: String? = null,
)

data class ReminderRule(
    val id: String,
    val ruleCode: String,
    val offsetMinutes: Int,
    val enabled: Boolean,
    val mandatory: Boolean,
)

data class Subscription(
    val id: String,
    val targetType: String,
    val targetId: String,
    val subscriptionStatus: String,
    val createTime: String? = null,
    val target: TargetSnapshot? = null,
    val rules: List<ReminderRule> = emptyList(),
) {
    val isActive: Boolean get() = subscriptionStatus.equals("ACTIVE", ignoreCase = true)

    /** 取消订阅 / 重新订阅时使用的目标类型。 */
    val targetTypeEnum: TargetType? get() = TargetType.fromApiValue(targetType)
}

data class SubscriptionStatus(
    val subscribed: Boolean,
    val subscriptionId: String? = null,
    val rules: List<ReminderRule> = emptyList(),
)

data class RuleUpdate(
    val ruleCode: String,
    val offsetMinutes: Int,
    val enabled: Boolean,
)

data class SubscriberCount(
    val organizerId: String,
    val count: Int,
)

data class AppNotification(
    val id: String,
    val notificationType: String,
    val templateCode: String,
    val title: String,
    val content: String,
    val targetType: String? = null,
    val targetId: String? = null,
    val routePath: String? = null,
    val read: Boolean = false,
    val createTime: String? = null,
    val readTime: String? = null,
)

data class NotificationPage(
    val items: List<AppNotification>,
    val nextCursor: String? = null,
    val hasMore: Boolean = false,
    val unreadCount: Int = 0,
)

data class OrderItem(
    val ticketTypeId: String,
    val ticketTypeName: String? = null,
    val quantity: Int = 0,
    val unitAmount: String? = null,
    val subtotalAmount: String? = null,
)

data class Order(
    val id: String,
    val orderNo: String,
    val orderStatus: String,
    val canPay: Boolean = false,
    val closeReason: String? = null,
    val eventId: String = "",
    val eventTitle: String? = null,
    val coverUrl: String? = null,
    val venueName: String? = null,
    val startTime: String? = null,
    val endTime: String? = null,
    val items: List<OrderItem> = emptyList(),
    val itemCount: Int = 0,
    val totalAmount: String? = null,
    val discountAmount: String? = null,
    val payableAmount: String? = null,
    val paidAmount: String? = null,
    val currency: String = "CNY",
    val voucherCode: String? = null,
    val expireTime: String? = null,
    val paidTime: String? = null,
    val closedTime: String? = null,
    val createTime: String? = null,
) {
    val isPaid: Boolean get() = orderStatus.equals("PAID", ignoreCase = true)
    val isRefunded: Boolean get() = orderStatus.equals("REFUNDED", ignoreCase = true)
    val isClosed: Boolean get() = orderStatus.equals("CLOSED", ignoreCase = true)
}

data class OrderPage(
    val items: List<Order>,
    val nextCursor: String? = null,
    val hasMore: Boolean = false,
)

data class PayInfo(
    val orderId: String,
    val orderNo: String,
    val paymentNo: String,
    val channel: String,
    val paymentStatus: String,
    val amount: String? = null,
    val mock: Boolean = false,
    val payParams: Map<String, String> = emptyMap(),
)

data class VoucherCheck(
    val valid: Boolean,
    val code: String? = null,
    val name: String? = null,
    val discountAmount: String? = null,
    val message: String? = null,
)

data class Ticket(
    val id: String,
    val ticketNo: String,
    val ticketCode: String,
    val orderId: String,
    val orderNo: String,
    val eventId: String,
    val ticketTypeId: String,
    val ticketTypeName: String? = null,
    val ticketStatus: String = "VALID",
    val eventTitle: String? = null,
    val venueName: String? = null,
    val startTime: String? = null,
    val endTime: String? = null,
    val coverUrl: String? = null,
    val issuedTime: String? = null,
    val usedTime: String? = null,
)
