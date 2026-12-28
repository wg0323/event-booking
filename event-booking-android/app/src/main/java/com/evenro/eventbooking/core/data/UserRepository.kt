package com.evenro.eventbooking.core.data

import com.evenro.eventbooking.core.datastore.SessionManager
import com.evenro.eventbooking.core.model.UserProfile
import com.evenro.eventbooking.core.network.ApiException
import com.evenro.eventbooking.core.network.ApiExecutor
import com.evenro.eventbooking.core.network.ErrorCodes
import com.evenro.eventbooking.core.network.api.UserApi
import com.evenro.eventbooking.core.network.dto.UpdateInterestsRequest
import com.evenro.eventbooking.core.network.dto.UpdateProfileRequest
import com.evenro.eventbooking.core.network.dto.toDomain
import com.evenro.eventbooking.di.IoDispatcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

interface UserRepository {
    suspend fun me(): Result<UserProfile>

    suspend fun updateProfile(
        displayName: String? = null,
        cityCode: String? = null,
        countryCode: String? = null,
        bio: String? = null,
        onboardingCompleted: Boolean? = null,
    ): Result<UserProfile>

    suspend fun updateInterests(categoryCodes: List<String>): Result<UserProfile>
}

class DefaultUserRepository @Inject constructor(
    private val userApi: UserApi,
    private val apiExecutor: ApiExecutor,
    private val sessionManager: SessionManager,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : UserRepository {

    override suspend fun me(): Result<UserProfile> = withContext(ioDispatcher) {
        val result = apiExecutor.call { userApi.me() }
        if (result.isSuccess) {
            val profile = result.getOrThrow().toDomain()
            sessionManager.updateUser(profile)
            Result.success(profile)
        } else {
            Result.failure(result.exceptionOrNull() ?: ApiException(ErrorCodes.UNKNOWN))
        }
    }

    override suspend fun updateProfile(
        displayName: String?,
        cityCode: String?,
        countryCode: String?,
        bio: String?,
        onboardingCompleted: Boolean?,
    ): Result<UserProfile> = withContext(ioDispatcher) {
        val body = UpdateProfileRequest(
            displayName = displayName?.trim()?.takeIf { it.isNotEmpty() },
            cityCode = cityCode?.trim()?.takeIf { it.isNotEmpty() },
            countryCode = countryCode?.trim()?.takeIf { it.isNotEmpty() },
            bio = bio?.trim(),
            onboardingCompleted = onboardingCompleted,
        )
        val result = apiExecutor.call { userApi.updateMe(body) }
        if (result.isSuccess) {
            val profile = result.getOrThrow().toDomain()
            sessionManager.updateUser(profile)
            Result.success(profile)
        } else {
            Result.failure(result.exceptionOrNull() ?: ApiException(ErrorCodes.UNKNOWN))
        }
    }

    override suspend fun updateInterests(categoryCodes: List<String>): Result<UserProfile> = withContext(ioDispatcher) {
        val result = apiExecutor.call { userApi.updateInterests(UpdateInterestsRequest(categoryCodes)) }
        if (result.isSuccess) {
            val profile = result.getOrThrow().toDomain()
            sessionManager.updateUser(profile)
            Result.success(profile)
        } else {
            Result.failure(result.exceptionOrNull() ?: ApiException(ErrorCodes.UNKNOWN))
        }
    }
}
