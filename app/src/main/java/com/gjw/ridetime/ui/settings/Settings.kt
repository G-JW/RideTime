package com.gjw.ridetime.ui.settings

import kotlin.math.roundToInt
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.gjw.ridetime.R
import com.gjw.ridetime.BuildConfig
import com.gjw.ridetime.data.*
import com.gjw.ridetime.ui.theme.*
import androidx.compose.ui.res.painterResource

@Composable
fun Confirm(message: Int, cancel: () -> Unit, accept: () -> Unit) {
    AlertDialog(onDismissRequest = cancel, text = { Text(stringResource(message), Modifier.verticalScroll(rememberScrollState())) },
        confirmButton = { TextButton(accept) { Text(stringResource(R.string.ok)) } },
        dismissButton = { TextButton(cancel) { Text(stringResource(R.string.cancel)) } })
}

@Composable
private fun Item(title: Int, icon: Int, value: String? = null, click: () -> Unit) {
    ListItem(headlineContent = { Text(stringResource(title)) },
        leadingContent = { Badge(icon) },
        trailingContent = { Icon(painterResource(R.drawable.ic_next), null, Modifier.size(18.dp)) },
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        supportingContent = value?.let { { Text(it) } },
        modifier = Modifier.clickable(onClick = click))
}

@Composable
private fun <T> Choices(title: Int, options: Map<T, Int>, selected: T, close: () -> Unit, choose: (T) -> Unit) {
    AlertDialog(onDismissRequest = close, title = { Text(stringResource(title)) },
        text = {
            Column(Modifier.selectableGroup()) {
                options.forEach { (value, label) ->
                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        .selectable(selected == value, role = Role.RadioButton) { choose(value) },
                        verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected == value, null)
                        Text(stringResource(label), Modifier.padding(12.dp))
                    }
                }
            }
        }, confirmButton = { TextButton(close) { Text(stringResource(R.string.cancel)) } })
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DurationPicker(minutes: Int, close: () -> Unit, save: (Int) -> Unit) {
    var selected by rememberSaveable { mutableIntStateOf(minutes) }
    var typing by rememberSaveable { mutableStateOf(false) }
    var input by rememberSaveable { mutableStateOf("") }
    val valid = if (typing) parseMinutes(input) else selected
    AlertDialog(onDismissRequest = close, title = { Text(stringResource(R.string.duration)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (typing) {
                    OutlinedTextField(input, { input = it }, singleLine = true,
                        label = { Text(stringResource(R.string.range)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = valid == null,
                        supportingText = { if (valid == null) Text(stringResource(R.string.invalid)) })
                } else {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically) {
                        val less = stringResource(R.string.less)
                        val more = stringResource(R.string.more)
                        FilledTonalIconButton({ selected = (selected - 1).coerceAtLeast(1) }, enabled = selected > 1,
                            modifier = Modifier.semantics { contentDescription = less }) {
                            Text(stringResource(R.string.minus), style = MaterialTheme.typography.titleLarge)
                        }
                        Text(stringResource(R.string.minutes, selected), Modifier.weight(1f),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            style = MaterialTheme.typography.headlineSmall)
                        FilledTonalIconButton({ selected = (selected + 1).coerceAtMost(180) }, enabled = selected < 180,
                            modifier = Modifier.semantics { contentDescription = more }) {
                            Text(stringResource(R.string.plus), style = MaterialTheme.typography.titleLarge)
                        }
                    }
                    val rangeLabel = stringResource(R.string.range)
                    Slider(selected.toFloat(), { selected = kotlin.math.round(it).toInt() },
                        valueRange = 1f..180f, modifier = Modifier.semantics { contentDescription = rangeLabel })
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (n in listOf(15, 30, 45, 50, 60, 90)) {
                            FilterChip(selected == n, { selected = n },
                                label = { Text(stringResource(R.string.minutes, n)) })
                        }
                    }
                    TextButton({ input = selected.toString(); typing = true }) {
                        Text(stringResource(R.string.custom))
                    }
                }
            }
        }, confirmButton = {
            TextButton({ valid?.let(save) }, enabled = valid != null) { Text(stringResource(R.string.ok)) }
        }, dismissButton = { TextButton(close) { Text(stringResource(R.string.cancel)) } })
}

@Composable
private fun seconds(ms: Int) = stringResource(R.string.delay_seconds, ms / 1000f)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DelayPicker(initial: Int, close: () -> Unit, save: (Int) -> Unit) {
    var ms by rememberSaveable { mutableIntStateOf(initial) }
    val label = stringResource(R.string.scan_delay)
    AlertDialog(onDismissRequest = close, title = { Text(label) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.delay_hint))
                Text(seconds(ms), style = MaterialTheme.typography.headlineSmall)
                val steps = MAX_SCAN_DELAY_MS / SCAN_STEP_MS
                Slider(
                    value = ms.toFloat() / SCAN_STEP_MS,
                    onValueChange = { ms = it.roundToInt() * SCAN_STEP_MS },
                    valueRange = 1f..steps.toFloat(), steps = steps - 2,
                    modifier = Modifier.semantics { contentDescription = label }
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (preset in listOf(500, DEFAULT_SCAN_DELAY_MS, 1500, 2000)) {
                        FilterChip(ms == preset, { ms = preset }, label = { Text(seconds(preset)) })
                    }
                }
            }
        },
        confirmButton = { TextButton({ save(ms) }) { Text(stringResource(R.string.ok)) } },
        dismissButton = { TextButton(close) { Text(stringResource(R.string.cancel)) } })
}

@Composable
private fun Toggle(title: Int, hint: Int, icon: Int, checked: Boolean, save: (Boolean) -> Unit) {
    ListItem(headlineContent = { Text(stringResource(title)) },
        supportingContent = { Text(stringResource(hint)) },
        leadingContent = { Badge(icon) },
        trailingContent = { Switch(checked, onCheckedChange = null) },
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.toggleable(checked, role = Role.Switch, onValueChange = save))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IntervalPicker(initial: Int, close: () -> Unit, save: (Int) -> Unit) {
    var input by rememberSaveable { mutableStateOf(initial.toString()) }
    val seconds = input.toIntOrNull()?.takeIf { it in 1..3600 }
    AlertDialog(onDismissRequest = close, title = { Text(stringResource(R.string.interval)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(input, { input = it }, singleLine = true,
                    label = { Text(stringResource(R.string.interval_range)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = seconds == null)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (n in listOf(5, 10, 30, 60, 300)) {
                        FilterChip(seconds == n, { input = n.toString() },
                            label = { Text(stringResource(R.string.seconds, n)) })
                    }
                }
            }
        }, confirmButton = {
            TextButton({ seconds?.let(save) }, enabled = seconds != null) { Text(stringResource(R.string.ok)) }
        }, dismissButton = { TextButton(close) { Text(stringResource(R.string.cancel)) } })
}

@Composable
fun AdvancedSettings(settings: UserSettings, save: (UserSettings) -> Unit) {
    var dialog by rememberSaveable { mutableIntStateOf(0) }
    val close = { dialog = 0 }
    fun update(value: UserSettings) {
        close()
        save(value)
    }
    Column(Modifier.padding(16.dp, 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Group {
            Item(R.string.duration, R.drawable.ic_time, stringResource(R.string.minutes, settings.reminderMinutes)) {
                dialog = R.string.duration
            }
            if (settings.autoOpenPlatform) {
                Item(R.string.scan_delay, R.drawable.ic_delay, seconds(settings.scanDelayMs)) {
                    dialog = R.string.scan_delay
                }
            }
        }
        Group {
            Toggle(R.string.return_auto, R.string.return_hint, R.drawable.ic_reset, settings.restartOnReturn) {
                save(settings.copy(restartOnReturn = it))
            }
            if (settings.restartOnReturn) {
                Item(R.string.interval, R.drawable.ic_time, stringResource(R.string.seconds, settings.returnSeconds)) {
                    dialog = R.string.interval
                }
            }
        }
    }
    when (dialog) {
        R.string.duration -> DurationPicker(settings.reminderMinutes, close) { update(settings.copy(reminderMinutes = it)) }
        R.string.scan_delay -> DelayPicker(settings.scanDelayMs, close) { update(settings.copy(scanDelayMs = it)) }
        R.string.interval -> IntervalPicker(settings.returnSeconds, close) { update(settings.copy(returnSeconds = it)) }
    }
}

@Composable
fun Settings(settings: UserSettings, labels: Map<String, Int>, save: (UserSettings) -> Unit, advanced: () -> Unit, checkUpdate: () -> Unit, about: () -> Unit) {
    var dialog by rememberSaveable { mutableIntStateOf(0) }
    val close = { dialog = 0 }
    fun update(value: UserSettings) {
        close()
        save(value)
    }
    val platforms = mapOf(LOCAL to R.string.app_name) + labels
    val themes = mapOf(ThemeMode.SYSTEM to R.string.system, ThemeMode.LIGHT to R.string.light, ThemeMode.DARK to R.string.dark)
    val modes = mapOf(LaunchMode.MANUAL to R.string.manual, LaunchMode.AUTO to R.string.auto)
    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Group {
            Item(R.string.platform, R.drawable.mark, stringResource(platforms.getValue(settings.providerId))) {
                dialog = R.string.platform
            }
        }
        if (settings.providerId == LOCAL) {
            Text(stringResource(R.string.local_settings), style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 12.dp))
        }
        Group {
            Item(R.string.launch, R.drawable.ic_play, stringResource(modes.getValue(settings.launchMode))) {
                dialog = R.string.launch
            }
            Toggle(R.string.auto_open, if (settings.autoOpenPlatform) R.string.auto_open_on else R.string.auto_open_off,
                R.drawable.mark, settings.autoOpenPlatform) { save(settings.copy(autoOpenPlatform = it)) }
            Item(R.string.advanced, R.drawable.ic_delay, stringResource(R.string.advanced_hint), advanced)
        }
        Group {
            Item(R.string.appearance, R.drawable.ic_moon, stringResource(themes.getValue(settings.themeMode))) {
                dialog = R.string.appearance
            }
            Toggle(R.string.icon_follow, R.string.icon_hint, R.drawable.mark, settings.iconFollowsPlatform) {
                save(settings.copy(iconFollowsPlatform = it))
            }
        }
        Group {
            Item(R.string.help, R.drawable.ic_book) { dialog = R.string.help }
            val version = versionLabel(BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE.takeIf { BuildConfig.DEBUG })
            Item(R.string.check_update, R.drawable.ic_update, stringResource(R.string.installed_version, version), checkUpdate)
            Item(R.string.about, R.drawable.ic_info, click = about)
            Item(R.string.reset, R.drawable.ic_reset) { dialog = R.string.reset }
        }
    }
    when (dialog) {
        R.string.platform -> Choices(dialog, platforms, settings.providerId, close) { update(settings.copy(providerId = it)) }
        R.string.appearance -> Choices(dialog, themes, settings.themeMode, close) { update(settings.copy(themeMode = it)) }
        R.string.launch -> Choices(dialog, modes, settings.launchMode, close) {
            if (it == LaunchMode.AUTO) dialog = R.string.auto_warning else update(settings.copy(launchMode = it))
        }
        R.string.auto_warning -> Confirm(dialog, close) { update(settings.copy(launchMode = LaunchMode.AUTO)) }
        R.string.reset -> Confirm(R.string.reset_message, close) { update(UserSettings()) }
        R.string.help -> AlertDialog(onDismissRequest = close,
            title = { Text(stringResource(R.string.help)) },
            text = { Text(stringResource(R.string.guide), Modifier.verticalScroll(rememberScrollState())) },
            confirmButton = { TextButton(close) { Text(stringResource(R.string.ok)) } })
    }
}
