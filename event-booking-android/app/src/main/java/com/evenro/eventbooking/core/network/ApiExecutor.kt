package com.evenro.eventbooking.core.network

import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 统一执行网络调用：解包 Result 信封、解析 HTTP 错误体、映射本地异常。
 * 只捕获业务异常并重抛 CancellationException（协程取消必须透传）。
 */
@Singleton
class ApiExecutor @Inject constructor(
    private val json: Json,
) {
    suspend fun <T : Any> call(block: suspend () -> ApiEnvelope<T>): Result<T> {
        val executed = execute(block)
        val value = executed.getOrNull()
        return if (executed.isSuccess && value != null) {
            Result.success(value)
        } else {
            Result.failure(executed.exceptionOrNull() ?: ApiException(ErrorCodes.EMPTY_DATA))
        }
    }

    suspend fun callUnit(block: suspend () -> ApiEnvelope<Unit>): Result<Unit> =
        execute(block).map { Unit }

    private suspend fun <T> execute(block: suspend () -> ApiEnvelope<T>): Result<T?> {
        return try {
            val envelope = block()
            if (envelope.code == ErrorCodes.OK) {
                Result.success(envelope.data)
            } else {
                Result.failure(ApiException(code = envelope.code, serverMessage = envelope.message))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpException) {
            Result.failure(parseHttpError(e))
        } catch (e: SocketTimeoutException) {
            Result.failure(ApiException(ErrorCodes.TIMEOUT, httpStatus = null, serverMessage = e.message))
        } catch (e: IOException) {
            Result.failure(ApiException(ErrorCodes.NETWORK, httpStatus = null, serverMessage = e.message))
        } catch (e: SerializationException) {
            Result.failure(ApiException(ErrorCodes.PARSE_ERROR, httpStatus = null, serverMessage = e.message))
        } catch (e: Exception) {
            Result.failure(ApiException(ErrorCodes.UNKNOWN, httpStatus = null, serverMessage = e.message))
        }
    }

    private fun parseHttpError(exception: HttpException): ApiException {
        val status = exception.code()
        val body = try {
            exception.response()?.errorBody()?.string()
        } catch (e: IOException) {
            null
        }
        val parsed = if (!body.isNullOrBlank()) {
            try {
                json.decodeFromString(ApiErrorDto.serializer(), body)
            } catch (e: SerializationException) {
                null
            } catch (e: IllegalArgumentException) {
                null
            }
        } else {
            null
        }
        val fallbackCode = when (status) {
            400 -> ErrorCodes.VALIDATION_ERROR
            401 -> ErrorCodes.UNAUTHORIZED
            403 -> ErrorCodes.FORBIDDEN
            404 -> ErrorCodes.NOT_FOUND
            409 -> ErrorCodes.IDEMPOTENCY_CONFLICT
            429 -> ErrorCodes.AUTH_RATE_LIMITED
            else -> ErrorCodes.INTERNAL_ERROR
        }
        return ApiException(
            code = parsed?.code?.takeIf { it.isNotBlank() } ?: fallbackCode,
            httpStatus = status,
            serverMessage = parsed?.message ?: exception.message(),
        )
    }
}
