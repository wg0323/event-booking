package com.evenro.eventbooking.core.network.api

import com.evenro.eventbooking.core.network.ApiEnvelope
import com.evenro.eventbooking.core.network.dto.EmailRequest
import com.evenro.eventbooking.core.network.dto.EventDetailDto
import com.evenro.eventbooking.core.network.dto.EventPageDto
import com.evenro.eventbooking.core.network.dto.LoginRequest
import com.evenro.eventbooking.core.network.dto.NotificationPageDto
import com.evenro.eventbooking.core.network.dto.OrganizerDto
import com.evenro.eventbooking.core.network.dto.PasswordResetConfirmRequest
import com.evenro.eventbooking.core.network.dto.PasswordResetRequest
import com.evenro.eventbooking.core.network.dto.ReadAllDto
import com.evenro.eventbooking.core.network.dto.RegisterDto
import com.evenro.eventbooking.core.network.dto.RegisterRequest
import com.evenro.eventbooking.core.network.dto.SubscriberCountDto
import com.evenro.eventbooking.core.network.dto.SubscriptionDto
import com.evenro.eventbooking.core.network.dto.SubscriptionListDto
import com.evenro.eventbooking.core.network.dto.SubscriptionStatusDto
import com.evenro.eventbooking.core.network.dto.TicketTypeDto
import com.evenro.eventbooking.core.network.dto.TokenDto
import com.evenro.eventbooking.core.network.dto.UnreadCountDto
import com.evenro.eventbooking.core.network.dto.UpdateInterestsRequest
import com.evenro.eventbooking.core.network.dto.UpdateProfileRequest
import com.evenro.eventbooking.core.network.dto.UpdateRulesRequest
import com.evenro.eventbooking.core.network.dto.UserProfileDto
import com.evenro.eventbooking.core.network.dto.VerifyEmailRequest
import com.evenro.eventbooking.core.network.dto.CreateOrderRequest
import com.evenro.eventbooking.core.network.dto.MockNotifyRequest
import com.evenro.eventbooking.core.network.dto.MockNotifyResultDto
import com.evenro.eventbooking.core.network.dto.OrderDto
import com.evenro.eventbooking.core.network.dto.OrderPageDto
import com.evenro.eventbooking.core.network.dto.PayDto
import com.evenro.eventbooking.core.network.dto.PayRequest
import com.evenro.eventbooking.core.network.dto.TicketDto
import com.evenro.eventbooking.core.network.dto.VoucherValidateDto
import com.evenro.eventbooking.core.network.dto.VoucherValidateRequest
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface AuthApi {
    @POST("auth/register")
    suspend fun register(@Body body: RegisterRequest): ApiEnvelope<RegisterDto>

    @POST("auth/email-verifications")
    suspend fun resendEmailVerification(@Body body: EmailRequest): ApiEnvelope<Unit>

    @POST("auth/email-verifications/verify")
    suspend fun verifyEmail(@Body body: VerifyEmailRequest): ApiEnvelope<TokenDto>

    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): ApiEnvelope<TokenDto>

    @POST("auth/logout")
    suspend fun logout(): ApiEnvelope<Unit>

    @POST("auth/password-reset/request")
    suspend fun requestPasswordReset(@Body body: PasswordResetRequest): ApiEnvelope<Unit>

    @POST("auth/password-reset/confirm")
    suspend fun confirmPasswordReset(@Body body: PasswordResetConfirmRequest): ApiEnvelope<Unit>
}

interface UserApi {
    @GET("api/user/users/me")
    suspend fun me(): ApiEnvelope<UserProfileDto>

    @PATCH("api/user/users/me")
    suspend fun updateMe(@Body body: UpdateProfileRequest): ApiEnvelope<UserProfileDto>

    @PUT("api/user/users/me/interests")
    suspend fun updateInterests(@Body body: UpdateInterestsRequest): ApiEnvelope<UserProfileDto>
}

interface CatalogApi {
    @GET("api/catalog/events")
    suspend fun events(
        @Query("q") q: String? = null,
        @Query("category") categories: List<String>? = null,
        @Query("dateFrom") dateFrom: String? = null,
        @Query("dateTo") dateTo: String? = null,
        @Query("city") city: String? = null,
        @Query("minPrice") minPrice: String? = null,
        @Query("maxPrice") maxPrice: String? = null,
        @Query("scope") scope: String? = null,
        @Query("cursor") cursor: String? = null,
        @Query("limit") limit: Int? = null,
    ): ApiEnvelope<EventPageDto>

    @GET("api/catalog/events/{eventId}")
    suspend fun eventDetail(@Path("eventId") eventId: String): ApiEnvelope<EventDetailDto>

    @GET("api/catalog/organizers/{organizerId}")
    suspend fun organizer(@Path("organizerId") organizerId: String): ApiEnvelope<OrganizerDto>

    @GET("api/catalog/organizers/{organizerId}/events")
    suspend fun organizerEvents(
        @Path("organizerId") organizerId: String,
        @Query("scope") scope: String? = null,
        @Query("cursor") cursor: String? = null,
        @Query("limit") limit: Int? = null,
    ): ApiEnvelope<EventPageDto>
}

interface TicketingApi {
    @GET("api/ticketing/events/{eventId}/ticket-types")
    suspend fun ticketTypes(@Path("eventId") eventId: String): ApiEnvelope<List<TicketTypeDto>>

    @GET("api/ticketing/users/me/tickets")
    suspend fun myTickets(
        @Query("status") status: String? = null,
        @Query("cursor") cursor: String? = null,
        @Query("limit") limit: Int? = 20,
    ): ApiEnvelope<List<TicketDto>>

    @GET("api/ticketing/orders/{orderId}/tickets")
    suspend fun orderTickets(@Path("orderId") orderId: String): ApiEnvelope<List<TicketDto>>
}

interface OrderApi {
    @POST("api/order/orders")
    suspend fun createOrder(@Body body: CreateOrderRequest): ApiEnvelope<OrderDto>

    @POST("api/order/orders/{orderId}/pay")
    suspend fun payOrder(@Path("orderId") orderId: String, @Body body: PayRequest): ApiEnvelope<PayDto>

    @GET("api/order/orders/{orderId}")
    suspend fun orderDetail(@Path("orderId") orderId: String): ApiEnvelope<OrderDto>

    @GET("api/order/orders")
    suspend fun orders(
        @Query("status") status: String? = null,
        @Query("cursor") cursor: String? = null,
        @Query("limit") limit: Int? = 20,
    ): ApiEnvelope<OrderPageDto>

    @POST("api/order/orders/{orderId}/cancel")
    suspend fun cancelOrder(@Path("orderId") orderId: String): ApiEnvelope<OrderDto>

    @POST("api/order/vouchers/validate")
    suspend fun validateVoucher(@Body body: VoucherValidateRequest): ApiEnvelope<VoucherValidateDto>
}

interface PaymentDevApi {
    @POST("api/payment/dev/mock/payments/{paymentNo}/notify")
    suspend fun mockNotify(
        @Path("paymentNo") paymentNo: String,
        @Body body: MockNotifyRequest,
    ): ApiEnvelope<MockNotifyResultDto>
}

interface SubscriptionApi {
    @PUT("api/subscription/subscriptions/{targetType}/{targetId}")
    suspend fun subscribe(
        @Path("targetType") targetType: String,
        @Path("targetId") targetId: String,
    ): ApiEnvelope<SubscriptionDto>

    @DELETE("api/subscription/subscriptions/{targetType}/{targetId}")
    suspend fun unsubscribe(
        @Path("targetType") targetType: String,
        @Path("targetId") targetId: String,
    ): ApiEnvelope<Unit>

    @GET("api/subscription/subscriptions")
    suspend fun list(@Query("targetType") targetType: String? = null): ApiEnvelope<SubscriptionListDto>

    @GET("api/subscription/subscriptions/status")
    suspend fun status(
        @Query("targetType") targetType: String,
        @Query("targetId") targetId: String,
    ): ApiEnvelope<SubscriptionStatusDto>

    @PATCH("api/subscription/subscriptions/{id}/rules")
    suspend fun updateRules(
        @Path("id") subscriptionId: String,
        @Body body: UpdateRulesRequest,
    ): ApiEnvelope<SubscriptionDto>

    @GET("api/subscription/organizers/{organizerId}/subscriber-count")
    suspend fun subscriberCount(@Path("organizerId") organizerId: String): ApiEnvelope<SubscriberCountDto>
}

interface NotificationApi {
    @GET("api/notification/notifications")
    suspend fun list(
        @Query("cursor") cursor: String? = null,
        @Query("limit") limit: Int = 20,
        @Query("unreadOnly") unreadOnly: Boolean = false,
    ): ApiEnvelope<NotificationPageDto>

    @GET("api/notification/notifications/unread-count")
    suspend fun unreadCount(): ApiEnvelope<UnreadCountDto>

    @POST("api/notification/notifications/{id}/read")
    suspend fun markRead(@Path("id") notificationId: String): ApiEnvelope<Unit>

    @POST("api/notification/notifications/read-all")
    suspend fun markAllRead(): ApiEnvelope<ReadAllDto>
}
