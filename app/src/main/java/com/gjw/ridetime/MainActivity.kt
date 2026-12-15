package com.gjw.ridetime

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import android.widget.Toast
import androidx.activity.*
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.gjw.ridetime.bike.ProviderRegistry
import com.gjw.ridetime.clock.SystemClockGateway
import com.gjw.ridetime.data.*
import com.gjw.ridetime.platform.*
import com.gjw.ridetime.ui.about.About
import com.gjw.ridetime.ui.home.Home
import com.gjw.ridetime.ui.settings.*
import com.gjw.ridetime.ui.theme.RideTheme
import com.gjw.ridetime.ride.Stage
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val external = External(this)
    private val providers = ProviderRegistry(external).providers
    private val model by viewModels<RideViewModel> {
        val repository = SettingsRepository(applicationContext.settingsStore, providers.keys.toSet())
        viewModelFactory { initializer { RideViewModel(repository, createSavedStateHandle()) } }
    }
    private val clock by lazy { SystemClockGateway(external, getString(R.string.reminder)) }

    private val shortcuts by lazy { DesktopShortcuts(this) }
    private var pending: Job? = null

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        route(intent)
    }

    private fun route(request: Intent) {
        val id = request.getStringExtra(EntryActivity.REQUEST) ?: return
        if (!model.guard.consume(id)) return
        // A launcher tap may deliver a new Intent while returning from the clock.
        if (request.action == EntryActivity.DESKTOP && model.ride.state.value.stage == Stage.TimerRequestSent) return
        pending?.cancel()
        model.ride.interrupt()
        model.prompt.value = 0
        model.go(if (request.action == EntryActivity.SETTINGS) Page.Settings else Page.Home)
        if (request.action != EntryActivity.DESKTOP || model.saving.value) return
        pending = lifecycleScope.launch {
            val data = model.loaded.filterNotNull().first()
            if (!data.invalid && data.settings.launchMode == LaunchMode.AUTO) {
                lifecycle.withResumed {
                    if (model.page.value == Page.Home) start(data.settings)
                }
            }
        }
    }

    override fun onPause() {
        pending?.cancel()
        model.ride.pause(SystemClock.elapsedRealtime())
        super.onPause()
    }

    override fun onDestroy() {
        model.ride.interrupt()
        super.onDestroy()
    }

    override fun onStop() {
        super.onStop()
        // A clock Activity can temporarily cover us. Do not change launcher components mid-handoff.
        if (isChangingConfigurations || model.ride.state.value.stage.busy) return
        val data = model.loaded.value ?: return
        if (data.invalid) return
        val settings = data.settings
        try {
            Brand.forProvider(settings.providerId).syncIcon(this, settings.iconFollowsPlatform)
        } catch (_: RuntimeException) {
            Toast.makeText(this, R.string.icon_failed, Toast.LENGTH_LONG).show()
        }
    }

    private fun notifyFailure(result: Dispatch, message: Int) {
        if (result != Dispatch.Sent) Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    private fun start(settings: UserSettings, confirmed: Boolean = false) {
        val state = model.ride.state.value
        if (state.stage.busy || !external.foreground() || model.saving.value) return
        val now = SystemClock.elapsedRealtime()
        if (!confirmed && (model.guard.recent(now) || state.stage == Stage.UnknownExternalResult ||
                state.stage == Stage.ClockDispatchFailed)) {
            model.prompt.value = R.string.repeat
            return
        }
        model.markAttempt(now)
        lifecycleScope.launch {
            model.ride.start(settings.reminderMinutes, clock, providers.getValue(settings.providerId),
                settings.scanDelayMs, settings.autoOpenPlatform, external::foreground)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onResume(owner: LifecycleOwner) {
                model.ride.resume(SystemClock.elapsedRealtime()) { providers.getValue(it) }
            }
        })
        if (savedInstanceState == null && intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY == 0) {
            route(intent)
        }
        enableEdgeToEdge()
        setContent {
            val loaded by model.loaded.collectAsStateWithLifecycle()
            loaded?.let { Screen(it) }
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun Screen(data: Loaded) {
        val settings = data.settings
        val page by model.page.collectAsStateWithLifecycle()
        val state by model.ride.state.collectAsStateWithLifecycle()
        val displayState = if (state.providerId != null && state.providerId != settings.providerId) {
            state.copy(stage = when {
                !state.sent -> Stage.Idle
                !settings.autoOpenPlatform -> Stage.AwaitingManualOpen
                else -> Stage.RequiresForeground
            })
        } else state
        val failed by model.writeError.collectAsStateWithLifecycle()
        val saving by model.saving.collectAsStateWithLifecycle()
        val prompt by model.prompt.collectAsStateWithLifecycle()
        val dark = when (settings.themeMode) {
            ThemeMode.SYSTEM -> isSystemInDarkTheme()
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
        }
        LaunchedEffect(dark) {
            val style = SystemBarStyle.auto(0, 0) { dark }
            enableEdgeToEdge(style, style)
        }
        val back = { model.go(if (page == Page.About) Page.Settings else Page.Home) }
        BackHandler(page != Page.Home, back)
        val brand = Brand.forProvider(settings.providerId)
        LaunchedEffect(Unit) { shortcuts.ensureSettings() }
        RideTheme(dark, brand) {
            if (prompt != 0 && page == Page.Home) {
                Confirm(prompt, { model.prompt.value = 0 }) {
                    model.prompt.value = 0
                    if (prompt == R.string.repeat) start(settings, confirmed = true)
                    else model.ride.scan(providers.getValue(settings.providerId))
                }
            }
            Scaffold(topBar = {
                TopAppBar(title = { Text(stringResource(when (page) {
                    Page.Home -> R.string.app_name
                    Page.Settings -> R.string.settings
                    Page.About -> R.string.about
                })) }, navigationIcon = {
                    if (page != Page.Home) IconButton(back) {
                        Icon(painterResource(R.drawable.ic_back), stringResource(R.string.back))
                    }
                }, actions = {
                    if (page == Page.Home) IconButton({ model.go(Page.Settings) }, enabled = !state.stage.busy) {
                        Icon(painterResource(R.drawable.ic_gear), stringResource(R.string.settings))
                    }
                })
            }) { padding ->
                key(page) {
                    Column(Modifier.padding(padding).consumeWindowInsets(padding).imePadding()
                        .verticalScroll(rememberScrollState())) {
                        if (data.invalid) Text(stringResource(R.string.read_error), color = MaterialTheme.colorScheme.error)
                        if (failed) Text(stringResource(R.string.write_error), color = MaterialTheme.colorScheme.error)
                        if (saving) LinearProgressIndicator()
                        val bike = providers.getValue(settings.providerId)
                        when (page) {
                            Page.Home -> Home(settings.reminderMinutes, bike.label, displayState,
                                { start(settings) }, { notifyFailure(clock.show(), R.string.manual_clock) },
                                {
                                    if (state.sent) model.ride.scan(bike)
                                    else model.prompt.value = R.string.without
                                }, settings.launchMode, { model.go(Page.Settings) },
                                { model.save(settings.copy(reminderMinutes = it)) })
                            Page.Settings -> Settings(settings, providers.mapValues { it.value.label }, model::save) {
                                model.go(Page.About)
                            }
                            Page.About -> About { url ->
                                notifyFailure(external.send(Intent(Intent.ACTION_VIEW, Uri.parse(url))), R.string.browser_error)
                            }
                        }
                    }
                }
            }
        }
    }
}
