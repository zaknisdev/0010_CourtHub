package com.zaknis.courthub.ui.screen.login

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.zaknis.courthub.data.remote.dto.UserDto
import com.zaknis.courthub.data.repository.AuthRepository
import com.zaknis.courthub.di.appContainer
import com.zaknis.courthub.navigation.Route
import com.zaknis.courthub.util.Resource
import com.zaknis.courthub.util.Validators
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val email: String = "",
    val emailError: String? = null,
    val passwordError: String? = null,
    val error: String? = null,
    val isLoading: Boolean = false,
    val user: UserDto? = null,
)

/** Password sengaja tidak ikut disimpan ke [tersimpan], karena isinya ditulis sistem ke disk. */
class LoginViewModel(
    private val authRepository: AuthRepository,
    private val tersimpan: SavedStateHandle,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        LoginUiState(
            email = tersimpan[KEY_EMAIL] ?: "",
            // Pesan dari layar sebelumnya, mis. error jaringan dari Splash.
            error = tersimpan[Route.Login.ARG_PESAN],
        )
    )
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    val password = TextFieldState()

    fun onEmailChange(value: String) {
        tersimpan[KEY_EMAIL] = value
        _uiState.update { it.copy(email = value, emailError = null) }
    }

    fun onPasswordEdited() = _uiState.update { it.copy(passwordError = null) }

    fun login() {
        val state = _uiState.value
        if (state.isLoading) return

        val passwordText = password.text.toString()
        val emailError = Validators.email(state.email)
        val passwordError = Validators.password(passwordText)
        if (emailError != null || passwordError != null) {
            _uiState.update {
                it.copy(emailError = emailError, passwordError = passwordError, error = null)
            }
            return
        }

        _uiState.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            val result = authRepository.login(state.email, passwordText)
            if (result is Resource.Success) password.clearText()
            _uiState.update {
                when (result) {
                    is Resource.Success -> it.copy(isLoading = false, user = result.data)
                    is Resource.Error -> it.copy(
                        isLoading = false,
                        error = result.message,
                        emailError = result.fieldErrors["email"],
                        passwordError = result.fieldErrors["password"],
                    )
                }
            }
        }
    }

    companion object {
        private const val KEY_EMAIL = "email"

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                LoginViewModel(
                    authRepository = appContainer.authRepository,
                    tersimpan = createSavedStateHandle(),
                )
            }
        }
    }
}
