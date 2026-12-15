package com.gjw.ridetime.ride

import com.gjw.ridetime.bike.BikeProvider
import com.gjw.ridetime.bike.Scan
import com.gjw.ridetime.clock.ClockGateway
import com.gjw.ridetime.platform.Dispatch
import com.gjw.ridetime.data.DEFAULT_SCAN_DELAY_MS
import com.gjw.ridetime.data.validScanDelay
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class Stage {
    Idle, DispatchingTimer, TimerRequestSent, OpeningScanner, ClockUnavailable,
    ClockDispatchFailed, ProviderUnavailable, ScannerDispatchFailed, RequiresForeground,
    UnknownExternalResult, AwaitingManualOpen, Attempted, Home;

    val busy get() = this == DispatchingTimer || this == TimerRequestSent || this == OpeningScanner
}

data class LaunchState(val stage: Stage = Stage.Idle, val sent: Boolean = false, val minutes: Int = 50, val providerId: String? = null)

// All operations run on the main thread. Gateways belong to the foreground Activity.
class RideCoordinator(initial: LaunchState = LaunchState()) {
    private val current = MutableStateFlow(initial)
    val state = current.asStateFlow()
    private var generation = 0

    private var firstPause: Long? = null
    private var paused = false
    private var delayElapsed = false

    fun pause(now: Long) {
        if (current.value.stage != Stage.TimerRequestSent) return
        if (firstPause == null) firstPause = now
        paused = true
    }

    // Only resume the scanner leg. Never retain an Activity or dispatch a second timer.
    fun resume(now: Long, provider: (String) -> BikeProvider) {
        if (!paused || current.value.stage != Stage.TimerRequestSent) return
        paused = false
        if (now - checkNotNull(firstPause) !in 0L..5000L) return interrupt()
        if (delayElapsed) scan(provider(checkNotNull(current.value.providerId)))
    }

    fun interrupt() {
        generation++
        if (current.value.stage.busy) update(Stage.RequiresForeground)
    }

    private fun update(stage: Stage) {
        current.value = current.value.copy(stage = stage)
    }

    suspend fun start(
        minutes: Int, clock: ClockGateway, bike: BikeProvider,
        scanDelayMs: Int = DEFAULT_SCAN_DELAY_MS, autoOpenPlatform: Boolean = true,
        foreground: () -> Boolean
    ) {
        if (current.value.stage.busy || minutes !in 1..180 || !validScanDelay(scanDelayMs)) return
        firstPause = null
        paused = false
        delayElapsed = false
        val token = ++generation
        current.value = LaunchState(Stage.DispatchingTimer, minutes = minutes, providerId = bike.id)
        if (!foreground()) return update(Stage.RequiresForeground)
        if (!bike.available()) return update(Stage.ProviderUnavailable)
        if (!clock.available()) return update(Stage.ClockUnavailable)
        when (clock.request(minutes)) {
            Dispatch.Background -> return update(Stage.RequiresForeground)
            Dispatch.Unknown -> return update(Stage.UnknownExternalResult)
            Dispatch.Missing, Dispatch.Denied -> return update(Stage.ClockDispatchFailed)
            Dispatch.Sent -> current.value = LaunchState(Stage.TimerRequestSent, true, minutes, bike.id)
        }
        if (!autoOpenPlatform) return update(Stage.AwaitingManualOpen)
        if (token != generation) return update(Stage.RequiresForeground)
        delay(scanDelayMs.toLong())
        if (token != generation) return
        delayElapsed = true
        if (paused) return
        if (!foreground()) return update(Stage.RequiresForeground)
        scan(bike)
    }

    fun scan(bike: BikeProvider) {
        generation++
        current.value = current.value.copy(stage = Stage.OpeningScanner, providerId = bike.id)
        update(when (bike.open()) {
            Scan.Attempted -> Stage.Attempted
            Scan.Home -> Stage.Home
            Scan.Failed -> Stage.ScannerDispatchFailed
            Scan.Unknown -> Stage.UnknownExternalResult
            Scan.Background -> Stage.RequiresForeground
        })
    }
}
