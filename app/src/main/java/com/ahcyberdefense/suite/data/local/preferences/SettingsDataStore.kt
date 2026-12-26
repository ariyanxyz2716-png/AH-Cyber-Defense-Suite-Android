package com.ahcyberdefense.suite.data.local.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ahcyberdefense.suite.domain.model.AppSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ah_cyber_defense_settings"
)

class SettingsDataStore(private val context: Context) {
    private object Keys {
        val INTERVAL_SECONDS = intPreferencesKey("interval_seconds")
        val IS_CUSTOM_INTERVAL = booleanPreferencesKey("is_custom_interval")
        val LAST_TARGET_URL = stringPreferencesKey("last_target_url")
        val FOREGROUND_NOTIFICATION = booleanPreferencesKey("foreground_notification")
        val AI_ENDPOINT_URL = stringPreferencesKey("ai_endpoint_url")
        val AI_MODEL_NAME = stringPreferencesKey("ai_model_name")
        val SAFE_AUTHORIZED_MODE = booleanPreferencesKey("safe_authorized_mode")
    }

    val settingsFlow: Flow<AppSettings> = context.settingsDataStore.data
        .catch { ex ->
            if (ex is IOException) emit(emptyPreferences()) else throw ex
        }
        .map { prefs ->
            val rawInterval = prefs[Keys.INTERVAL_SECONDS] ?: 15
            AppSettings(
                intervalSeconds = if (AppSettings.isValidInterval(rawInterval)) rawInterval else 15,
                isCustomInterval = prefs[Keys.IS_CUSTOM_INTERVAL] ?: false,
                lastTargetUrl = prefs[Keys.LAST_TARGET_URL] ?: "",
                foregroundNotificationEnabled = prefs[Keys.FOREGROUND_NOTIFICATION] ?: true,
                aiEndpointUrl = prefs[Keys.AI_ENDPOINT_URL] ?: "",
                aiModelName = prefs[Keys.AI_MODEL_NAME] ?: "",
                safeAuthorizedModeOnly = prefs[Keys.SAFE_AUTHORIZED_MODE] ?: true
            )
        }

    suspend fun getCurrent(): AppSettings = settingsFlow.first()

    suspend fun updateInterval(seconds: Int, isCustom: Boolean) {
        val safe = seconds.coerceIn(AppSettings.MIN_INTERVAL_SECONDS, AppSettings.MAX_INTERVAL_SECONDS)
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.INTERVAL_SECONDS] = safe
            prefs[Keys.IS_CUSTOM_INTERVAL] = isCustom
        }
    }

    suspend fun updateLastTargetUrl(url: String) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.LAST_TARGET_URL] = url.trim()
        }
    }

    suspend fun updateForegroundNotification(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.FOREGROUND_NOTIFICATION] = enabled
        }
    }

    suspend fun updateAiConfig(endpointUrl: String, modelName: String) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.AI_ENDPOINT_URL] = endpointUrl.trim()
            prefs[Keys.AI_MODEL_NAME] = modelName.trim()
        }
    }

    suspend fun updateSafeAuthorizedMode(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.SAFE_AUTHORIZED_MODE] = enabled
        }
    }
}
