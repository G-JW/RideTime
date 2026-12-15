package com.gjw.ridetime

import androidx.lifecycle.*
import com.gjw.ridetime.data.*
import com.gjw.ridetime.ride.RideCoordinator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class Page { Home, Settings, About }

class RideViewModel(private val repository: SettingsRepository, private val handle: SavedStateHandle) : ViewModel() {
    val page = handle.getStateFlow("page", Page.Home)
    fun go(next: Page) { handle["page"] = next }
    val ride = RideCoordinator()
    val loaded = repository.data.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val writeError = MutableStateFlow(false)
    val saving = MutableStateFlow(false)

    fun save(value: UserSettings) {
        if (saving.value) return
        saving.value = true
        viewModelScope.launch {
            try {
                repository.save(value)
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
