package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.AppLanguage
import com.example.domain.TextScalePreference
import com.example.domain.ThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.vanshPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "vanshvriksha_prefs"
)

data class UserPreferences(
    val language: AppLanguage = AppLanguage.EN,
    val theme: ThemePreference = ThemePreference.SYSTEM,
    val textScale: TextScalePreference = TextScalePreference.DEFAULT,
    val highContrast: Boolean = false,
    val hasSeenQuickTips: Boolean = false
)

class UserPreferencesRepository(context: Context) {
    private val dataStore = context.applicationContext.vanshPreferencesDataStore

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val THEME = stringPreferencesKey("theme")
        val TEXT_SCALE = stringPreferencesKey("text_scale")
        val HIGH_CONTRAST = booleanPreferencesKey("high_contrast")
        val HAS_SEEN_TIPS = booleanPreferencesKey("has_seen_quick_tips")
    }

    val preferencesFlow: Flow<UserPreferences> = dataStore.data.map { prefs ->
        UserPreferences(
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE]),
            theme = ThemePreference.fromKey(prefs[Keys.THEME]),
            textScale = TextScalePreference.fromKey(prefs[Keys.TEXT_SCALE]),
            highContrast = prefs[Keys.HIGH_CONTRAST] ?: false,
            hasSeenQuickTips = prefs[Keys.HAS_SEEN_TIPS] ?: false
        )
    }

    suspend fun setLanguage(lang: AppLanguage) {
        dataStore.edit { it[Keys.LANGUAGE] = lang.code }
    }

    suspend fun setTheme(theme: ThemePreference) {
        dataStore.edit { it[Keys.THEME] = theme.key }
    }

    suspend fun setTextScale(scale: TextScalePreference) {
        dataStore.edit { it[Keys.TEXT_SCALE] = scale.key }
    }

    suspend fun setHighContrast(enabled: Boolean) {
        dataStore.edit { it[Keys.HIGH_CONTRAST] = enabled }
    }

    suspend fun setHasSeenQuickTips(seen: Boolean) {
        dataStore.edit { it[Keys.HAS_SEEN_TIPS] = seen }
    }
}
