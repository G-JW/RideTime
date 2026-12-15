package com.gjw.ridetime.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import com.gjw.ridetime.ui.settings.DurationPicker
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.gjw.ridetime.R
import com.gjw.ridetime.data.LaunchMode
import com.gjw.ridetime.ride.*
import com.gjw.ridetime.ui.theme.*

@Composable
fun Home(
    minutes: Int, label: Int, state: LaunchState, start: () -> Unit, showClock: () -> Unit,
    scan: () -> Unit, mode: LaunchMode, settings: () -> Unit, saveMinutes: (Int) -> Unit
) {
    var editing by rememberSaveable { mutableStateOf(false) }
    if (editing) DurationPicker(minutes, { editing = false }) {
        editing = false
        saveMinutes(it)
    }
    val provider = stringResource(label)
    val manual = state.stage == Stage.AwaitingManualOpen ||
        (state.sent && state.stage == Stage.RequiresForeground)
    val colors = MaterialTheme.colorScheme
    val rowColors = ListItemDefaults.colors(containerColor = colors.surfaceContainer)
    Column(Modifier.fillMaxWidth().padding(16.dp, 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Group {
            ListItem(
                headlineContent = { Text(stringResource(label), style = MaterialTheme.typography.titleMedium) },
                supportingContent = { Text(stringResource(if (mode == LaunchMode.AUTO) R.string.auto else R.string.manual)) },
                leadingContent = { Badge(R.drawable.mark) },
                trailingContent = { Icon(painterResource(R.drawable.ic_next), null, Modifier.size(18.dp)) },
                modifier = Modifier.clickable(enabled = !state.stage.busy, onClick = settings),
                colors = rowColors
            )
        }
        Group {
            ListItem(
                headlineContent = { Text(stringResource(R.string.duration), style = MaterialTheme.typography.titleMedium) },
                leadingContent = { Badge(R.drawable.ic_time) },
                trailingContent = { Icon(painterResource(R.drawable.ic_next), null, Modifier.size(18.dp)) },
                modifier = Modifier.clickable(enabled = !state.stage.busy) { editing = true },
                colors = rowColors
            )
            Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(stringResource(R.string.minutes, minutes),
                    Modifier.fillMaxWidth().clickable(enabled = !state.stage.busy) { editing = true }.heightIn(min = 48.dp),
                    style = MaterialTheme.typography.displaySmall)
                if (state.stage == Stage.Idle) Text(stringResource(when (label) {
                    R.string.hello -> R.string.hello_hint
                    R.string.qingju -> R.string.qingju_hint
                    else -> R.string.idle
                }), color = colors.onSurfaceVariant)
                Button(if (manual) scan else start, Modifier.heightIn(min = 48.dp), enabled = !state.stage.busy,
                    colors = ButtonDefaults.buttonColors(colors.primaryContainer, colors.onPrimaryContainer)) {
                    Icon(painterResource(R.drawable.ic_play), null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(when (state.stage) {
                        Stage.AwaitingManualOpen, Stage.RequiresForeground -> if (manual) R.string.open_platform else R.string.start
                        Stage.DispatchingTimer -> R.string.sending
                        Stage.TimerRequestSent -> R.string.wait_scan
                        Stage.OpeningScanner -> R.string.opening
                        else -> R.string.start
                    }, provider), style = MaterialTheme.typography.titleMedium)
                }
            }
        }
        if (state.stage != Stage.Idle) Group {
            Column(Modifier.padding(20.dp, 14.dp).semantics { liveRegion = LiveRegionMode.Polite },
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Status(state, provider, label)
                if (!state.stage.busy) {
                    OutlinedButton(showClock) { Text(stringResource(R.string.show_clock)) }
                    if (manual) {
                        TextButton(start) { Text(stringResource(R.string.new_timer)) }
                    } else FilledTonalButton(scan) {
                        Text(stringResource(if (state.stage == Stage.ScannerDispatchFailed) R.string.retry else R.string.continue_scan, provider))
                    }
                    if (state.sent) Text(stringResource(R.string.check_cancel), color = colors.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun Status(state: LaunchState, provider: String, label: Int) {
    if (state.sent) Text(stringResource(R.string.sent))
    val message = when (state.stage) {
        Stage.Idle -> R.string.idle
        Stage.DispatchingTimer -> R.string.sending
        Stage.TimerRequestSent -> return
        Stage.OpeningScanner -> R.string.opening
        Stage.ProviderUnavailable -> R.string.missing_app
        Stage.ClockUnavailable -> R.string.missing_clock
        Stage.ClockDispatchFailed -> R.string.failed_clock
        Stage.ScannerDispatchFailed -> R.string.failed_scan
        Stage.AwaitingManualOpen -> R.string.manual_open_ready
        Stage.RequiresForeground -> R.string.foreground
        Stage.UnknownExternalResult -> R.string.unknown
        Stage.Attempted -> if (label == R.string.hello) R.string.alipay_attempt else R.string.attempted
        Stage.Home -> if (label == R.string.qingju) R.string.didi_home else R.string.home_fallback
    }
    if (state.stage == Stage.ClockUnavailable || state.stage == Stage.ClockDispatchFailed) {
        Text(stringResource(message, state.minutes))
    } else {
        Text(stringResource(message, provider))
    }
}
