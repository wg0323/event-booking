package com.evenro.eventbooking.core.data

import com.evenro.eventbooking.core.datastore.SessionManager
import com.evenro.eventbooking.core.model.UserProfile
import com.evenro.eventbooking.core.network.ApiException
import com.evenro.eventbooking.core.network.ApiExecutor
import com.evenro.eventbooking.core.network.ErrorCodes
import com.evenro.eventbooking.core.network.api.AuthApi
import com.evenro.eventbooking.core.network.dto.EmailRequest
import com.evenro.eventbooking.core.network.dto.LoginRequest
import com.evenro.eventbooking.core.network.dto.PasswordResetConfirmRequest
import com.evenro.eventbooking.core.network.dto.PasswordResetRequest
import com.evenro.eventbooking.core.network.dto.RegisterRequest
import com.evenro.eventbooking.core.network.dto.VerifyEmailRequest
import com.evenro.eventbooking.core.network.dto.toDomain
import com.evenro.eventbooking.di.IoDispatcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class RegisterResult(
    val email: String,
    val expiresInSeconds: Int,
    val resendAfterSeconds: Int,
)

interface AuthRepository {
    suspend fun register(
        displayName: String,
        email: String,
        password: String,
        confirmPassword: String,
    ): Result<RegisterResult>

    suspend fun resendVerification(email: String): Result<Unit>
    suspend fun verifyEmail(email: String, code: String): Result<UserProfile>
    suspend fun login(email: String, password: String): Result<UserProfile>
    suspend fun logout(): Result<Unit>
    suspend fun requestPasswordReset(email: String): Result<Unit>
    suspend fun confirmPasswordReset(email: String, code: String, newPassword: String): Result<Unit>
}

class DefaultAuthRepository @Inject constructor(
    private val authApi: AuthApi,
    private val apiExecutor: ApiExecutor,
    private val sessionManager: SessionManager,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : AuthRepository {

    override suspend fun register(
        displayName: String,
        email: String,
        password: String,
        confirmPassword: String,
    ): Result<RegisterResult> = withContext(ioDispatcher) {
        val trimmedEmail = email.trim()
        apiExecutor.call {
            authApi.register(RegisterRequest(displayName.trim(), trimmedEmail, password, confirmPassword))
        }.map { dto ->
            RegisterResult(
                email = dto.email.ifBlank { trimmedEmail },
                expiresInSeconds = dto.expiresInSeconds,
                resendAfterSeconds = dto.resendAfterSeconds,
            )
        }
    }

    override suspend fun resendVerification(email: String): Result<Unit> = withContext(ioDispatcher) {
        apiExecutor.callUnit { authApi.resendEmailVerification(EmailRequest(email.trim())) }
    }

    override suspend fun verifyEmail(email: String, code: String): Result<UserProfile> = withContext(ioDispatcher) {
        val result = apiExecutor.call { authApi.verifyEmail(VerifyEmailRequest(email.trim(), code.trim())) }
        if (result.isSuccess) {
            val session = result.getOrThrow().toDomain()
            sessionManager.saveSession(session)
            Result.success(session.user)
        } else {
            Result.failure(result.exceptionOrNull() ?: ApiException(ErrorCodes.UNKNOWN))
        }
    }

    override suspend fun login(email: String, password: String): Result<UserProfile> = withContext(ioDispatcher) {
        val result = apiExecutor.call {
            authApi.login(LoginRequest(email = email.trim(), password = password, deviceId = "android", deviceName = "Android"))
        }
        if (result.isSuccess) {
            val session = result.getOrThrow().toDomain()
            sessionManager.saveSession(session)
            Result.success(session.user)
        } else {
            Result.failure(result.exceptionOrNull() ?: ApiException(ErrorCodes.UNKNOWN))
        }
    }

    override suspend fun logout(): Result<Unit> = withContext(ioDispatcher) {
        // 即使网关不可用也清理本地会话，避免用户被困在已登录状态
        apiExecutor.callUnit { authApi.logout() }
        sessionManager.clearSession()
        Result.success(Unit)
    }

    override suspend fun requestPasswordReset(email: String): Result<Unit> = withContext(ioDispatcher) {
        apiExecutor.callUnit { authApi.requestPasswordReset(PasswordResetRequest(email.trim())) }
    }

    override suspend fun confirmPasswordReset(email: String, code: String, newPassword: String): Result<Unit> =
        withContext(ioDispatcher) {
            val result = apiExecutor.callUnit {
                authApi.confirmPasswordReset(PasswordResetConfirmRequest(email.trim(), code.trim(), newPassword))
            }
            if (result.isSuccess) {
                // 重置后服务端撤销全部会话，本地同步清理旧 token
                sessionManager.clearSession()
            }
            result
        }
}
