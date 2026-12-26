package com.zaknis.courthub.ui.screen.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zaknis.courthub.data.repository.SettingsRepository
import com.zaknis.courthub.di.appContainer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class OnboardingViewModel(private val settingsRepository: SettingsRepository) : ViewModel() {

    private val _isSelesai = MutableStateFlow(false)
    val isSelesai: StateFlow<Boolean> = _isSelesai.asStateFlow()

    fun selesai() {
        viewModelScope.launch {
            settingsRepository.setOnboardingSelesai()
            _isSelesai.value = true
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { OnboardingViewModel(appContainer.settingsRepository) }
        }
    }
}
