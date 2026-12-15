package com.gjw.ridetime.ride

import androidx.lifecycle.SavedStateHandle

class LaunchGuard(private val handle: SavedStateHandle) {
    fun consume(id: String): Boolean {
        val ids = handle.get<ArrayList<String>>("requests").orEmpty()
        if (id in ids || id.isBlank()) return false
        handle["requests"] = ArrayList(ids.takeLast(15) + id)
        return true
    }

    fun recent(now: Long): Boolean {
        val last = handle.get<Long>("started") ?: return false
        return now - last in 0 until 10_000L
    }

    fun started(now: Long) {
        handle["started"] = now
    }
}
