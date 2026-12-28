package com.evenro.eventbooking.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.appPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(name = "evenro_prefs")

/** 启动引导（3 页 intro）完成状态。 */
@Singleton
class AppPreferencesStore @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val store = context.appPreferencesDataStore
    private val introCompletedKey = booleanPreferencesKey("intro_completed")

    val introCompleted: Flow<Boolean> = store.data
        .map { it[introCompletedKey] ?: false }
        .distinctUntilChanged()

    suspend fun isIntroCompleted(): Boolean = store.data.first()[introCompletedKey] ?: false

    suspend fun setIntroCompleted() {
        store.edit { it[introCompletedKey] = true }
    }
}
