package com.zaknis.courthub.ui.screen.devtest

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zaknis.courthub.CourtHubApp
import com.zaknis.courthub.data.repository.AuthRepository
import com.zaknis.courthub.data.repository.ServerRepository
import com.zaknis.courthub.util.Resource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DevTestUiState(
    val serverUrl: String = "",
    val email: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val result: String = "Belum ada request",
    val isTokenSaved: Boolean = false,
    val savedUser: String? = null,
    val isSessionExpired: Boolean = false,
)

// TODO(H3): hapus bersama DevTestScreen setelah Splash/Login tersedia.
class DevTestViewModel(
    private val authRepository: AuthRepository,
    private val serverRepository: ServerRepository,
    sessionExpired: Flow<Unit>,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DevTestUiState())
    val uiState: StateFlow<DevTestUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val url = serverRepository.serverUrl.first()
            _uiState.update { it.copy(serverUrl = url) }
        }
        viewModelScope.launch {
            authRepository.isLoggedIn.collect { loggedIn ->
                _uiState.update { it.copy(isTokenSaved = loggedIn) }
            }
        }
        viewModelScope.launch {
            authRepository.currentUser.collect { user ->
                _uiState.update { state ->
                    state.copy(savedUser = user?.let { "${it.nama} (${it.role}, ${it.status})" })
                }
            }
        }
        viewModelScope.launch {
            sessionExpired.collect { _uiState.update { it.copy(isSessionExpired = true) } }
        }
    }

    fun onServerUrlChange(value: String) = _uiState.update { it.copy(serverUrl = value) }
    fun onEmailChange(value: String) = _uiState.update { it.copy(email = value) }
    fun onPasswordChange(value: String) = _uiState.update { it.copy(password = value) }

    fun saveServerUrl() {
        viewModelScope.launch {
            val saved = serverRepository.saveServerUrl(_uiState.value.serverUrl)
            _uiState.update {
                if (saved == null) {
                    it.copy(result = "Alamat server tidak valid")
                } else {
                    it.copy(serverUrl = saved, result = "Alamat server disimpan: $saved")
                }
            }
        }
    }

    fun checkServer() = request("Cek Server", { serverRepository.checkHealth() }) {
        "time: ${it.time}"
    }

    fun login() = request(
        "Login",
        { authRepository.login(_uiState.value.email, _uiState.value.password) },
    ) { "${it.nama} (${it.role})" }

    fun me() = request("Me", { authRepository.me() }) {
        "id: ${it.id}\nnama: ${it.nama}\nemail: ${it.email}\nnim: ${it.nim}\n" +
            "role: ${it.role}\nstatus: ${it.status}"
    }

    fun logout() = request("Logout", { authRepository.logout() }) { "" }

    private fun <T> request(
        label: String,
        call: suspend () -> Resource<T>,
        describe: (T) -> String,
    ) {
        if (_uiState.value.isLoading) return
        _uiState.update { it.copy(isLoading = true, isSessionExpired = false) }
        viewModelScope.launch {
            val text = when (val result = call()) {
                is Resource.Success -> listOf(
                    "$label: BERHASIL",
                    result.message,
                    describe(result.data),
                )
                is Resource.Error -> listOf(
                    "$label: GAGAL" + result.code?.let { " (HTTP $it)" }.orEmpty(),
                    result.message,
                ) + result.fieldErrors.map { (field, message) -> "• $field: $message" }
            }
            _uiState.update {
                it.copy(
                    isLoading = false,
                    result = text.filter(String::isNotBlank).joinToString("\n"),
                )
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val container = (this[APPLICATION_KEY] as CourtHubApp).container
                DevTestViewModel(
                    authRepository = container.authRepository,
                    serverRepository = container.serverRepository,
                    sessionExpired = container.sessionExpired,
                )
            }
        }
    }
}
