package com.gjw.ridetime

import androidx.lifecycle.SavedStateHandle
import com.gjw.ridetime.ride.LaunchGuard
import com.gjw.ridetime.data.*
import com.gjw.ridetime.ride.Stage
import org.junit.Assert.*
import org.junit.Test

class LaunchGuardTest {
    private val auto = UserSettings(providerId = "meituan", launchMode = LaunchMode.AUTO)

    @Test fun backgroundIntervalIsConsumedExactlyOnce() {
        val guard = LaunchGuard(SavedStateHandle())
        guard.leave(100, Stage.Attempted)
        assertFalse(guard.returning(60099, auto))
        assertFalse(guard.returning(60100, auto))
        guard.leave(200, Stage.Attempted)
        assertTrue(guard.returning(60200, auto))
        assertFalse(guard.returning(60201, auto))
        guard.leave(500, Stage.Home)
        assertTrue(guard.returning(5500, auto.copy(returnSeconds = 5)))
    }

    @Test fun neverRestartClockHandoffOrManualFlows() {
        val guard = LaunchGuard(SavedStateHandle())
        for (stage in Stage.entries - setOf(Stage.Idle, Stage.Attempted, Stage.Home)) {
            guard.leave(0, stage)
            assertFalse(guard.returning(600000, auto))
        }
        for (settings in listOf(auto.copy(restartOnReturn = false), auto.copy(providerId = LOCAL),
                auto.copy(launchMode = LaunchMode.MANUAL))) {
            guard.leave(0, Stage.Attempted)
            assertFalse(guard.returning(600000, settings))
        }
    }

    @Test fun explicitShortcutAndRecreationClearReturn() {
        val saved = SavedStateHandle()
        val guard = LaunchGuard(saved)
        guard.leave(0, Stage.Idle)
        assertFalse(LaunchGuard(saved).returning(600000, auto))
        guard.clearReturn()
        assertFalse(guard.returning(600000, auto))
    }

    @Test fun consumedEvenAfterRecreation() {
        val handle = SavedStateHandle()
        val guard = LaunchGuard(handle)
        assertTrue(guard.consume("a"))
        assertTrue(guard.consume("b"))
        assertFalse(LaunchGuard(handle).consume("a"))
        assertFalse(guard.consume(""))
    }

    @Test fun doubleTapsAreIgnoredButNewRidesNeverNeedConfirmation() {
        val guard = LaunchGuard(SavedStateHandle())
        assertTrue(guard.acceptStart(50))
        assertFalse(guard.acceptStart(549))
        assertTrue(guard.acceptStart(550))
        assertTrue(guard.acceptStart(1000_000))
    }
}
