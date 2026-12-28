package com.evenro.eventbooking.testutil

import com.evenro.eventbooking.core.common.EventQuery
import com.evenro.eventbooking.core.data.AuthRepository
import com.evenro.eventbooking.core.data.CatalogRepository
import com.evenro.eventbooking.core.data.NotificationRepository
import com.evenro.eventbooking.core.data.RegisterResult
import com.evenro.eventbooking.core.data.SubscriptionRepository
import com.evenro.eventbooking.core.data.UserRepository
import com.evenro.eventbooking.core.datastore.AuthSessionState
import com.evenro.eventbooking.core.datastore.SessionSource
import com.evenro.eventbooking.core.model.EventDetail
import com.evenro.eventbooking.core.model.EventPage
import com.evenro.eventbooking.core.model.EventSummary
import com.evenro.eventbooking.core.model.NotificationPage
import com.evenro.eventbooking.core.model.Organizer
import com.evenro.eventbooking.core.model.RuleUpdate
import com.evenro.eventbooking.core.model.SubscriberCount
import com.evenro.eventbooking.core.model.Subscription
import com.evenro.eventbooking.core.model.SubscriptionStatus
import com.evenro.eventbooking.core.model.TargetType
import com.evenro.eventbooking.core.model.TicketType
import com.evenro.eventbooking.core.model.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeSessionSource(initial: AuthSessionState = AuthSessionState()) : SessionSource {
    val state = MutableStateFlow(initial)
    override val session: Flow<AuthSessionState> = state
    override fun currentToken(): String? = state.value.accessToken
}

fun sampleUser(
    id: String = "u1",
    onboardingCompleted: Boolean = true,
    cityCode: String? = "310000",
    cityName: String? = "上海",
    interests: List<String> = emptyList(),
): UserProfile = UserProfile(
    id = id,
    email = "lin@example.com",
    displayName = "林夏",
    cityCode = cityCode,
    cityName = cityName,
    countryCode = "CN",
    interests = interests,
    onboardingCompleted = onboardingCompleted,
    emailVerified = true,
)

fun sampleEvent(id: String = "e1", title: String = "城市热浪音乐节 2026"): EventSummary = EventSummary(
    id = id,
    title = title,
    categoryCode = "MUSIC",
    coverUrl = null,
    startTime = "2026-10-25T11:30:00Z",
    endTime = "2026-10-27T13:00:00Z",
    saleStartTime = null,
    saleEndTime = null,
    venueName = "世博公园",
    address = null,
    cityCode = "310000",
    organizerId = "org-1",
    organizerName = "Evenro 音乐现场",
    priceMin = "299.00",
    priceMax = "599.00",
)

class FakeAuthRepository : AuthRepository {
    var loginResult: Result<UserProfile> = Result.failure(IllegalStateException("not configured"))
    var registerResult: Result<RegisterResult> = Result.failure(IllegalStateException("not configured"))
    var verifyResult: Result<UserProfile> = Result.failure(IllegalStateException("not configured"))
    var resendResult: Result<Unit> = Result.success(Unit)
    var logoutResult: Result<Unit> = Result.success(Unit)
    var requestResetResult: Result<Unit> = Result.success(Unit)
    var confirmResetResult: Result<Unit> = Result.success(Unit)

    val loginCalls = mutableListOf<Pair<String, String>>()
    val registerCalls = mutableListOf<List<String>>()
    val verifyCalls = mutableListOf<Pair<String, String>>()
    val resendCalls = mutableListOf<String>()
    var logoutCalls = 0
    val resetRequestCalls = mutableListOf<String>()
    val resetConfirmCalls = mutableListOf<List<String>>()

    override suspend fun register(displayName: String, email: String, password: String, confirmPassword: String): Result<RegisterResult> {
        registerCalls += listOf(displayName, email, password, confirmPassword)
        return registerResult
    }

    override suspend fun resendVerification(email: String): Result<Unit> {
        resendCalls += email
        return resendResult
    }

    override suspend fun verifyEmail(email: String, code: String): Result<UserProfile> {
        verifyCalls += email to code
        return verifyResult
    }

    override suspend fun login(email: String, password: String): Result<UserProfile> {
        loginCalls += email to password
        return loginResult
    }

    override suspend fun logout(): Result<Unit> {
        logoutCalls += 1
        return logoutResult
    }

    override suspend fun requestPasswordReset(email: String): Result<Unit> {
        resetRequestCalls += email
        return requestResetResult
    }

    override suspend fun confirmPasswordReset(email: String, code: String, newPassword: String): Result<Unit> {
        resetConfirmCalls += listOf(email, code, newPassword)
        return confirmResetResult
    }
}

data class ProfileUpdateCall(
    val displayName: String?,
    val cityCode: String?,
    val countryCode: String?,
    val bio: String?,
    val onboardingCompleted: Boolean?,
)

class FakeUserRepository : UserRepository {
    var meResult: Result<UserProfile> = Result.failure(IllegalStateException("not configured"))
    var updateProfileResult: Result<UserProfile> = Result.failure(IllegalStateException("not configured"))
    var updateInterestsResult: Result<UserProfile> = Result.failure(IllegalStateException("not configured"))

    val profileCalls = mutableListOf<ProfileUpdateCall>()
    val interestsCalls = mutableListOf<List<String>>()

    override suspend fun me(): Result<UserProfile> = meResult

    override suspend fun updateProfile(
        displayName: String?,
        cityCode: String?,
        countryCode: String?,
        bio: String?,
        onboardingCompleted: Boolean?,
    ): Result<UserProfile> {
        profileCalls += ProfileUpdateCall(displayName, cityCode, countryCode, bio, onboardingCompleted)
        return updateProfileResult
    }

    override suspend fun updateInterests(categoryCodes: List<String>): Result<UserProfile> {
        interestsCalls += categoryCodes
        return updateInterestsResult
    }
}

class FakeCatalogRepository : CatalogRepository {
    var eventsHandler: (EventQuery) -> Result<EventPage> = { Result.success(EventPage(emptyList(), 0, null, false)) }
    var detailResult: Result<EventDetail> = Result.failure(IllegalStateException("not configured"))
    var organizerResult: Result<Organizer> = Result.failure(IllegalStateException("not configured"))
    var organizerEventsHandler: (String?) -> Result<EventPage> = { Result.success(EventPage(emptyList(), 0, null, false)) }
    var ticketTypesResult: Result<List<TicketType>> = Result.success(emptyList())

    val queries = mutableListOf<EventQuery>()
    val organizerEventsCursors = mutableListOf<String?>()

    override suspend fun events(query: EventQuery): Result<EventPage> {
        queries += query
        return eventsHandler(query)
    }

    override suspend fun eventDetail(eventId: String): Result<EventDetail> = detailResult

    override suspend fun organizer(organizerId: String): Result<Organizer> = organizerResult

    override suspend fun organizerEvents(organizerId: String, scope: String, cursor: String?, limit: Int): Result<EventPage> {
        organizerEventsCursors += cursor
        return organizerEventsHandler(cursor)
    }

    override suspend fun ticketTypes(eventId: String): Result<List<TicketType>> = ticketTypesResult
}

class FakeSubscriptionRepository : SubscriptionRepository {
    var listHandler: (TargetType?) -> Result<List<Subscription>> = { Result.success(emptyList()) }
    var subscribeResult: Result<Subscription> = Result.failure(IllegalStateException("not configured"))
    var unsubscribeResult: Result<Unit> = Result.success(Unit)
    var statusResult: Result<SubscriptionStatus> = Result.success(SubscriptionStatus(subscribed = false))
    var updateRulesResult: Result<Subscription> = Result.failure(IllegalStateException("not configured"))
    var subscriberCountResult: Result<SubscriberCount> = Result.success(SubscriberCount("org-1", 0))

    val subscribeCalls = mutableListOf<Pair<TargetType, String>>()
    val unsubscribeCalls = mutableListOf<Pair<TargetType, String>>()
    val updateRulesCalls = mutableListOf<Pair<String, List<RuleUpdate>>>()
    val listCalls = mutableListOf<TargetType?>()

    override suspend fun subscribe(targetType: TargetType, targetId: String): Result<Subscription> {
        subscribeCalls += targetType to targetId
        return subscribeResult
    }

    override suspend fun unsubscribe(targetType: TargetType, targetId: String): Result<Unit> {
        unsubscribeCalls += targetType to targetId
        return unsubscribeResult
    }

    override suspend fun list(targetType: TargetType?): Result<List<Subscription>> {
        listCalls += targetType
        return listHandler(targetType)
    }

    override suspend fun status(targetType: TargetType, targetId: String): Result<SubscriptionStatus> = statusResult

    override suspend fun updateRules(subscriptionId: String, rules: List<RuleUpdate>): Result<Subscription> {
        updateRulesCalls += subscriptionId to rules
        return updateRulesResult
    }

    override suspend fun subscriberCount(organizerId: String): Result<SubscriberCount> = subscriberCountResult
}

class FakeNotificationRepository : NotificationRepository {
    var pageHandler: (String?) -> Result<NotificationPage> = { Result.success(NotificationPage(emptyList(), null, false, 0)) }
    var unreadCountResult: Result<Int> = Result.success(0)
    var markReadResult: Result<Unit> = Result.success(Unit)
    var markAllReadResult: Result<Int> = Result.success(0)

    val pageCalls = mutableListOf<String?>()
    val markReadCalls = mutableListOf<String>()
    var markAllReadCalls = 0

    override suspend fun page(cursor: String?, limit: Int): Result<NotificationPage> {
        pageCalls += cursor
        return pageHandler(cursor)
    }

    override suspend fun unreadCount(): Result<Int> = unreadCountResult

    override suspend fun markRead(notificationId: String): Result<Unit> {
        markReadCalls += notificationId
        return markReadResult
    }

    override suspend fun markAllRead(): Result<Int> {
        markAllReadCalls += 1
        return markAllReadResult
    }
}
