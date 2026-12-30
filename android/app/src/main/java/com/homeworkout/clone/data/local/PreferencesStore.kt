package com.homeworkout.clone.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore by preferencesDataStore(name = "homeworkout_prefs")

@Singleton
class PreferencesStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    object Keys {
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        val USER_ID = stringPreferencesKey("user_id")
        val AUTH_PROVIDER = stringPreferencesKey("auth_provider")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val CATALOG_VERSION = intPreferencesKey("catalog_version")
        val LAST_SYNC_CURSOR = stringPreferencesKey("last_sync_cursor")
        val DEFAULT_REST_SEC = intPreferencesKey("default_rest_sec")
        val DEFAULT_COUNTDOWN_SEC = intPreferencesKey("default_countdown_sec")
        val COACH_VOICE = booleanPreferencesKey("coach_voice")
        val SFX_ENABLED = booleanPreferencesKey("sfx_enabled")
    }

    val onboardingDone: Flow<Boolean> = context.dataStore.data.map { it[Keys.ONBOARDING_DONE] ?: false }
    val accessTokenFlow: Flow<String?> = context.dataStore.data.map { it[Keys.ACCESS_TOKEN] }

    suspend fun getAccessToken(): String? = context.dataStore.data.first()[Keys.ACCESS_TOKEN]
    suspend fun getRefreshToken(): String? = context.dataStore.data.first()[Keys.REFRESH_TOKEN]
    suspend fun getCatalogVersion(): Int = context.dataStore.data.first()[Keys.CATALOG_VERSION] ?: 0
    suspend fun getLastSyncCursor(): String? = context.dataStore.data.first()[Keys.LAST_SYNC_CURSOR]

    suspend fun saveTokens(accessToken: String, refreshToken: String, userId: String, provider: String) {
        context.dataStore.edit {
            it[Keys.ACCESS_TOKEN] = accessToken
            it[Keys.REFRESH_TOKEN] = refreshToken
            it[Keys.USER_ID] = userId
            it[Keys.AUTH_PROVIDER] = provider
        }
    }

    suspend fun setOnboardingDone(done: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_DONE] = done }
    }

    suspend fun setCatalogVersion(version: Int) {
        context.dataStore.edit { it[Keys.CATALOG_VERSION] = version }
    }

    suspend fun setLastSyncCursor(cursor: String) {
        context.dataStore.edit { it[Keys.LAST_SYNC_CURSOR] = cursor }
    }

    suspend fun clearAuth() {
        context.dataStore.edit {
            it.remove(Keys.ACCESS_TOKEN)
            it.remove(Keys.REFRESH_TOKEN)
            it.remove(Keys.USER_ID)
            it.remove(Keys.AUTH_PROVIDER)
        }
    }
}
