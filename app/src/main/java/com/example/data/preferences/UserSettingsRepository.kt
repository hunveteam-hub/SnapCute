package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppLanguage
import com.example.model.GroupMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.snapComelPrefs: DataStore<Preferences> by preferencesDataStore(
    name = "snapcomel_settings"
)

data class UserSettings(
    val language: AppLanguage = AppLanguage.ENGLISH,
    val defaultGroupMode: GroupMode = GroupMode.SQUAD,
    val defaultCountdownSeconds: Int = 3,
    val autoGroupTimerBoost: Boolean = true,
    val screenFlashDefault: Boolean = true,
    val eventTitle: String = ""
) {
    val effectiveCountdownSeconds: Int
        get() = if (autoGroupTimerBoost) {
            maxOf(defaultCountdownSeconds, defaultGroupMode.recommendedCountdown)
        } else {
            defaultCountdownSeconds
        }
}

class UserSettingsRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language_code")
        val GROUP_MODE = stringPreferencesKey("group_mode")
        val COUNTDOWN = intPreferencesKey("default_countdown_sec")
        val AUTO_GROUP_TIMER = booleanPreferencesKey("auto_group_timer_boost")
        val SCREEN_FLASH = booleanPreferencesKey("screen_flash_default")
        val EVENT_TITLE = stringPreferencesKey("event_title")
    }

    val settingsFlow: Flow<UserSettings> = context.snapComelPrefs.data.map { prefs ->
        UserSettings(
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE]),
            defaultGroupMode = GroupMode.fromId(prefs[Keys.GROUP_MODE]),
            defaultCountdownSeconds = prefs[Keys.COUNTDOWN] ?: 3,
            autoGroupTimerBoost = prefs[Keys.AUTO_GROUP_TIMER] ?: true,
            screenFlashDefault = prefs[Keys.SCREEN_FLASH] ?: true,
            eventTitle = prefs[Keys.EVENT_TITLE] ?: ""
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.snapComelPrefs.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setDefaultGroupMode(mode: GroupMode) {
        context.snapComelPrefs.edit { it[Keys.GROUP_MODE] = mode.id }
    }

    suspend fun setDefaultCountdownSeconds(seconds: Int) {
        context.snapComelPrefs.edit { it[Keys.COUNTDOWN] = seconds }
    }

    suspend fun setAutoGroupTimerBoost(enabled: Boolean) {
        context.snapComelPrefs.edit { it[Keys.AUTO_GROUP_TIMER] = enabled }
    }

    suspend fun setScreenFlashDefault(enabled: Boolean) {
        context.snapComelPrefs.edit { it[Keys.SCREEN_FLASH] = enabled }
    }

    suspend fun setEventTitle(title: String) {
        context.snapComelPrefs.edit { it[Keys.EVENT_TITLE] = title.take(28) }
    }
}
