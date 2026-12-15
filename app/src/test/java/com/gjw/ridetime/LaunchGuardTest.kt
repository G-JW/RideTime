package com.gjw.ridetime

import androidx.lifecycle.SavedStateHandle
import com.gjw.ridetime.ride.LaunchGuard
import org.junit.Assert.*
import org.junit.Test

class LaunchGuardTest {
    @Test fun consumedEvenAfterRecreation() {
        val handle = SavedStateHandle()
        val guard = LaunchGuard(handle)
        assertTrue(guard.consume("a"))
        assertTrue(guard.consume("b"))
        assertFalse(LaunchGuard(handle).consume("a"))
        assertFalse(guard.consume(""))
    }

    @Test fun shortWindowRequiresExplicitConfirmation() {
        val guard = LaunchGuard(SavedStateHandle())
        assertFalse(guard.recent(50))
        guard.started(50)
        assertTrue(guard.recent(10049))
        assertFalse(guard.recent(10050))
    }
}
