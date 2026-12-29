package com.zaknis.courthub.ui.screen.splash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zaknis.courthub.data.local.UserSummary
import com.zaknis.courthub.data.remote.dto.UserDto
import com.zaknis.courthub.data.repository.AuthRepository
import com.zaknis.courthub.data.repository.SettingsRepository
import com.zaknis.courthub.data.repository.toSummary
import com.zaknis.courthub.di.appContainer
import com.zaknis.courthub.util.Resource
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

sealed interface SplashResult {
    data class SudahLogin(val user: UserSummary) : SplashResult
    data class KeLogin(val pesan: String? = null) : SplashResult
    data object KeOnboarding : SplashResult
}

/**
 * Menentukan layar pertama. Kalau server tidak bisa memastikan sesinya (offline atau sedang
 * bermasalah), user yang masih login tetap masuk memakai data terakhir yang tersimpan, supaya
 * laporan di perangkat bisa dibuka tanpa internet (REQ-EXP-4). Data di server tetap aman karena
 * setiap permintaan diperiksa backend.
 */
internal suspend fun periksaSesi(
    authRepository: AuthRepository,
    onboardingSelesai: suspend () -> Boolean,
): SplashResult {
    if (!authRepository.isLoggedIn.first()) {
        return if (onboardingSelesai()) SplashResult.KeLogin() else SplashResult.KeOnboarding
    }
    val error = when (val me = authRepository.me()) {
        is Resource.Success -> return SplashResult.SudahLogin(me.data.toSummary())
        is Resource.Error -> me
    }
    if (error.code == 401) {
        authRepository.clearSession()
        return SplashResult.KeLogin()
    }
    val ditolak = error.code != null && error.code in 400..499 && error.code != 429
    val tersimpan = authRepository.currentUser.first()
    return if (ditolak || tersimpan == null) {
        SplashResult.KeLogin(error.message)
    } else {
        SplashResult.SudahLogin(tersimpan)
    }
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
            val hasil = periksaSesi(authRepository) {
                settingsRepository.onboardingSelesai.first()
            }
            minimumTampil.join()
            _result.value = hasil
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
