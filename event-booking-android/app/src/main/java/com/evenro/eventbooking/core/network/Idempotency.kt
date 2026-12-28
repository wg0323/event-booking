package com.evenro.eventbooking.core.network

import java.security.MessageDigest
import java.util.Base64

/** 幂等与内容摘要相关的纯函数（可单元测试）。 */
object ContentDigest {
    /**
     * 计算 `Content-Digest` 头：`sha-256=:<Base64(SHA-256(原始请求体字节))>:`。
     */
    fun sha256(bodyBytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bodyBytes)
        return "sha-256=:" + Base64.getEncoder().encodeToString(digest) + ":"
    }
}

object IdempotencyPolicy {
    const val HEADER_IDEMPOTENCY_KEY = "Idempotency-Key"
    const val HEADER_CONTENT_DIGEST = "Content-Digest"
    const val HEADER_AUTHORIZATION = "Authorization"
    const val HEADER_IDEMPOTENCY_REPLAY = "Idempotency-Replayed"
    const val AUTH_HEADER_PREFIX = "Bearer "

    private val WRITE_METHODS = setOf("POST", "PUT", "PATCH")
    private val ANONYMOUS_AUTH_PREFIXES = listOf(
        "/auth/login",
        "/auth/register",
        "/auth/email-verifications",
        "/auth/password-reset",
        "/auth/refresh",
    )

    /** 业务写请求（含认证类 POST，带无害）统一补齐幂等头。 */
    fun requiresIdempotencyHeaders(method: String): Boolean = method.uppercase() in WRITE_METHODS

    /** 匿名认证接口不附带旧 access token，避免登录失败被误判为会话过期。 */
    fun shouldAttachAuth(path: String): Boolean {
        val normalized = normalize(path)
        return ANONYMOUS_AUTH_PREFIXES.none { normalized.startsWith(it) }
    }

    /** 仅在非认证接口（路径不以 /auth/ 开头）返回 401 时触发“会话失效 → 回登录页”。 */
    fun shouldExpireSession(path: String): Boolean = !normalize(path).startsWith("/auth/")

    /** 8~128 位 [A-Za-z0-9_-]。 */
    fun isValidIdempotencyKey(key: String): Boolean =
        key.length in 8..128 && key.all { it.isLetterOrDigit() || it == '_' || it == '-' }

    private fun normalize(path: String): String {
        val trimmed = path.trim().lowercase()
        return if (trimmed.startsWith("/")) trimmed else "/$trimmed"
    }
}
