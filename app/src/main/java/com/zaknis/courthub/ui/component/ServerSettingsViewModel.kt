package com.zaknis.courthub.ui.component

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zaknis.courthub.data.repository.SettingsRepository
import com.zaknis.courthub.di.appContainer
import com.zaknis.courthub.util.Resource
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ServerSettingsUiState(
    val url: String = "",
    val isTesting: Boolean = false,
    val message: String? = null,
    val isError: Boolean = false,
    val isSaved: Boolean = false,
)

class ServerSettingsViewModel(private val repository: SettingsRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(ServerSettingsUiState())
    val uiState: StateFlow<ServerSettingsUiState> = _uiState.asStateFlow()

    private var testJob: Job? = null

    /** Dipanggil setiap dialog dibuka, supaya isian yang dibatalkan sebelumnya tidak tersisa. */
    fun load() {
        testJob?.cancel()
        viewModelScope.launch {
            _uiState.value = ServerSettingsUiState(url = repository.serverUrl.first())
        }
    }

    fun onUrlChange(value: String) {
        testJob?.cancel()
        _uiState.value = ServerSettingsUiState(url = value)
    }

    fun testConnection() {
        testJob?.cancel()
        _uiState.update { it.copy(isTesting = true, message = null) }
        testJob = viewModelScope.launch {
            val result = repository.checkHealth(_uiState.value.url)
            _uiState.update {
                when (result) {
                    is Resource.Success ->
                        it.copy(isTesting = false, message = result.message, isError = false)
                    is Resource.Error ->
                        it.copy(isTesting = false, message = result.message, isError = true)
                }
            }
        }
    }

    fun save() {
        viewModelScope.launch {
            val saved = repository.saveServerUrl(_uiState.value.url)
            _uiState.update {
                if (saved == null) {
                    it.copy(message = SettingsRepository.MSG_INVALID_URL, isError = true)
                } else {
                    it.copy(url = saved, isSaved = true)
                }
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { ServerSettingsViewModel(appContainer.settingsRepository) }
        }
    }
}
