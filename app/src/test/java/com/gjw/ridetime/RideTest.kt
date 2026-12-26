package com.gjw.ridetime

import com.gjw.ridetime.bike.*
import com.gjw.ridetime.clock.ClockGateway
import com.gjw.ridetime.platform.Dispatch
import com.gjw.ridetime.ride.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class RideTest {
    private val ride = RideCoordinator()
    private var requests = 0
    private var scans = 0
    private var installed = true
    private var hasClock = true
    private var result = Dispatch.Sent
    private var scanResult = Scan.Attempted
    private var onRequest: () -> Unit = {}
    private val clock = object : ClockGateway {
        override fun available() = hasClock
        override fun request(minutes: Int): Dispatch {
            requests++
            onRequest()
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

    @Test fun explicitStartAfterFailureOrProcessRestoreAlwaysUsesCurrentDuration() = runTest {
        val restored = RideCoordinator(LaunchState(Stage.UnknownExternalResult))
        result = Dispatch.Denied
        restored.start(50, clock, bike) { true }
        result = Dispatch.Sent
        restored.start(35, clock, bike) { true }
        assertEquals(35, restored.state.value.minutes)
        restored.start(15, clock, bike) { true }
        assertEquals(15, restored.state.value.minutes)
        assertEquals(3, requests)
        assertEquals(2, scans)
    }

    @Test fun defaultWaitAndDoubleTap() = runTest {
        launch { start() }
        advanceTimeBy(999)
        assertEquals(1, requests)
        assertEquals(Stage.TimerRequestSent, ride.state.value.stage)
        start()
        assertEquals(0, scans)
        advanceTimeBy(1)
        runCurrent()
        assertEquals(1, requests)
        assertEquals(1, scans)
        assertEquals(bike.id, ride.state.value.providerId)
        assertTrue(ride.state.value.sent)
    }

    @Test fun quickReturnKeepsOriginalDelay() = runTest {
        launch { start() }
        advanceTimeBy(100)
        ride.pause(currentTime)
        advanceTimeBy(200)
        ride.resume(currentTime) { bike }
        advanceTimeBy(700)
        assertEquals(0, scans)
        runCurrent()
        assertEquals(1, requests)
        assertEquals(1, scans)
    }

    @Test fun returnAtFiveSecondsScansOnlyOnce() = runTest {
        launch { start() }
        advanceTimeBy(100)
        ride.pause(currentTime)
        advanceTimeBy(5000)
        assertEquals(0, scans)
        start()
        repeat(2) { ride.resume(currentTime) { bike } }
        assertEquals(1, requests)
        assertEquals(1, scans)
    }

    @Test fun repeatedPauseCannotExtendWindow() = runTest {
        launch { start() }
        advanceTimeBy(100)
        ride.pause(currentTime)
        advanceTimeBy(100)
        ride.resume(currentTime) { bike }
        advanceTimeBy(100)
        ride.pause(currentTime)
        advanceTimeBy(4801)
        ride.resume(currentTime) { bike }
        assertEquals(Stage.RequiresForeground, ride.state.value.stage)
        assertEquals(0, scans)
        ride.scan(bike)
        assertEquals(1, scans)
        assertEquals(1, requests)
    }

    @Test fun interruptedReturnCannotReplay() = runTest {
        launch { start() }
        advanceTimeBy(100)
        ride.pause(currentTime)
        advanceTimeBy(1100)
        ride.interrupt()
        ride.resume(currentTime) { bike }
        assertEquals(0, scans)
        assertEquals(1, requests)
    }

    @Test fun manualOpenSkipsWaitAndNeverSchedulesAScan() = runTest {
        ride.start(50, clock, bike, scanDelayMs = 5000, autoOpenPlatform = false) { true }
        assertEquals(0L, currentTime)
        assertEquals(Stage.AwaitingManualOpen, ride.state.value.stage)
        assertTrue(ride.state.value.sent)
        ride.pause(0)
        ride.resume(2000) { bike }
        advanceTimeBy(6000)
        assertEquals(Stage.AwaitingManualOpen, ride.state.value.stage)
        assertEquals(0, scans)
        ride.scan(bike)
        assertEquals(1, requests)
        assertEquals(1, scans)
    }

    @Test fun manualOpenDoesNotHideClockFailure() = runTest {
        result = Dispatch.Denied
        ride.start(50, clock, bike, autoOpenPlatform = false) { true }
        assertEquals(Stage.ClockDispatchFailed, ride.state.value.stage)
        assertFalse(ride.state.value.sent)
        assertEquals(0, scans)
    }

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

    @Test fun customDelayIsMeasuredFromDispatch() = runTest {
        val before = currentTime
        ride.start(50, clock, bike, 1700) { true }
        assertEquals(1700L, currentTime - before)
        assertEquals(1, scans)
    }

    @Test fun interruptEvenIfAlreadyBack() = runTest {
        launch { start() }
        advanceTimeBy(200)
        ride.interrupt()
        advanceUntilIdle()
        assertEquals(1, requests)
        assertEquals(0, scans)
        assertEquals(Stage.RequiresForeground, ride.state.value.stage)
        assertTrue(ride.state.value.sent)
    }

    @Test fun lateWakeupCannotUndoManualContinuation() = runTest {
        launch { start() }
        advanceTimeBy(300)
        ride.interrupt()
        ride.scan(bike)
        advanceUntilIdle()
        assertEquals(1, requests)
        assertEquals(1, scans)
        assertEquals(Stage.Attempted, ride.state.value.stage)
    }

    @Test fun noDispatchWhileInBackground() = runTest {
        ride.start(1, clock, bike) { false }
        assertEquals(0, requests)
        var visible = true
        onRequest = { visible = false }
        ride.start(1, clock, bike) { visible }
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

    @Test fun alipayIsOnlyHelloScanner() {
        assertEquals(listOf("com.eg.android.AlipayGphone"), Platform.HELLO.scannerPackages)
    }

    @Test fun unsupportedDidiScannerUsesHomeOnce() {
        val tried = mutableListOf<String>()
        var homes = 0
        val result = dispatchScanner(Platform.QINGJU.scannerPackages, {
            tried += it
            Dispatch.Missing
        }) { homes++; Dispatch.Sent }
        assertEquals(listOf("com.qingqikeji.blackhorse.passenger", "com.sdu.didi.psnger"), tried)
        assertEquals(Scan.Home, result)
        assertEquals(1, homes)
    }

    @Test fun acceptedScannerStopsAtFirstTarget() {
        var count = 0
        val result = dispatchScanner(Platform.QINGJU.scannerPackages, { count++; Dispatch.Sent }) {
            error("already sent")
        }
        assertEquals(1, count)
        assertEquals(Scan.Attempted, result)
    }

    @Test fun fallbackOnlyAfterDefiniteFailure() {
        assertEquals(Scan.Attempted, dispatchScanner(Platform.MEITUAN.scannerPackages, { Dispatch.Sent }) { error("duplicate") })
        assertEquals(Scan.Unknown, dispatchScanner(Platform.MEITUAN.scannerPackages, { Dispatch.Unknown }) { error("duplicate") })
        assertEquals(Scan.Home, dispatchScanner(Platform.MEITUAN.scannerPackages, { Dispatch.Denied }) { Dispatch.Sent })
        assertEquals(Scan.Failed, dispatchScanner(Platform.MEITUAN.scannerPackages, { Dispatch.Missing }) { Dispatch.Missing })
    }
}
