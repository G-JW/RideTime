package com.gjw.ridetime

import com.gjw.ridetime.bike.*
import com.gjw.ridetime.clock.ClockGateway
import com.gjw.ridetime.platform.Dispatch
import com.gjw.ridetime.ride.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import org.junit.Assert.*
import org.junit.Test

class RideTest {
    private val ride = RideCoordinator()
    private var requests = 0
    private var scans = 0
    private var installed = true
    private var hasClock = true
    private var result = Dispatch.Sent
    private var scanResult = Scan.Attempted
    private val clock = object : ClockGateway {
        override fun available() = hasClock
        override fun request(minutes: Int): Dispatch {
            requests++
            return result
        }
        override fun show() = Dispatch.Sent
    }
    private val bike = object : BikeProvider {
        override val id = "fake"
        override val label = 0
        override fun available() = installed
        override fun open(): Scan {
            scans++
            return scanResult
        }
    }
    private suspend fun start() = ride.start(50, clock, bike) { true }

    @Test fun preflight() = runTest {
        installed = false
        start()
        assertEquals(Stage.ProviderUnavailable, ride.state.value.stage)
        installed = true
        hasClock = false
        start()
        assertEquals(Stage.ClockUnavailable, ride.state.value.stage)
        assertEquals(0, requests)
    }

    @Test fun timerFailureStopsSequence() = runTest {
        result = Dispatch.Denied
        start()
        assertEquals(Stage.ClockDispatchFailed, ride.state.value.stage)
        result = Dispatch.Unknown
        start()
        assertEquals(Stage.UnknownExternalResult, ride.state.value.stage)
        assertEquals(2, requests)
        assertEquals(0, scans)
    }

    @Test fun interruptEvenIfAlreadyBack() = runTest {
        val job = launch { start() }
        yield()
        start()
        ride.interrupt()
        job.join()
        assertEquals(1, requests)
        assertEquals(0, scans)
        assertEquals(Stage.RequiresForeground, ride.state.value.stage)
        assertTrue(ride.state.value.sent)
    }

    @Test fun noDispatchWhileInBackground() = runTest {
        ride.start(1, clock, bike) { false }
        assertEquals(0, requests)
        var visible = true
        val job = launch { ride.start(1, clock, bike) { visible } }
        yield()
        visible = false
        job.join()
        assertEquals(1, requests)
        assertEquals(0, scans)
        assertEquals(Stage.RequiresForeground, ride.state.value.stage)
    }

    @Test fun manualScanWithoutReminderNeverRequestsTimer() {
        ride.scan(bike)
        assertEquals(0, requests)
        assertEquals(1, scans)
        assertFalse(ride.state.value.sent)
    }

    @Test fun retryScanOnly() = runTest {
        scanResult = Scan.Failed
        start()
        assertEquals(Stage.ScannerDispatchFailed, ride.state.value.stage)
        scanResult = Scan.Home
        ride.scan(bike)
        assertEquals(1, requests)
        assertEquals(2, scans)
        assertEquals(Stage.Home, ride.state.value.stage)
    }

    @Test fun fallbackOnlyAfterDefiniteFailure() {
        assertEquals(Scan.Attempted, dispatchScanner({ Dispatch.Sent }) { error("duplicate") })
        assertEquals(Scan.Unknown, dispatchScanner({ Dispatch.Unknown }) { error("duplicate") })
        assertEquals(Scan.Home, dispatchScanner({ Dispatch.Denied }) { Dispatch.Sent })
        assertEquals(Scan.Failed, dispatchScanner({ Dispatch.Missing }) { Dispatch.Missing })
    }
}
