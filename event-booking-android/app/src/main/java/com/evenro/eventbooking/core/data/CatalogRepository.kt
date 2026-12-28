package com.evenro.eventbooking.core.data

import com.evenro.eventbooking.core.common.EventQuery
import com.evenro.eventbooking.core.model.EventDetail
import com.evenro.eventbooking.core.model.EventPage
import com.evenro.eventbooking.core.model.Organizer
import com.evenro.eventbooking.core.model.TicketType
import com.evenro.eventbooking.core.network.ApiExecutor
import com.evenro.eventbooking.core.network.api.CatalogApi
import com.evenro.eventbooking.core.network.api.TicketingApi
import com.evenro.eventbooking.core.network.dto.toDomain
import com.evenro.eventbooking.di.IoDispatcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

interface CatalogRepository {
    suspend fun events(query: EventQuery): Result<EventPage>
    suspend fun eventDetail(eventId: String): Result<EventDetail>
    suspend fun organizer(organizerId: String): Result<Organizer>
    suspend fun organizerEvents(
        organizerId: String,
        scope: String = "upcoming",
        cursor: String? = null,
        limit: Int = 10,
    ): Result<EventPage>

    suspend fun ticketTypes(eventId: String): Result<List<TicketType>>
}

class DefaultCatalogRepository @Inject constructor(
    private val catalogApi: CatalogApi,
    private val ticketingApi: TicketingApi,
    private val apiExecutor: ApiExecutor,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : CatalogRepository {

    override suspend fun events(query: EventQuery): Result<EventPage> = withContext(ioDispatcher) {
        apiExecutor.call {
            catalogApi.events(
                q = query.q,
                categories = query.categories.takeIf { it.isNotEmpty() },
                dateFrom = query.dateFrom,
                dateTo = query.dateTo,
                city = query.cityCode,
                minPrice = query.minPrice,
                maxPrice = query.maxPrice,
                scope = query.scope,
                cursor = query.cursor,
                limit = query.limit,
            )
        }.map { it.toDomain() }
    }

    override suspend fun eventDetail(eventId: String): Result<EventDetail> = withContext(ioDispatcher) {
        apiExecutor.call { catalogApi.eventDetail(eventId) }.map { it.toDomain() }
    }

    override suspend fun organizer(organizerId: String): Result<Organizer> = withContext(ioDispatcher) {
        apiExecutor.call { catalogApi.organizer(organizerId) }.map { it.toDomain() }
    }

    override suspend fun organizerEvents(
        organizerId: String,
        scope: String,
        cursor: String?,
        limit: Int,
    ): Result<EventPage> = withContext(ioDispatcher) {
        apiExecutor.call {
            catalogApi.organizerEvents(organizerId, scope = scope, cursor = cursor, limit = limit)
        }.map { it.toDomain() }
    }

    override suspend fun ticketTypes(eventId: String): Result<List<TicketType>> = withContext(ioDispatcher) {
        apiExecutor.call { ticketingApi.ticketTypes(eventId) }.map { list -> list.map { it.toDomain() } }
    }
}
