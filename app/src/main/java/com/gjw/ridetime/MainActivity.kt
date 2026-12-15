package com.gjw.ridetime

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.*
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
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
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val external = External(this)
    private val providers = ProviderRegistry(external).providers
    private val model by viewModels<RideViewModel> {
        val repository = SettingsRepository(applicationContext.settingsStore, providers.keys)
        viewModelFactory { initializer { RideViewModel(repository, createSavedStateHandle()) } }
    }
    private val clock by lazy { SystemClockGateway(external, getString(R.string.reminder)) }

    override fun onPause() {
        model.ride.interrupt()
        super.onPause()
    }

    private fun notifyFailure(result: Dispatch, message: Int) {
        if (result != Dispatch.Sent) Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    private fun start(settings: UserSettings) {
        lifecycleScope.launch {
            model.ride.start(settings.reminderMinutes, clock, providers.getValue(settings.providerId), external::foreground)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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
        val failed by model.writeError.collectAsStateWithLifecycle()
        val saving by model.saving.collectAsStateWithLifecycle()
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
        RideTheme(dark) {
            Scaffold(topBar = {
                TopAppBar(title = { Text(stringResource(when (page) {
                    Page.Home -> R.string.app_name
                    Page.Settings -> R.string.settings
                    Page.About -> R.string.about
                })) }, navigationIcon = {
                    if (page != Page.Home) TextButton(back) { Text(stringResource(R.string.back)) }
                }, actions = {
                    if (page == Page.Home) TextButton({ model.go(Page.Settings) }, enabled = !state.stage.busy) {
                        Text(stringResource(R.string.settings))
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
                            Page.Home -> Home(settings.reminderMinutes, bike.label, state,
                                { start(settings) }, { notifyFailure(clock.show(), R.string.manual_clock) },
                                { model.ride.scan(bike) })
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
