package com.gjw.ridetime.ui.home

import android.os.SystemClock
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.gjw.ridetime.R
import com.gjw.ridetime.data.Stopwatch
import com.gjw.ridetime.ui.theme.Badge
import com.gjw.ridetime.ui.theme.Group
import kotlinx.coroutines.delay

@Composable
fun StopwatchHome(ride: Stopwatch, saving: Boolean, change: () -> Unit, settings: () -> Unit) {
    val running = ride.startedAt != null
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var seconds by remember(ride) { mutableLongStateOf(ride.elapsed(SystemClock.elapsedRealtime()) / 1000) }
    LaunchedEffect(lifecycle, ride) {
        if (running) lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                val elapsed = ride.elapsed(SystemClock.elapsedRealtime())
                seconds = elapsed / 1000
                delay(1000 - elapsed % 1000)
            }
        }
    }
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().padding(16.dp, 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Group {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Badge(R.drawable.mark)
                Text(stringResource(when {
                    running -> R.string.riding
                    ride.result != null -> R.string.finished
                    else -> R.string.ride_time
                }), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.elapsed, seconds / 3600, seconds / 60 % 60, seconds % 60),
                    style = MaterialTheme.typography.displaySmall, fontFamily = FontFamily.Monospace)
                Button(change, Modifier.fillMaxWidth().heightIn(min = 52.dp), enabled = !saving,
                    colors = ButtonDefaults.buttonColors(colors.primaryContainer, colors.onPrimaryContainer)) {
                    Text(stringResource(when {
                        running -> R.string.finish_ride
                        ride.result != null -> R.string.next_ride
                        else -> R.string.start
                    }))
                }
                Text(stringResource(R.string.local_hint), color = colors.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium)
            }
        }
        Group {
            ListItem(headlineContent = { Text(stringResource(R.string.choose_platform)) },
                supportingContent = { Text(stringResource(R.string.choose_hint)) },
                leadingContent = { Badge(R.drawable.ic_gear) },
                trailingContent = { Icon(painterResource(R.drawable.ic_next), null) },
                colors = ListItemDefaults.colors(containerColor = colors.surfaceContainer),
                modifier = Modifier.clickable(onClick = settings))
        }
    }
}
