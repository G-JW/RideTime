package com.gjw.ridetime.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.map
import java.io.IOException

private val launchKey = stringPreferencesKey("launch_mode")
val Context.settingsStore by preferencesDataStore(
    name = "settings",
    // Keep the manual fallback warning until the user saves valid settings.
    corruptionHandler = ReplaceFileCorruptionHandler { preferencesOf(launchKey to "INVALID") }
)

enum class LaunchMode { MANUAL, AUTO }
enum class ThemeMode { SYSTEM, LIGHT, DARK }
const val LOCAL = "ridetime"
const val DEFAULT_SCAN_DELAY_MS = 1000
const val SCAN_STEP_MS = 100
const val MAX_SCAN_DELAY_MS = 5000
fun validScanDelay(ms: Int) = ms in SCAN_STEP_MS..MAX_SCAN_DELAY_MS && ms % SCAN_STEP_MS == 0

data class UserSettings(
    val reminderMinutes: Int = 50,
    val providerId: String = LOCAL,
    val launchMode: LaunchMode = LaunchMode.MANUAL,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val scanDelayMs: Int = DEFAULT_SCAN_DELAY_MS,
    val autoOpenPlatform: Boolean = true,
    val iconFollowsPlatform: Boolean = false,
    val restartOnReturn: Boolean = true,
    val returnSeconds: Int = 60
)
data class Loaded(val settings: UserSettings = UserSettings(), val invalid: Boolean = false)

fun parseMinutes(value: String): Int? =
    value.takeIf { it.all { c -> c in '0'..'9' } }?.toIntOrNull()?.takeIf { it in 1..180 }

class SettingsRepository(private val store: DataStore<Preferences>, private val providers: Set<String>) {
    private val restart = booleanPreferencesKey("restart_on_return")
    private val interval = intPreferencesKey("return_seconds")
    private val minutes = intPreferencesKey("reminder_minutes")
    private val iconFollow = booleanPreferencesKey("icon_follows_platform")
    private val autoOpen = booleanPreferencesKey("auto_open_platform")
    private val scanDelay = intPreferencesKey("scan_delay_ms")
    private val provider = stringPreferencesKey("provider_id")
    private val revision = MutableStateFlow(0)
    private val theme = stringPreferencesKey("theme_mode")

    private fun valid(s: UserSettings) = (s.providerId == LOCAL || s.providerId in providers) &&
        s.returnSeconds in 1..3600 && s.reminderMinutes in 1..180 && validScanDelay(s.scanDelayMs)

    fun decode(p: Preferences): Loaded = try {
        val defaults = UserSettings()
        val settings = UserSettings(
            p[minutes] ?: defaults.reminderMinutes,
            p[provider] ?: defaults.providerId,
            LaunchMode.valueOf(p[launchKey] ?: defaults.launchMode.name),
            ThemeMode.valueOf(p[theme] ?: defaults.themeMode.name),
            p[scanDelay] ?: DEFAULT_SCAN_DELAY_MS,
            p[autoOpen] ?: defaults.autoOpenPlatform,
            p[iconFollow] ?: defaults.iconFollowsPlatform,
            p[restart] ?: defaults.restartOnReturn,
            p[interval] ?: defaults.returnSeconds
        )
        if (valid(settings)) Loaded(settings)
        else Loaded(invalid = true)
    } catch (_: IllegalArgumentException) {
        Loaded(invalid = true)
    } catch (_: ClassCastException) {
        Loaded(invalid = true)
    }

    val data = store.data.map(::decode).retryWhen { cause, _ ->
        if (cause !is IOException) return@retryWhen false
        val failedAt = revision.value
        emit(Loaded(invalid = true))
        // Resume collection after a successful repair, without polling disk.
        revision.first { it != failedAt }
        true
    }

    suspend fun save(settings: UserSettings) {
        require(valid(settings))
        store.edit {
            it[restart] = settings.restartOnReturn
            it[interval] = settings.returnSeconds
            it[iconFollow] = settings.iconFollowsPlatform
            it[autoOpen] = settings.autoOpenPlatform
            it[scanDelay] = settings.scanDelayMs
            it[minutes] = settings.reminderMinutes
            it[provider] = settings.providerId
            it[launchKey] = settings.launchMode.name
            it[theme] = settings.themeMode.name
        }
        revision.value++
    }
}
