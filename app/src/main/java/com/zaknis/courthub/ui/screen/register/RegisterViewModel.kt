package com.zaknis.courthub.ui.screen.register

import androidx.compose.foundation.text.input.TextFieldState
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zaknis.courthub.data.remote.dto.RegisterRequest
import com.zaknis.courthub.data.repository.AuthRepository
import com.zaknis.courthub.di.appContainer
import com.zaknis.courthub.util.Resource
import com.zaknis.courthub.util.Validators
import com.zaknis.courthub.util.digitsOnly
import com.zaknis.courthub.util.toFieldErrors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Nama field sesuai backend, supaya error 400 bisa langsung dipasangkan. */
object RegisterField {
    const val NAMA = "nama"
    const val NIM = "nim"
    const val EMAIL = "email"
    const val NO_HP = "no_hp"
    const val ANGKATAN = "angkatan"
    const val PASSWORD = "password"
    const val KONFIRMASI = "konfirmasi_password"

    val ALL = setOf(NAMA, NIM, EMAIL, NO_HP, ANGKATAN, PASSWORD, KONFIRMASI)
}

data class RegisterUiState(
    val nama: String = "",
    val nim: String = "",
    val email: String = "",
    val noHp: String = "",
    val angkatan: String = "",
    val fieldErrors: Map<String, String> = emptyMap(),
    val error: String? = null,
    val isLoading: Boolean = false,
    val isBerhasil: Boolean = false,
)

class RegisterViewModel(private val authRepository: AuthRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState: StateFlow<RegisterUiState> = _uiState.asStateFlow()

    val password = TextFieldState()
    val konfirmasi = TextFieldState()

    fun onNamaChange(value: String) = edit(RegisterField.NAMA) { it.copy(nama = value) }
    fun onEmailChange(value: String) = edit(RegisterField.EMAIL) { it.copy(email = value) }
    fun onNimChange(value: String) =
        edit(RegisterField.NIM) { it.copy(nim = value.digitsOnly(11)) }
    fun onNoHpChange(value: String) =
        edit(RegisterField.NO_HP) { it.copy(noHp = value.digitsOnly(15)) }
    fun onAngkatanChange(value: String) =
        edit(RegisterField.ANGKATAN) { it.copy(angkatan = value.digitsOnly(4)) }
    fun onPasswordEdited() = edit(RegisterField.PASSWORD) { it }
    fun onKonfirmasiEdited() = edit(RegisterField.KONFIRMASI) { it }

    private fun edit(field: String, change: (RegisterUiState) -> RegisterUiState) =
        _uiState.update { change(it).copy(fieldErrors = it.fieldErrors - field) }

    fun daftar() {
        val state = _uiState.value
        if (state.isLoading) return

        val passwordText = password.text.toString()
        val konfirmasiText = konfirmasi.text.toString()
        val errors = buildMap {
            Validators.nama(state.nama)?.let { put(RegisterField.NAMA, it) }
            Validators.nim(state.nim)?.let { put(RegisterField.NIM, it) }
            Validators.email(state.email)?.let { put(RegisterField.EMAIL, it) }
            Validators.noHp(state.noHp)?.let { put(RegisterField.NO_HP, it) }
            Validators.angkatan(state.angkatan)?.let { put(RegisterField.ANGKATAN, it) }
            Validators.password(passwordText)?.let { put(RegisterField.PASSWORD, it) }
            Validators.konfirmasi(konfirmasiText, passwordText)
                ?.let { put(RegisterField.KONFIRMASI, it) }
        }
        if (errors.isNotEmpty()) {
            _uiState.update { it.copy(fieldErrors = errors, error = null) }
            return
        }

        _uiState.update { it.copy(isLoading = true, fieldErrors = emptyMap(), error = null) }
        viewModelScope.launch {
            val result = authRepository.register(
                RegisterRequest(
                    nama = state.nama.trim(),
                    nim = state.nim,
                    email = state.email.trim(),
                    password = passwordText,
                    konfirmasiPassword = konfirmasiText,
                    noHp = state.noHp,
                    angkatan = state.angkatan,
                )
            )
            _uiState.update {
                when (result) {
                    is Resource.Success -> it.copy(isLoading = false, isBerhasil = true)
                    is Resource.Error -> {
                        val serverErrors = result.toFieldErrors(RegisterField.ALL)
                        it.copy(
                            isLoading = false,
                            fieldErrors = serverErrors,
                            // Kalau sudah tampil di bawah field, tidak perlu diulang di atas form.
                            error = result.message.takeIf { serverErrors.isEmpty() },
                        )
                    }
                }
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { RegisterViewModel(appContainer.authRepository) }
        }
    }
}
