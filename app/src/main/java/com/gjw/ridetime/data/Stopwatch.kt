package com.gjw.ridetime.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.IOException
import kotlinx.coroutines.flow.catch

// Only the current ride is kept. elapsedRealtime includes sleep and ignores wall-clock changes.
data class Stopwatch(val startedAt: Long? = null, val result: Long? = null) {
    fun elapsed(now: Long) = startedAt?.let { (now - it).coerceAtLeast(0) } ?: result ?: 0L
}

class StopwatchStore(private val store: DataStore<Preferences>, private val bootCount: Int) {
    private val start = longPreferencesKey("ride_started_at")
    private val boot = intPreferencesKey("ride_boot")
    private val result = longPreferencesKey("ride_duration")

    private fun read(p: Preferences) = Stopwatch(
        startedAt = p[start]?.takeIf { p[boot] == bootCount },
        result = p[result]
    )

    val state = store.data.map(::read).distinctUntilChanged().catch {
        if (it !is IOException) throw it
        emit(Stopwatch())
    }

    suspend fun begin(now: Long) {
        store.edit {
            if (read(it).startedAt == null) {
                it[start] = now
                it[boot] = bootCount
                it.remove(result)
            }
        }
    }

    suspend fun finish(now: Long) {
        store.edit {
            val ride = read(it)
            if (ride.startedAt != null) {
                it[result] = ride.elapsed(now)
                it.remove(start)
                it.remove(boot)
            }
        }
    }
}
