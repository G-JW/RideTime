package com.gjw.ridetime.ui.settings

import android.content.Intent
import androidx.core.net.toUri
import android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.withResumed
import com.gjw.ridetime.R
import com.gjw.ridetime.update.*

@Composable
fun versionLabel(version: String, code: Int?) =
    if (code == null) version else stringResource(R.string.debug_version, version, code)

@Composable
fun UpdateDialog(updates: Updates) {
    val state by updates.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val phase = state.phase
    val release = state.release
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (updates.state.value.phase == Phase.Permission && context.packageManager.canRequestPackageInstalls()) {
            updates.state.value.release?.let(updates::update)
        }
    }
    if (phase == Phase.Closed) return
    if (phase == Phase.Ready) {
        LaunchedEffect(state) { lifecycle.withResumed { updates.install(context) } }
        return
    }
    val action = when (phase) {
        Phase.Available -> R.string.update
        Phase.Permission -> R.string.allow_install
        Phase.CheckFailed, Phase.Invalid, Phase.DownloadFailed, Phase.InstallFailed -> R.string.retry_update
        else -> null
    }
    AlertDialog(onDismissRequest = updates::close,
        title = { Text(if (release == null) stringResource(R.string.check_update)
            else stringResource(R.string.release_title, versionLabel(release.version, release.code))) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                when (phase) {
                    Phase.Available -> Text(release!!.notes.ifBlank { stringResource(R.string.no_notes) })
                    Phase.Downloading -> {
                        val percent = state.percent
                        if (percent == null) {
                            Text(stringResource(R.string.downloading))
                            LinearProgressIndicator(Modifier.fillMaxWidth())
                        } else {
                            Text(stringResource(R.string.progress_percent, percent))
                            LinearProgressIndicator(progress = { percent / 100f }, modifier = Modifier.fillMaxWidth())
                        }
                    }
                    else -> Text(stringResource(when (phase) {
                        Phase.Checking -> R.string.checking
                        Phase.Current -> R.string.up_to_date
                        Phase.Verifying -> R.string.verifying
                        Phase.Permission -> R.string.install_permission
                        Phase.CheckFailed -> R.string.check_failed
                        Phase.DownloadFailed -> R.string.download_failed
                        Phase.Invalid -> R.string.invalid_apk
                        else -> R.string.installer_failed
                    }))
                }
                if (action != null) TextButton({
                    try {
                        context.startActivity(Intent(Intent.ACTION_VIEW, (release?.page ?: RELEASES).toUri()))
                    } catch (_: RuntimeException) {
                        Toast.makeText(context, R.string.browser_error, Toast.LENGTH_SHORT).show()
                    }
                }) { Text(stringResource(R.string.manual_download)) }
            }
        },
        confirmButton = {
            if (action != null) TextButton({
                when (phase) {
                    Phase.CheckFailed -> updates.check()
                    Phase.Permission -> try {
                        permission.launch(Intent(ACTION_MANAGE_UNKNOWN_APP_SOURCES, ("package:" + context.packageName).toUri()))
                    } catch (_: RuntimeException) {
                        updates.installFailed()
                    }
                    else -> release?.let(updates::update)
                }
            }) { Text(stringResource(action)) }
        },
        dismissButton = {
            TextButton(updates::close) {
                Text(stringResource(if (phase == Phase.Downloading || phase == Phase.Checking) R.string.cancel else R.string.close))
            }
        })
}
