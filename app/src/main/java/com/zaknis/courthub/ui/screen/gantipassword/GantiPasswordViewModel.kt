package com.zaknis.courthub.ui.screen.gantipassword

import androidx.compose.foundation.text.input.TextFieldState
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zaknis.courthub.data.repository.AuthRepository
import com.zaknis.courthub.di.appContainer
import com.zaknis.courthub.util.Resource
import com.zaknis.courthub.util.Validators
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GantiPasswordUiState(
    val lamaError: String? = null,
    val baruError: String? = null,
    val konfirmasiError: String? = null,
    val error: String? = null,
    val isLoading: Boolean = false,
    val isBerhasil: Boolean = false,
    val isKeluar: Boolean = false,
)

class GantiPasswordViewModel(private val authRepository: AuthRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(GantiPasswordUiState())
    val uiState: StateFlow<GantiPasswordUiState> = _uiState.asStateFlow()

    val lama = TextFieldState()
    val baru = TextFieldState()
    val konfirmasi = TextFieldState()

    fun onLamaEdited() = _uiState.update { it.copy(lamaError = null) }
    fun onBaruEdited() = _uiState.update { it.copy(baruError = null) }
    fun onKonfirmasiEdited() = _uiState.update { it.copy(konfirmasiError = null) }

    fun simpan() {
        if (_uiState.value.isLoading) return

        val lamaText = lama.text.toString()
        val baruText = baru.text.toString()
        val konfirmasiText = konfirmasi.text.toString()
        val lamaError = if (lamaText.isBlank()) "Password lama wajib diisi" else null
        val baruError = Validators.password(baruText)
        val konfirmasiError = Validators.konfirmasi(konfirmasiText, baruText)
        if (lamaError != null || baruError != null || konfirmasiError != null) {
            _uiState.value = GantiPasswordUiState(lamaError, baruError, konfirmasiError)
            return
        }

        _uiState.value = GantiPasswordUiState(isLoading = true)
        viewModelScope.launch {
            _uiState.value =
                when (val result = authRepository.changePassword(
                    lamaText,
                    baruText,
                    konfirmasiText,
                )) {
                    is Resource.Success -> GantiPasswordUiState(isBerhasil = true)
                    is Resource.Error -> GantiPasswordUiState(
                        lamaError = result.fieldErrors["password_lama"],
                        baruError = result.fieldErrors["password_baru"],
                        konfirmasiError = result.fieldErrors["konfirmasi_password"],
                        error = result.message,
                    )
                }
        }
    }

    fun keluar() {
        if (_uiState.value.isLoading) return
        _uiState.value = GantiPasswordUiState(isLoading = true)
        viewModelScope.launch {
            authRepository.logout()
            _uiState.value = GantiPasswordUiState(isKeluar = true)
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { GantiPasswordViewModel(appContainer.authRepository) }
        }
    }
}
