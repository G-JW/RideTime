package com.gjw.ridetime

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import com.gjw.ridetime.data.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException

class SettingsTest {
    @get:Rule val temp = TemporaryFolder()
    private val providers = setOf("meituan", "hellobike", "qingju")

    @Test fun stopwatchSurvivesReopenAndKeepsOnlyOneResult() = runTest {
        val file = temp.root.resolve("ride.preferences_pb")
        val store = PreferenceDataStoreFactory.create(scope = backgroundScope) { file }
        val timer = StopwatchStore(store, 2)
        assertEquals(Stopwatch(), timer.state.first())
        timer.begin(100)
        timer.begin(200)
        val reopened = StopwatchStore(store, 2)
        assertEquals(3_661_000L, reopened.state.first().elapsed(3_661_100))
        assertEquals(Stopwatch(), StopwatchStore(store, 3).state.first())
        reopened.finish(3_661_100)
        reopened.finish(4_000_000)
        assertEquals(Stopwatch(result = 3_661_000), timer.state.first())
        reopened.begin(5_000_000)
        assertEquals(Stopwatch(startedAt = 5_000_000), timer.state.first())
    }

    @Test fun minutes() {
        for (n in listOf(1, 50, 180)) assertEquals(n, parseMinutes(n.toString()))
        for (s in listOf("0", "181", "-1", "2.0", "", "999999999999", "+1", " 5")) assertNull(parseMinutes(s))
    }

    @Test fun reopenAndReset() = runTest {
        val file = temp.root.resolve("test.preferences_pb")
        fun open(scope: CoroutineScope) =
            SettingsRepository(PreferenceDataStoreFactory.create(scope = scope) { file }, providers)
        val job = SupervisorJob()
        val first = open(CoroutineScope(job + Dispatchers.IO))
        val custom = UserSettings(1, providerId = "hellobike", launchMode = LaunchMode.AUTO, themeMode = ThemeMode.DARK,
            scanDelayMs = 1700, autoOpenPlatform = false, iconFollowsPlatform = true, restartOnReturn = false, returnSeconds = 300)
        try {
            assertEquals(Loaded(), first.data.first())
            first.save(custom)
        } finally {
            job.cancelAndJoin()
        }
        val second = open(backgroundScope)
        assertEquals(Loaded(custom), second.data.first())
        second.save(custom.copy(providerId = "qingju"))
        assertEquals(Loaded(custom.copy(providerId = "qingju")), second.data.first())
        second.save(UserSettings())
        assertEquals(Loaded(), second.data.first())
    }

    private val broken = SettingsRepository(object : DataStore<Preferences> {
        override val data = flow<Preferences> { throw IOException() }
        override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences = throw IOException()
    }, providers)

    @Test fun freshInstallAndUpgrade() {
        val fresh = broken.decode(emptyPreferences()).settings
        assertEquals(LOCAL, fresh.providerId)
        assertEquals(50, fresh.reminderMinutes)
        val old = broken.decode(preferencesOf(stringPreferencesKey("provider_id") to "meituan")).settings
        assertEquals("meituan", old.providerId)
        assertTrue(old.restartOnReturn)
        assertEquals(60, old.returnSeconds)
        assertEquals(60, fresh.returnSeconds)
        assertEquals(1000, fresh.scanDelayMs)
        assertEquals(10, broken.decode(preferencesOf(intPreferencesKey("return_seconds") to 10)).settings.returnSeconds)
        for (n in listOf(0, 3601)) {
            assertTrue(broken.decode(preferencesOf(intPreferencesKey("return_seconds") to n)).invalid)
        }
    }

    @Test fun delayMigrationAndBounds() {
        val key = intPreferencesKey("scan_delay_ms")
        val old = preferencesOf(stringPreferencesKey("launch_mode") to "AUTO")
        assertEquals(1000, broken.decode(old).settings.scanDelayMs)
        assertEquals(LaunchMode.AUTO, broken.decode(old).settings.launchMode)
        assertFalse(broken.decode(old).settings.iconFollowsPlatform)
        assertTrue(broken.decode(old).settings.autoOpenPlatform)
        for (ms in listOf(100, 500, 1000, 5000)) {
            assertEquals(ms, broken.decode(preferencesOf(key to ms)).settings.scanDelayMs)
        }
        for (ms in listOf(-1, 0, 150, 5001)) {
            assertEquals(Loaded(invalid = true), broken.decode(preferencesOf(key to ms)))
        }
    }

    @Test fun unsafeConfigurationNeverEnablesAuto() {
        for (pair in listOf(stringPreferencesKey("theme_mode") to "INVALID",
            stringPreferencesKey("provider_id") to "unknown", intPreferencesKey("reminder_minutes") to 181,
            stringPreferencesKey("auto_open_platform") to "true", stringPreferencesKey("reminder_minutes") to "50")) {
            val input = preferencesOf(stringPreferencesKey("launch_mode") to "AUTO", pair)
            assertEquals(Loaded(invalid = true), broken.decode(input))
        }
        assertTrue(broken.decode(preferencesOf(stringPreferencesKey("launch_mode") to "invalid")).invalid)
    }

    @Test fun failures() = runTest {
        assertEquals(Loaded(invalid = true), broken.data.first())
        assertTrue(runCatching { broken.save(UserSettings()) }.exceptionOrNull() is IOException)
    }
}
