package com.evenro.eventbooking.core.network

import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okio.Buffer
import java.util.UUID

/**
 * 网关统一拦截器：
 * 1. 已登录时附加 `Authorization: Bearer <accessToken>`（匿名认证接口除外）；
 * 2. 业务写请求（POST/PUT/PATCH）自动补齐 `Idempotency-Key` 与 `Content-Digest`，并缓存/重发请求体字节；
 * 3. 业务接口返回 401 时发出会话失效事件。
 */
class GatewayInterceptor(
    private val tokenProvider: () -> String?,
    private val onUnauthorized: () -> Unit,
    private val idempotencyKeyFactory: () -> String = { UUID.randomUUID().toString() },
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val path = original.url.encodedPath
        val builder = original.newBuilder()

        val token = tokenProvider()
        val attachAuth = !token.isNullOrBlank() &&
            IdempotencyPolicy.shouldAttachAuth(path) &&
            original.header(IdempotencyPolicy.HEADER_AUTHORIZATION) == null
        if (attachAuth) {
            builder.header(IdempotencyPolicy.HEADER_AUTHORIZATION, IdempotencyPolicy.AUTH_HEADER_PREFIX + token)
        }

        if (IdempotencyPolicy.requiresIdempotencyHeaders(original.method)) {
            if (original.header(IdempotencyPolicy.HEADER_IDEMPOTENCY_KEY) == null) {
                builder.header(IdempotencyPolicy.HEADER_IDEMPOTENCY_KEY, idempotencyKeyFactory())
            }
            val body = original.body
            if (body != null && original.header(IdempotencyPolicy.HEADER_CONTENT_DIGEST) == null) {
                val bytes = body.toByteArray()
                val replayable: RequestBody = bytes.toRequestBody(body.contentType())
                builder.header(IdempotencyPolicy.HEADER_CONTENT_DIGEST, ContentDigest.sha256(bytes))
                builder.method(original.method, replayable)
            }
        }

        val request: Request = builder.build()
        val response = chain.proceed(request)
        if (response.code == 401 && attachAuth && IdempotencyPolicy.shouldExpireSession(path)) {
            onUnauthorized()
        }
        return response
    }

    private fun RequestBody.toByteArray(): ByteArray {
        val buffer = Buffer()
        writeTo(buffer)
        return buffer.readByteArray()
    }
}
