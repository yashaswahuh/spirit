package com.yashaswahuh.spirit.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.yashaswahuh.spirit.data.db.PresetsAndDemo
import com.yashaswahuh.spirit.data.model.BackupPreferencesPayload
import com.yashaswahuh.spirit.data.model.PeriodTiming
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "spirit_prefs")

data class UserPreferences(
    val themeMode: String = "system",          // "light" | "dark" | "system"
    val accent: String = "indigo",             // "indigo" | "emerald" | "violet" | "rose" | "amber" | "cyan"
    val uiStyle: String = "expressive",        // "expressive" | "classic"
    val dynamicColor: Boolean = false,         // Opt-in Android 12+ Material You wallpaper colors
    val weekStart: Int = 1,                    // 1 = Mon, 0 = Sun
    val timeFormat: String = "12h",            // "12h" | "24h"
    val dateFormat: String = "DD/MM/YYYY",     // "DD/MM/YYYY" | "YYYY-MM-DD" | "MM/DD/YYYY"
    val labAttendanceRule: String = "per_hour",// "per_hour" | "single_session"
    val defaultSplitAttendance: Boolean = true,
    val periodTimings: List<PeriodTiming> = PresetsAndDemo.defaultPeriodTimings(),
    val lastBackupAt: String? = null,
    val changesSinceBackup: Int = 0
)

class PreferencesRepository(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT = stringPreferencesKey("accent")
        val UI_STYLE = stringPreferencesKey("ui_style")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val WEEK_START = intPreferencesKey("week_start")
        val TIME_FORMAT = stringPreferencesKey("time_format")
        val DATE_FORMAT = stringPreferencesKey("date_format")
        val LAB_ATTENDANCE_RULE = stringPreferencesKey("lab_attendance_rule")
        val DEFAULT_SPLIT_ATTENDANCE = booleanPreferencesKey("default_split_attendance")
        val PERIOD_TIMINGS_JSON = stringPreferencesKey("period_timings_json")
        val LAST_BACKUP_AT = stringPreferencesKey("last_backup_at")
        val CHANGES_SINCE_BACKUP = intPreferencesKey("changes_since_backup")
    }

    val preferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        val timingsJson = prefs[Keys.PERIOD_TIMINGS_JSON]
        val timings = if (!timingsJson.isNullOrBlank()) {
            runCatching { json.decodeFromString<List<PeriodTiming>>(timingsJson) }
                .getOrDefault(PresetsAndDemo.defaultPeriodTimings())
        } else {
            PresetsAndDemo.defaultPeriodTimings()
        }

        UserPreferences(
            themeMode = prefs[Keys.THEME_MODE] ?: "system",
            accent = prefs[Keys.ACCENT] ?: "indigo",
            uiStyle = prefs[Keys.UI_STYLE] ?: "expressive",
            dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: false,
            weekStart = prefs[Keys.WEEK_START] ?: 1,
            timeFormat = prefs[Keys.TIME_FORMAT] ?: "12h",
            dateFormat = prefs[Keys.DATE_FORMAT] ?: "DD/MM/YYYY",
            labAttendanceRule = prefs[Keys.LAB_ATTENDANCE_RULE] ?: "per_hour",
            defaultSplitAttendance = prefs[Keys.DEFAULT_SPLIT_ATTENDANCE] ?: true,
            periodTimings = timings,
            lastBackupAt = prefs[Keys.LAST_BACKUP_AT],
            changesSinceBackup = prefs[Keys.CHANGES_SINCE_BACKUP] ?: 0
        )
    }

    suspend fun setThemeMode(mode: String) = context.dataStore.edit { it[Keys.THEME_MODE] = mode }
    suspend fun setAccent(accent: String) = context.dataStore.edit { it[Keys.ACCENT] = accent }
    suspend fun setUiStyle(style: String) = context.dataStore.edit { it[Keys.UI_STYLE] = style }
    suspend fun setDynamicColor(enabled: Boolean) = context.dataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    suspend fun setWeekStart(day: Int) = context.dataStore.edit { it[Keys.WEEK_START] = day }
    suspend fun setTimeFormat(format: String) = context.dataStore.edit { it[Keys.TIME_FORMAT] = format }
    suspend fun setDateFormat(format: String) = context.dataStore.edit { it[Keys.DATE_FORMAT] = format }
    suspend fun setLabAttendanceRule(rule: String) = context.dataStore.edit { it[Keys.LAB_ATTENDANCE_RULE] = rule }
    suspend fun setDefaultSplitAttendance(split: Boolean) = context.dataStore.edit { it[Keys.DEFAULT_SPLIT_ATTENDANCE] = split }

    suspend fun setPeriodTimings(timings: List<PeriodTiming>) = context.dataStore.edit {
        it[Keys.PERIOD_TIMINGS_JSON] = json.encodeToString(timings)
    }

    suspend fun recordBackupExported(isoTimestamp: String) = context.dataStore.edit {
        it[Keys.LAST_BACKUP_AT] = isoTimestamp
        it[Keys.CHANGES_SINCE_BACKUP] = 0
    }

    suspend fun incrementChanges() = context.dataStore.edit {
        it[Keys.CHANGES_SINCE_BACKUP] = (it[Keys.CHANGES_SINCE_BACKUP] ?: 0) + 1
    }

    suspend fun exportSnapshot(): BackupPreferencesPayload {
        val current = preferences.first()
        return BackupPreferencesPayload(
            theme = current.themeMode,
            accent = current.accent,
            uiStyle = current.uiStyle,
            weekStart = current.weekStart,
            timeFormat = current.timeFormat,
            dateFormat = current.dateFormat,
            labAttendanceRule = current.labAttendanceRule,
            defaultSplitAttendance = current.defaultSplitAttendance
        )
    }

    suspend fun restoreSnapshot(snapshot: BackupPreferencesPayload?) {
        if (snapshot == null) return
        context.dataStore.edit { prefs ->
            snapshot.theme?.let { prefs[Keys.THEME_MODE] = it }
            snapshot.accent?.let { prefs[Keys.ACCENT] = it }
            snapshot.uiStyle?.let { prefs[Keys.UI_STYLE] = it }
            snapshot.weekStart?.let { prefs[Keys.WEEK_START] = it }
            snapshot.timeFormat?.let { prefs[Keys.TIME_FORMAT] = it }
            snapshot.dateFormat?.let { prefs[Keys.DATE_FORMAT] = it }
            snapshot.labAttendanceRule?.let { prefs[Keys.LAB_ATTENDANCE_RULE] = it }
            snapshot.defaultSplitAttendance?.let { prefs[Keys.DEFAULT_SPLIT_ATTENDANCE] = it }
        }
    }
}
