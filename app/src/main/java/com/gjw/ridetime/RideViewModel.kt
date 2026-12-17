package com.gjw.ridetime

import androidx.lifecycle.*
import com.gjw.ridetime.data.*
import com.gjw.ridetime.ride.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class Page { Home, Settings, Advanced, About }

class RideViewModel(private val repository: SettingsRepository, private val stopwatch: StopwatchStore, private val handle: SavedStateHandle) : ViewModel() {
    val page = handle.getStateFlow("page", Page.Home)
    fun go(next: Page) { handle["page"] = next }
    val guard = LaunchGuard(handle)
    val ride = RideCoordinator(
        if (handle.get<Boolean>("attempted") == true) LaunchState(Stage.UnknownExternalResult) else LaunchState()
    )
    fun markAttempt(now: Long) {
        guard.started(now)
        handle["attempted"] = true
    }

    val prompt = MutableStateFlow(0)
    val loaded = repository.data.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val writeError = MutableStateFlow(false)
    val saving = MutableStateFlow(false)

    val timer = stopwatch.state.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun changeTimer(running: Boolean, now: Long) = write {
        if (running) stopwatch.finish(now) else stopwatch.begin(now)
    }

    fun save(value: UserSettings) = write { repository.save(value) }

    private fun write(action: suspend () -> Unit) {
        if (saving.value) return
        saving.value = true
        viewModelScope.launch {
            try {
                action()
                writeError.value = false
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                writeError.value = true
            } finally {
                saving.value = false
            }
        }
    }
}
