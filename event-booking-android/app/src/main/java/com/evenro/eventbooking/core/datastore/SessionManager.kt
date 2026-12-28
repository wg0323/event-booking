package com.evenro.eventbooking.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.evenro.eventbooking.core.model.AuthSession
import com.evenro.eventbooking.core.model.UserProfile
import com.evenro.eventbooking.core.network.dto.UserProfileDto
import com.evenro.eventbooking.core.network.dto.toDomain
import com.evenro.eventbooking.core.network.dto.toDto
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

private val Context.sessionDataStore: DataStore<Preferences> by preferencesDataStore(name = "evenro_session")

data class AuthSessionState(
    val accessToken: String? = null,
    val user: UserProfile? = null,
) {
    val isLoggedIn: Boolean get() = !accessToken.isNullOrBlank()
}

/**
 * 会话存储：DataStore 持久化 token 与用户缓存，同时提供拦截器可读的内存 token 快照。
 * 401 / 登出 / 重置密码后统一清理会话。
 */
@Singleton
class SessionManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val json: Json,
) : SessionSource {
    private val accessTokenKey = stringPreferencesKey("access_token")
    private val refreshTokenKey = stringPreferencesKey("refresh_token")
    private val userProfileKey = stringPreferencesKey("user_profile")

    @Volatile
    private var cachedAccessToken: String? = null

    private val _sessionExpired = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val sessionExpired: SharedFlow<Unit> = _sessionExpired.asSharedFlow()

    override val session: Flow<AuthSessionState> = context.sessionDataStore.data
        .map { prefs ->
            val token = prefs[accessTokenKey]?.takeIf { it.isNotBlank() }
            AuthSessionState(accessToken = token, user = decodeUser(prefs[userProfileKey]))
        }
        .distinctUntilChanged()

    /** 应用启动时尽早把 token 读入内存，供 OkHttp 拦截器同步读取。 */
    suspend fun bootstrap() {
        val prefs = context.sessionDataStore.data.first()
        cachedAccessToken = prefs[accessTokenKey]?.takeIf { it.isNotBlank() }
    }

    override fun currentToken(): String? = cachedAccessToken

    suspend fun saveSession(session: AuthSession) {
        context.sessionDataStore.edit { prefs ->
            prefs[accessTokenKey] = session.accessToken
            prefs[refreshTokenKey] = session.refreshToken
            prefs[userProfileKey] = json.encodeToString(UserProfileDto.serializer(), session.user.toDto())
        }
        cachedAccessToken = session.accessToken
    }

    suspend fun updateUser(user: UserProfile) {
        context.sessionDataStore.edit { prefs ->
            prefs[userProfileKey] = json.encodeToString(UserProfileDto.serializer(), user.toDto())
        }
    }

    suspend fun clearSession() {
        context.sessionDataStore.edit { prefs ->
            prefs.remove(accessTokenKey)
            prefs.remove(refreshTokenKey)
            prefs.remove(userProfileKey)
        }
        cachedAccessToken = null
    }

    /** 拦截器收到业务接口 401 时调用（非挂起，仅发事件，由 UI 层执行清理与跳转）。 */
    fun notifyUnauthorized() {
        _sessionExpired.tryEmit(Unit)
    }

    private fun decodeUser(raw: String?): UserProfile? {
        if (raw.isNullOrBlank()) return null
        return try {
            json.decodeFromString(UserProfileDto.serializer(), raw).toDomain()
        } catch (e: SerializationException) {
            null
        } catch (e: IllegalArgumentException) {
            null
        }
    }
}
