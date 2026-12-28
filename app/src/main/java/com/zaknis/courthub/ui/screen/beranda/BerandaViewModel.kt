package com.zaknis.courthub.ui.screen.beranda

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zaknis.courthub.data.local.NotificationSettingsStore
import com.zaknis.courthub.data.repository.AuthRepository
import com.zaknis.courthub.data.repository.NotificationRepository
import com.zaknis.courthub.di.appContainer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BerandaUiState(
    val userId: Int? = null,
    val nama: String = "",
    val fotoUrl: String? = null,
    /** Untuk badge lonceng. */
    val belumDibaca: Int = 0,
    val tawarkanIzinNotifikasi: Boolean = false,
    val isLoggingOut: Boolean = false,
    val isLoggedOut: Boolean = false,
)

/** Dipakai bersama oleh Beranda Pengurus dan Beranda Anggota. */
class BerandaViewModel(
    private val authRepository: AuthRepository,
    private val notificationRepository: NotificationRepository,
    private val notificationSettings: NotificationSettingsStore,
) : ViewModel() {

    private val _uiState = MutableStateFlow(BerandaUiState())
    val uiState: StateFlow<BerandaUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            authRepository.currentUser.filterNotNull().collect { user ->
                _uiState.update { it.copy(userId = user.id, nama = user.nama, fotoUrl = user.fotoUrl) }
            }
        }
        viewModelScope.launch {
            notificationRepository.belumDibaca.collect { jumlah ->
                _uiState.update { it.copy(belumDibaca = jumlah) }
            }
        }
        viewModelScope.launch {
            notificationSettings.izinSudahDitawarkan.collect { sudah ->
                _uiState.update { it.copy(tawarkanIzinNotifikasi = !sudah) }
            }
        }
    }

    fun onTampil() {
        viewModelScope.launch { notificationRepository.segarkanBelumDibaca() }
    }

    fun onIzinDitawarkan() {
        viewModelScope.launch { notificationSettings.tandaiIzinDitawarkan() }
    }

    fun logout() {
        if (_uiState.value.isLoggingOut) return
        _uiState.update { it.copy(isLoggingOut = true) }
        viewModelScope.launch {
            authRepository.logout() // token lokal terhapus walaupun API gagal
            _uiState.update { it.copy(isLoggingOut = false, isLoggedOut = true) }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                BerandaViewModel(
                    authRepository = appContainer.authRepository,
                    notificationRepository = appContainer.notificationRepository,
                    notificationSettings = appContainer.notificationSettingsStore,
                )
            }
        }
    }
}
