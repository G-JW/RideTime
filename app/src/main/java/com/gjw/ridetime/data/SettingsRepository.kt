package com.gjw.ridetime.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

val Context.settingsStore by preferencesDataStore("settings")

enum class LaunchMode { MANUAL, AUTO }
enum class ThemeMode { SYSTEM, LIGHT, DARK }
data class UserSettings(
    val reminderMinutes: Int = 50,
    val providerId: String = "meituan",
    val launchMode: LaunchMode = LaunchMode.MANUAL,
    val themeMode: ThemeMode = ThemeMode.SYSTEM
)
data class Loaded(val settings: UserSettings = UserSettings(), val invalid: Boolean = false)

fun parseMinutes(value: String): Int? =
    value.takeIf { it.all { c -> c in '0'..'9' } }?.toIntOrNull()?.takeIf { it in 1..180 }

class SettingsRepository(private val store: DataStore<Preferences>, private val providers: Set<String>) {
    private val minutes = intPreferencesKey("reminder_minutes")
    private val provider = stringPreferencesKey("provider_id")
    private val launch = stringPreferencesKey("launch_mode")
    private val theme = stringPreferencesKey("theme_mode")

    fun decode(p: Preferences): Loaded = try {
        val defaults = UserSettings()
        val settings = UserSettings(
            p[minutes] ?: defaults.reminderMinutes,
            p[provider] ?: defaults.providerId,
            LaunchMode.valueOf(p[launch] ?: defaults.launchMode.name),
            ThemeMode.valueOf(p[theme] ?: defaults.themeMode.name)
        )
        if (settings.providerId in providers && settings.reminderMinutes in 1..180) Loaded(settings)
        else Loaded(invalid = true)
    } catch (_: IllegalArgumentException) {
        Loaded(invalid = true)
    } catch (_: ClassCastException) {
        Loaded(invalid = true)
    }

    val data = store.data.map(::decode).catch {
        if (it !is IOException && it !is androidx.datastore.core.CorruptionException) throw it
        emit(Loaded(invalid = true))
    }

    suspend fun save(settings: UserSettings) {
        require(settings.reminderMinutes in 1..180 && settings.providerId in providers)
        store.edit {
            it[minutes] = settings.reminderMinutes
            it[provider] = settings.providerId
            it[launch] = settings.launchMode.name
            it[theme] = settings.themeMode.name
        }
    }
}
