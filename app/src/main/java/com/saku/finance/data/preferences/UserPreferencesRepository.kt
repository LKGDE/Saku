package com.saku.finance.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.saku.finance.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "saku_preferences")

data class UserProfile(
    val name: String = "Pengguna",
    val photoPath: String? = null,
    val photoUpdatedAt: Long = 0L
)

data class BackupPreferences(
    val monthlyBudget: Long,
    val currencyCode: String,
    val languageCode: String,
    val themeMode: ThemeMode,
    val userName: String
)

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val CURRENCY_CODE = stringPreferencesKey("currency_code")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val MONTHLY_BUDGET = longPreferencesKey("monthly_budget")
        val USER_NAME = stringPreferencesKey("user_name")
        val PROFILE_PHOTO_PATH = stringPreferencesKey("profile_photo_path")
        val PROFILE_PHOTO_UPDATED_AT = longPreferencesKey("profile_photo_updated_at")
        val AUTO_DETECT_PAYMENTS = booleanPreferencesKey("auto_detect_payments")
    }

    val themeMode: Flow<ThemeMode> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.THEME_MODE] ?: ThemeMode.AMOLED_DARK.name
        ThemeMode.entries.firstOrNull { it.name == raw } ?: ThemeMode.AMOLED_DARK
    }

    val currencyCode: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.CURRENCY_CODE]?.uppercase()?.takeIf { it.length == 3 } ?: "IDR"
    }

    val languageCode: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[Keys.LANGUAGE_CODE]?.lowercase()?.takeIf { it.isNotBlank() } ?: "id"
    }

    val monthlyBudget: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[Keys.MONTHLY_BUDGET] ?: 0L
    }

    val userProfile: Flow<UserProfile> = context.dataStore.data.map { prefs ->
        UserProfile(
            name = prefs[Keys.USER_NAME]?.takeIf { it.isNotBlank() } ?: "Pengguna",
            photoPath = prefs[Keys.PROFILE_PHOTO_PATH]?.takeIf { it.isNotBlank() },
            photoUpdatedAt = prefs[Keys.PROFILE_PHOTO_UPDATED_AT] ?: 0L
        )
    }

    val autoDetectPayments: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[Keys.AUTO_DETECT_PAYMENTS] ?: false
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setCurrencyCode(code: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CURRENCY_CODE] = code.uppercase().take(3)
        }
    }

    suspend fun setLanguageCode(code: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LANGUAGE_CODE] = code.lowercase().take(35)
        }
    }

    suspend fun setMonthlyBudget(amount: Long) {
        context.dataStore.edit { prefs ->
            prefs[Keys.MONTHLY_BUDGET] = amount.coerceAtLeast(0L)
        }
    }

    suspend fun setAutoDetectPayments(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.AUTO_DETECT_PAYMENTS] = enabled
        }
    }

    suspend fun setUserName(name: String) {
        val sanitized = name.trim().take(40).ifEmpty { "Pengguna" }
        context.dataStore.edit { prefs ->
            prefs[Keys.USER_NAME] = sanitized
        }
    }

    suspend fun setProfilePhoto(path: String?, updatedAt: Long) {
        context.dataStore.edit { prefs ->
            if (path.isNullOrBlank()) {
                prefs.remove(Keys.PROFILE_PHOTO_PATH)
            } else {
                prefs[Keys.PROFILE_PHOTO_PATH] = path
            }
            prefs[Keys.PROFILE_PHOTO_UPDATED_AT] = updatedAt
        }
    }

    suspend fun getBackupPreferences(): BackupPreferences {
        val prefs = context.dataStore.data.first()
        return BackupPreferences(
            monthlyBudget = prefs[Keys.MONTHLY_BUDGET] ?: 0L,
            currencyCode = prefs[Keys.CURRENCY_CODE]?.uppercase()?.takeIf { it.length == 3 } ?: "IDR",
            languageCode = prefs[Keys.LANGUAGE_CODE]?.lowercase()?.takeIf { it.isNotBlank() } ?: "id",
            themeMode = ThemeMode.entries.firstOrNull { it.name == prefs[Keys.THEME_MODE] }
                ?: ThemeMode.AMOLED_DARK,
            userName = prefs[Keys.USER_NAME]?.takeIf { it.isNotBlank() } ?: "Pengguna"
        )
    }

    suspend fun restoreBackupPreferences(backup: BackupPreferences) {
        context.dataStore.edit { prefs ->
            prefs[Keys.MONTHLY_BUDGET] = backup.monthlyBudget.coerceAtLeast(0L)
            prefs[Keys.CURRENCY_CODE] = backup.currencyCode.uppercase().take(3)
            prefs[Keys.LANGUAGE_CODE] = backup.languageCode.lowercase().take(35)
            prefs[Keys.THEME_MODE] = backup.themeMode.name
            prefs[Keys.USER_NAME] = backup.userName.trim().take(40).ifEmpty { "Pengguna" }
        }
    }
}
