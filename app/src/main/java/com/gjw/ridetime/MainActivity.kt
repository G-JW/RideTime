package com.gjw.ridetime

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.gjw.ridetime.bike.ProviderRegistry
import com.gjw.ridetime.clock.SystemClockGateway
import com.gjw.ridetime.platform.*
import com.gjw.ridetime.ride.*
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val ride = RideCoordinator()

    override fun onPause() {
        ride.interrupt()
        super.onPause()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val external = External(this)
        val clock = SystemClockGateway(external, getString(R.string.reminder))
        val bike = ProviderRegistry(external).providers.getValue("meituan")
        setContent {
            val state by ride.state.collectAsStateWithLifecycle()
            MaterialTheme {
                Column(Modifier.systemBarsPadding().padding(24.dp)) {
                    Text(stringResource(bike.label))
                    Text(stringResource(R.string.minutes, 50))
                    Button(enabled = !state.stage.busy, onClick = {
                        lifecycleScope.launch { ride.start(50, clock, bike, external::foreground) }
                    }) { Text(stringResource(R.string.start)) }
                    Status(state)
                    if (!state.stage.busy && state.stage != Stage.Idle) {
                        TextButton(onClick = {
                            if (clock.show() != Dispatch.Sent)
                                Toast.makeText(this@MainActivity, R.string.manual_clock, Toast.LENGTH_LONG).show()
                        }) { Text(stringResource(R.string.show_clock)) }
                        if (state.sent) TextButton(onClick = { ride.scan(bike) }) {
                            Text(stringResource(R.string.retry))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Status(state: LaunchState) {
    if (state.sent) Text(stringResource(R.string.sent))
    val message = when (state.stage) {
        Stage.Idle -> R.string.idle
        Stage.DispatchingTimer -> R.string.sending
        Stage.TimerRequestSent, Stage.OpeningScanner -> R.string.opening
        Stage.ProviderUnavailable -> R.string.missing_app
        Stage.ClockUnavailable -> R.string.missing_clock
        Stage.ClockDispatchFailed -> R.string.failed_clock
        Stage.ScannerDispatchFailed -> R.string.failed_scan
        Stage.RequiresForeground -> R.string.foreground
        Stage.UnknownExternalResult -> R.string.unknown
        Stage.Attempted -> R.string.attempted
        Stage.Home -> R.string.home_fallback
    }
    Text(stringResource(message, state.minutes))
}
