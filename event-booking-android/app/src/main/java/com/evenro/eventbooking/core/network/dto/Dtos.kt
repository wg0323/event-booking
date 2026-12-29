package com.evenro.eventbooking.core.network.dto

import kotlinx.serialization.Serializable

// ---------------- auth / user ----------------

@Serializable
data class RegisterRequest(
    val displayName: String,
    val email: String,
    val password: String,
    val confirmPassword: String,
)

@Serializable
data class RegisterDto(
    val email: String = "",
    val expiresInSeconds: Int = 600,
    val resendAfterSeconds: Int = 60,
)

@Serializable
data class EmailRequest(val email: String)

@Serializable
data class VerifyEmailRequest(val email: String, val code: String)

@Serializable
data class LoginRequest(
    val email: String,
    val password: String,
    val deviceId: String? = null,
    val deviceName: String? = null,
)

@Serializable
data class TokenDto(
    val accessToken: String = "",
    val refreshToken: String = "",
    val tokenType: String = "Bearer",
    val expiresInSeconds: Long = 0,
    val user: UserProfileDto = UserProfileDto(),
)

@Serializable
data class UserProfileDto(
    val id: String = "",
    val email: String = "",
    val displayName: String = "",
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

@Serializable
data class PasswordResetRequest(val email: String)

@Serializable
data class PasswordResetConfirmRequest(
    val email: String,
    val code: String,
    val newPassword: String,
)

@Serializable
data class UpdateProfileRequest(
    val displayName: String? = null,
    val birthDate: String? = null,
    val cityCode: String? = null,
    val countryCode: String? = null,
    val bio: String? = null,
    val onboardingCompleted: Boolean? = null,
)

@Serializable
data class UpdateInterestsRequest(val categoryCodes: List<String>)

// ---------------- catalog / ticketing ----------------

@Serializable
data class EventSummaryDto(
    val id: String = "",
    val title: String = "",
    val categoryCode: String = "",
    val coverUrl: String? = null,
    val startTime: String? = null,
    val endTime: String? = null,
    val saleStartTime: String? = null,
    val saleEndTime: String? = null,
    val venueName: String? = null,
    val address: String? = null,
    val cityCode: String? = null,
    val organizerId: String = "",
    val organizerName: String? = null,
    val priceMin: String? = null,
    val priceMax: String? = null,
    val currency: String = "CNY",
    val priceAvailable: Boolean = true,
    val eventStatus: String = "PUBLISHED",
    val eventVersion: Int = 0,
)

@Serializable
data class EventPageDto(
    val items: List<EventSummaryDto> = emptyList(),
    val total: Int = 0,
    val nextCursor: String? = null,
    val hasMore: Boolean = false,
)

@Serializable
data class OrganizerBriefDto(
    val id: String = "",
    val name: String = "",
    val avatarUrl: String? = null,
    val bio: String? = null,
)

@Serializable
data class TicketTypeDto(
    val id: String = "",
    val eventId: String = "",
    val name: String = "",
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

@Serializable
data class EventDetailDto(
    val id: String = "",
    val title: String = "",
    val categoryCode: String = "",
    val coverUrl: String? = null,
    val startTime: String? = null,
    val endTime: String? = null,
    val saleStartTime: String? = null,
    val saleEndTime: String? = null,
    val venueName: String? = null,
    val address: String? = null,
    val cityCode: String? = null,
    val organizerId: String = "",
    val organizerName: String? = null,
    val priceMin: String? = null,
    val priceMax: String? = null,
    val currency: String = "CNY",
    val priceAvailable: Boolean = true,
    val eventStatus: String = "PUBLISHED",
    val eventVersion: Int = 0,
    val description: String = "",
    val cancelReason: String? = null,
    val organizer: OrganizerBriefDto = OrganizerBriefDto(),
    val galleryUrls: List<String> = emptyList(),
    val ticketTypes: List<TicketTypeDto> = emptyList(),
)

@Serializable
data class OrganizerDto(
    val id: String = "",
    val name: String = "",
    val bio: String? = null,
    val avatarUrl: String? = null,
    val organizerStatus: String = "APPROVED",
    val eventCount: Int = 0,
)

// ---------------- subscription ----------------

@Serializable
data class RuleDto(
    val id: String = "",
    val ruleCode: String = "",
    val offsetMinutes: Int = 0,
    val enabled: Boolean = false,
    val mandatory: Boolean = false,
)

@Serializable
data class TargetSnapshotDto(
    val id: String = "",
    val targetType: String = "",
    val title: String? = null,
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

@Serializable
data class SubscriptionDto(
    val id: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val subscriptionStatus: String = "",
    val createTime: String? = null,
    val target: TargetSnapshotDto? = null,
    val rules: List<RuleDto> = emptyList(),
)

@Serializable
data class SubscriptionListDto(val items: List<SubscriptionDto> = emptyList())

@Serializable
data class SubscriptionStatusDto(
    val subscribed: Boolean = false,
    val subscriptionId: String? = null,
    val rules: List<RuleDto> = emptyList(),
)

@Serializable
data class RuleUpdateItemDto(
    val ruleCode: String,
    val offsetMinutes: Int,
    val enabled: Boolean,
)

@Serializable
data class UpdateRulesRequest(val rules: List<RuleUpdateItemDto>)

@Serializable
data class SubscriberCountDto(
    val organizerId: String = "",
    val count: Int = 0,
)

// ---------------- notification ----------------

@Serializable
data class NotificationDto(
    val id: String = "",
    val notificationType: String = "",
    val templateCode: String = "",
    val title: String = "",
    val content: String = "",
    val targetType: String? = null,
    val targetId: String? = null,
    val routePath: String? = null,
    val eventVersion: Int? = null,
    val read: Boolean = false,
    val createTime: String? = null,
    val readTime: String? = null,
)

@Serializable
data class NotificationPageDto(
    val items: List<NotificationDto> = emptyList(),
    val nextCursor: String? = null,
    val hasMore: Boolean = false,
    val unreadCount: Int = 0,
)

@Serializable
data class UnreadCountDto(val unreadCount: Int = 0)

@Serializable
data class ReadAllDto(val updatedCount: Int = 0)

// ---------------- order / payment / ticket ----------------

@Serializable
data class OrderItemRequestDto(
    val ticketTypeId: String,
    val quantity: Int,
)

@Serializable
data class CreateOrderRequest(
    val eventId: String,
    val items: List<OrderItemRequestDto>,
    val voucherCode: String? = null,
)

@Serializable
data class OrderItemDto(
    val ticketTypeId: String = "",
    val ticketTypeName: String? = null,
    val quantity: Int = 0,
    val unitAmount: String? = null,
    val subtotalAmount: String? = null,
)

@Serializable
data class OrderDto(
    val id: String = "",
    val orderNo: String = "",
    val orderStatus: String = "",
    val canPay: Boolean = false,
    val closeReason: String? = null,
    val eventId: String = "",
    val eventTitle: String? = null,
    val coverUrl: String? = null,
    val venueName: String? = null,
    val startTime: String? = null,
    val endTime: String? = null,
    val items: List<OrderItemDto> = emptyList(),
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
)

@Serializable
data class OrderPageDto(
    val items: List<OrderDto> = emptyList(),
    val nextCursor: String? = null,
    val hasMore: Boolean = false,
)

@Serializable
data class PayRequest(val channel: String)

@Serializable
data class PayDto(
    val orderId: String = "",
    val orderNo: String = "",
    val paymentNo: String = "",
    val channel: String = "",
    val paymentStatus: String = "",
    val amount: String? = null,
    val mock: Boolean = false,
    val payParams: Map<String, String>? = null,
    val expireTime: String? = null,
)

@Serializable
data class VoucherValidateRequest(
    val code: String,
    val eventId: String,
    val amount: String,
)

@Serializable
data class VoucherValidateDto(
    val valid: Boolean = false,
    val code: String? = null,
    val name: String? = null,
    val discountType: String? = null,
    val discountValue: String? = null,
    val discountAmount: String? = null,
    val minSpendAmount: String? = null,
    val message: String? = null,
)

@Serializable
data class TicketDto(
    val id: String = "",
    val ticketNo: String = "",
    val ticketCode: String = "",
    val orderId: String = "",
    val orderNo: String = "",
    val eventId: String = "",
    val ticketTypeId: String = "",
    val ticketTypeName: String? = null,
    val ticketStatus: String = "VALID",
    val eventTitle: String? = null,
    val venueName: String? = null,
    val startTime: String? = null,
    val endTime: String? = null,
    val coverUrl: String? = null,
    val attendeeName: String? = null,
    val issuedTime: String? = null,
    val usedTime: String? = null,
)

@Serializable
data class MockNotifyRequest(val outcome: String)

@Serializable
data class MockNotifyResultDto(
    val eventId: String = "",
    val eventType: String = "",
    val paymentNo: String = "",
    val httpStatus: Int = 0,
    val responseBody: String = "",
)
