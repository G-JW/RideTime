package com.gjw.ridetime.ride

import androidx.lifecycle.SavedStateHandle
import com.gjw.ridetime.data.*

class LaunchGuard(private val handle: SavedStateHandle) {
    // Deliberately not persisted. Recreating the task must never replay a timer.
    private var leftAt: Long? = null

    fun leave(now: Long, stage: Stage) {
        leftAt = if (stage == Stage.Attempted || stage == Stage.Home || stage == Stage.Idle) now else null
    }

    fun clearReturn() { leftAt = null }

    fun returning(now: Long, settings: UserSettings): Boolean {
        val left = leftAt ?: return false
        clearReturn()
        return settings.providerId != LOCAL && settings.launchMode == LaunchMode.AUTO &&
            settings.restartOnReturn && now - left >= settings.returnSeconds * 1000L
    }

    fun consume(id: String): Boolean {
        val ids = handle.get<ArrayList<String>>("requests").orEmpty()
        if (id in ids || id.isBlank()) return false
        handle["requests"] = ArrayList(ids.takeLast(15) + id)
        return true
    }

    // Only coalesce physical double taps. The coordinator guards the full async handoff.
    private var lastStart: Long? = null

    fun acceptStart(now: Long): Boolean {
        if (lastStart?.let { now - it in 0L until 500L } == true) return false
        lastStart = now
        return true
    }
}
