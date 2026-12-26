package ru.topacademy.journal.data.network

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import ru.topacademy.journal.domain.model.ThemeMode

class JournalSessionManager(context: Context) {

    private val prefs: SharedPreferences = run {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            "journal_secure_prefs",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    var accessToken: String?
        get() = prefs.getString(KEY_ACCESS_TOKEN, null)
        set(value) = prefs.edit().putString(KEY_ACCESS_TOKEN, value).apply()

    var refreshToken: String?
        get() = prefs.getString(KEY_REFRESH_TOKEN, null)
        set(value) = prefs.edit().putString(KEY_REFRESH_TOKEN, value).apply()

    var username: String?
        get() = prefs.getString(KEY_USERNAME, null)
        set(value) = prefs.edit().putString(KEY_USERNAME, value).apply()

    var password: String?
        get() = prefs.getString(KEY_PASSWORD, null)
        set(value) = prefs.edit().putString(KEY_PASSWORD, value).apply()

    var isDarkTheme: Boolean
        get() = prefs.getBoolean(KEY_DARK_THEME, true)
        set(value) = prefs.edit().putBoolean(KEY_DARK_THEME, value).apply()

    var themeMode: ThemeMode
        get() {
            val raw = prefs.getString(KEY_THEME_MODE, null)
            return if (raw != null) {
                runCatching { ThemeMode.valueOf(raw) }.getOrDefault(ThemeMode.DARK)
            } else {
                if (isDarkTheme) ThemeMode.DARK else ThemeMode.LIGHT
            }
        }
        set(value) {
            prefs.edit()
                .putString(KEY_THEME_MODE, value.name)
                .putBoolean(KEY_DARK_THEME, value != ThemeMode.LIGHT)
                .apply()
        }

    var lastSyncMillis: Long
        get() = prefs.getLong(KEY_LAST_SYNC_MILLIS, 0L)
        set(value) = prefs.edit().putLong(KEY_LAST_SYNC_MILLIS, value).apply()

    var hwRemindersEnabled: Boolean
        get() = prefs.getBoolean(KEY_HW_REMINDERS, true)
        set(value) = prefs.edit().putBoolean(KEY_HW_REMINDERS, value).apply()

    var lessonRemindersEnabled: Boolean
        get() = prefs.getBoolean(KEY_LESSON_REMINDERS, true)
        set(value) = prefs.edit().putBoolean(KEY_LESSON_REMINDERS, value).apply()

    var calendarSyncEnabled: Boolean
        get() = prefs.getBoolean(KEY_CALENDAR_SYNC, false)
        set(value) = prefs.edit().putBoolean(KEY_CALENDAR_SYNC, value).apply()

    var selectedCalendarId: Long
        get() = prefs.getLong(KEY_SELECTED_CALENDAR_ID, -1L)
        set(value) = prefs.edit().putLong(KEY_SELECTED_CALENDAR_ID, value).apply()

    var activeBranchId: String
        get() = prefs.getString(KEY_ACTIVE_BRANCH_ID, "all") ?: "all"
        set(value) = prefs.edit().putString(KEY_ACTIVE_BRANCH_ID, value).apply()

    val isLoggedIn: Boolean
        get() = !accessToken.isNullOrBlank()

    fun clearSession() {
        prefs.edit()
            .remove(KEY_ACCESS_TOKEN)
            .remove(KEY_REFRESH_TOKEN)
            .remove(KEY_USERNAME)
            .remove(KEY_PASSWORD)
            .apply()
    }

    companion object {
        private const val KEY_ACCESS_TOKEN = "access_token"
        private const val KEY_REFRESH_TOKEN = "refresh_token"
        private const val KEY_USERNAME = "username"
        private const val KEY_PASSWORD = "password"
        private const val KEY_DARK_THEME = "dark_theme"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_LAST_SYNC_MILLIS = "last_sync_millis"
        private const val KEY_HW_REMINDERS = "hw_reminders"
        private const val KEY_LESSON_REMINDERS = "lesson_reminders"
        private const val KEY_CALENDAR_SYNC = "calendar_sync"
        private const val KEY_SELECTED_CALENDAR_ID = "selected_calendar_id"
        private const val KEY_ACTIVE_BRANCH_ID = "active_branch_id"
    }
}
