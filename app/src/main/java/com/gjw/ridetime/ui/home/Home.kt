package com.gjw.ridetime.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.gjw.ridetime.R
import com.gjw.ridetime.ride.*
import com.gjw.ridetime.ui.theme.Gold

@Composable
fun Home(minutes: Int, label: Int, state: LaunchState, start: () -> Unit, showClock: () -> Unit, scan: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Image(painterResource(R.drawable.mark), null, Modifier.size(104.dp).background(Gold, CircleShape))
        Text(stringResource(R.string.minutes, minutes), style = MaterialTheme.typography.displayMedium,
            textAlign = TextAlign.Center)
        Text(stringResource(label), style = MaterialTheme.typography.titleLarge)
        Button(start, Modifier.widthIn(max = 360.dp).fillMaxWidth().heightIn(min = 56.dp),
            enabled = !state.stage.busy,
            colors = ButtonDefaults.buttonColors(colors.primaryContainer, colors.onPrimaryContainer)) {
            Text(stringResource(when (state.stage) {
                Stage.DispatchingTimer -> R.string.sending
                Stage.TimerRequestSent, Stage.OpeningScanner -> R.string.opening
                else -> R.string.start
            }), style = MaterialTheme.typography.titleMedium)
        }
        Column(Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            verticalArrangement = Arrangement.spacedBy(8.dp)) { Status(state) }
        if (!state.stage.busy && state.stage != Stage.Idle) {
            OutlinedButton(showClock) { Text(stringResource(R.string.show_clock)) }
            TextButton(scan) {
                Text(stringResource(if (state.stage == Stage.ScannerDispatchFailed) R.string.retry else R.string.continue_scan))
            }
            if (state.sent) Text(stringResource(R.string.check_cancel))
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
