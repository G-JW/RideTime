package com.gjw.ridetime.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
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
import com.gjw.ridetime.data.*

@Composable
fun Confirm(message: Int, cancel: () -> Unit, accept: () -> Unit) {
    AlertDialog(onDismissRequest = cancel, text = { Text(stringResource(message)) },
        confirmButton = { TextButton(accept) { Text(stringResource(R.string.ok)) } },
        dismissButton = { TextButton(cancel) { Text(stringResource(R.string.cancel)) } })
}

@Composable
private fun Item(title: Int, value: String? = null, click: () -> Unit) {
    ListItem(headlineContent = { Text(stringResource(title)) },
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
private fun Duration(minutes: Int, close: () -> Unit, save: (Int) -> Unit) {
    var input by rememberSaveable { mutableStateOf(minutes.toString()) }
    val valid = parseMinutes(input)
    AlertDialog(onDismissRequest = close, title = { Text(stringResource(R.string.duration)) },
        text = {
            Column {
                OutlinedTextField(input, { input = it }, singleLine = true,
                    label = { Text(stringResource(R.string.range)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = valid == null,
                    supportingText = { if (valid == null) Text(stringResource(R.string.invalid)) })
                FlowRow {
                    for (n in listOf(15, 30, 50, 60)) {
                        TextButton({ input = n.toString() }) { Text(stringResource(R.string.minutes, n)) }
                    }
                }
            }
        }, confirmButton = {
            TextButton({ valid?.let(save) }, enabled = valid != null) { Text(stringResource(R.string.ok)) }
        }, dismissButton = { TextButton(close) { Text(stringResource(R.string.cancel)) } })
}

@Composable
fun Settings(settings: UserSettings, labels: Map<String, Int>, save: (UserSettings) -> Unit, about: () -> Unit) {
    var dialog by rememberSaveable { mutableIntStateOf(0) }
    val close = { dialog = 0 }
    fun update(value: UserSettings) {
        close()
        save(value)
    }
    val themes = mapOf(ThemeMode.SYSTEM to R.string.system, ThemeMode.LIGHT to R.string.light, ThemeMode.DARK to R.string.dark)
    val modes = mapOf(LaunchMode.MANUAL to R.string.manual, LaunchMode.AUTO to R.string.auto)
    Text(stringResource(R.string.ride), Modifier.padding(16.dp), color = MaterialTheme.colorScheme.primary)
    Item(R.string.platform, stringResource(labels.getValue(settings.providerId))) { dialog = R.string.platform }
    Item(R.string.duration, stringResource(R.string.minutes, settings.reminderMinutes)) { dialog = R.string.duration }
    HorizontalDivider()
    Item(R.string.launch, stringResource(modes.getValue(settings.launchMode))) { dialog = R.string.launch }
    Item(R.string.appearance, stringResource(themes.getValue(settings.themeMode))) { dialog = R.string.appearance }
    HorizontalDivider()
    Text(stringResource(R.string.other), Modifier.padding(16.dp), color = MaterialTheme.colorScheme.primary)
    Item(R.string.help) { dialog = R.string.help }
    Item(R.string.about, click = about)
    Item(R.string.reset) { dialog = R.string.reset }
    when (dialog) {
        R.string.platform -> Choices(dialog, labels, settings.providerId, close) { update(settings.copy(providerId = it)) }
        R.string.duration -> Duration(settings.reminderMinutes, close) { update(settings.copy(reminderMinutes = it)) }
        R.string.appearance -> Choices(dialog, themes, settings.themeMode, close) { update(settings.copy(themeMode = it)) }
        R.string.launch -> Choices(dialog, modes, settings.launchMode, close) {
            if (it == LaunchMode.AUTO) dialog = R.string.auto_warning else update(settings.copy(launchMode = it))
        }
        R.string.auto_warning -> Confirm(dialog, close) { update(settings.copy(launchMode = LaunchMode.AUTO)) }
        R.string.reset -> Confirm(R.string.reset_message, close) { update(UserSettings()) }
        R.string.help -> AlertDialog(onDismissRequest = close, text = { Text(stringResource(R.string.guide)) },
            confirmButton = { TextButton(close) { Text(stringResource(R.string.ok)) } })
    }
}
