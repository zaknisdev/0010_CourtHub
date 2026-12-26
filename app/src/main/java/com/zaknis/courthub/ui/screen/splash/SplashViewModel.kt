package com.zaknis.courthub.ui.screen.splash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zaknis.courthub.data.remote.dto.UserDto
import com.zaknis.courthub.data.repository.AuthRepository
import com.zaknis.courthub.data.repository.SettingsRepository
import com.zaknis.courthub.di.appContainer
import com.zaknis.courthub.util.Resource
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

sealed interface SplashResult {
    data class SudahLogin(val user: UserDto) : SplashResult
    data class KeLogin(val pesan: String? = null) : SplashResult
    data object KeOnboarding : SplashResult
}

class SplashViewModel(
    private val authRepository: AuthRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val _result = MutableStateFlow<SplashResult?>(null)
    val result: StateFlow<SplashResult?> = _result.asStateFlow()

    init {
        viewModelScope.launch {
            val minimumTampil = launch { delay(MIN_TAMPIL_MS) }
            val hasil = periksaSesi()
            minimumTampil.join()
            _result.value = hasil
        }
    }

    private suspend fun periksaSesi(): SplashResult {
        if (!authRepository.isLoggedIn.first()) {
            return if (settingsRepository.onboardingSelesai.first()) {
                SplashResult.KeLogin()
            } else {
                SplashResult.KeOnboarding
            }
        }
        return when (val me = authRepository.me()) {
            is Resource.Success -> SplashResult.SudahLogin(me.data)
            is Resource.Error -> if (me.code == 401) {
                authRepository.clearSession()
                SplashResult.KeLogin()
            } else {
                // Jaringan/server bermasalah: sesi mungkin masih valid, token jangan dihapus.
                SplashResult.KeLogin(me.message)
            }
        }
    }

    companion object {
        private const val MIN_TAMPIL_MS = 900L

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                SplashViewModel(appContainer.authRepository, appContainer.settingsRepository)
            }
        }
    }
}
