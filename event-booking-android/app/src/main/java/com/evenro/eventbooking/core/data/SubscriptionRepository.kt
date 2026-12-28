package com.evenro.eventbooking.core.data

import com.evenro.eventbooking.core.model.RuleUpdate
import com.evenro.eventbooking.core.model.SubscriberCount
import com.evenro.eventbooking.core.model.Subscription
import com.evenro.eventbooking.core.model.SubscriptionStatus
import com.evenro.eventbooking.core.model.TargetType
import com.evenro.eventbooking.core.network.ApiExecutor
import com.evenro.eventbooking.core.network.api.SubscriptionApi
import com.evenro.eventbooking.core.network.dto.RuleUpdateItemDto
import com.evenro.eventbooking.core.network.dto.UpdateRulesRequest
import com.evenro.eventbooking.core.network.dto.toDomain
import com.evenro.eventbooking.di.IoDispatcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

interface SubscriptionRepository {
    suspend fun subscribe(targetType: TargetType, targetId: String): Result<Subscription>
    suspend fun unsubscribe(targetType: TargetType, targetId: String): Result<Unit>
    suspend fun list(targetType: TargetType? = null): Result<List<Subscription>>
    suspend fun status(targetType: TargetType, targetId: String): Result<SubscriptionStatus>
    suspend fun updateRules(subscriptionId: String, rules: List<RuleUpdate>): Result<Subscription>
    suspend fun subscriberCount(organizerId: String): Result<SubscriberCount>
}

class DefaultSubscriptionRepository @Inject constructor(
    private val subscriptionApi: SubscriptionApi,
    private val apiExecutor: ApiExecutor,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : SubscriptionRepository {

    override suspend fun subscribe(targetType: TargetType, targetId: String): Result<Subscription> =
        withContext(ioDispatcher) {
            apiExecutor.call { subscriptionApi.subscribe(targetType.apiValue, targetId) }.map { it.toDomain() }
        }

    override suspend fun unsubscribe(targetType: TargetType, targetId: String): Result<Unit> =
        withContext(ioDispatcher) {
            apiExecutor.callUnit { subscriptionApi.unsubscribe(targetType.apiValue, targetId) }
        }

    override suspend fun list(targetType: TargetType?): Result<List<Subscription>> = withContext(ioDispatcher) {
        apiExecutor.call { subscriptionApi.list(targetType?.apiValue) }
            .map { dto -> dto.items.map { it.toDomain() } }
    }

    override suspend fun status(targetType: TargetType, targetId: String): Result<SubscriptionStatus> =
        withContext(ioDispatcher) {
            apiExecutor.call { subscriptionApi.status(targetType.apiValue, targetId) }.map { it.toDomain() }
        }

    override suspend fun updateRules(subscriptionId: String, rules: List<RuleUpdate>): Result<Subscription> =
        withContext(ioDispatcher) {
            val body = UpdateRulesRequest(
                rules = rules.map { RuleUpdateItemDto(it.ruleCode, it.offsetMinutes, it.enabled) },
            )
            apiExecutor.call { subscriptionApi.updateRules(subscriptionId, body) }.map { it.toDomain() }
        }

    override suspend fun subscriberCount(organizerId: String): Result<SubscriberCount> = withContext(ioDispatcher) {
        apiExecutor.call { subscriptionApi.subscriberCount(organizerId) }.map { it.toDomain() }
    }
}
