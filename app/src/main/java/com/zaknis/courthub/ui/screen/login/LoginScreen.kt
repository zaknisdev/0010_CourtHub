package com.zaknis.courthub.ui.screen.login

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zaknis.courthub.R
import com.zaknis.courthub.data.remote.dto.UserDto
import com.zaknis.courthub.ui.component.ErrorBanner
import com.zaknis.courthub.ui.component.FormColumn
import com.zaknis.courthub.ui.component.FormTextField
import com.zaknis.courthub.ui.component.KartuUtama
import com.zaknis.courthub.ui.component.LinkButton
import com.zaknis.courthub.ui.component.LoadingButton
import com.zaknis.courthub.ui.component.PasswordField
import com.zaknis.courthub.ui.component.ServerSettingsDialog

@Composable
fun LoginScreen(
    onLoggedIn: (UserDto) -> Unit,
    onDaftar: () -> Unit,
    viewModel: LoginViewModel = viewModel(factory = LoginViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showServerSettings by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state.user) { state.user?.let(onLoggedIn) }

    Scaffold { innerPadding ->
        FormColumn(innerPadding) {
            KartuUtama {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        painterResource(R.drawable.ic_basketball),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(56.dp),
                    )
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = { showServerSettings = true }) {
                        Icon(
                            painterResource(R.drawable.ic_settings),
                            contentDescription = stringResource(R.string.umum_pengaturan_server),
                        )
                    }
                }
                Spacer(Modifier.height(48.dp))
                Text(
                    stringResource(R.string.login_masuk_ke_courthub_ai),
                    style = MaterialTheme.typography.headlineMedium,
                )
            }
            Spacer(Modifier.height(4.dp))

            state.error?.let { ErrorBanner(it) }

            FormTextField(
                value = state.email,
                onValueChange = viewModel::onEmailChange,
                label = stringResource(R.string.umum_email),
                error = state.emailError,
                enabled = !state.isLoading,
                keyboardType = KeyboardType.Email,
            )
            PasswordField(
                state = viewModel.password,
                label = stringResource(R.string.umum_password),
                error = state.passwordError,
                enabled = !state.isLoading,
                onEdited = viewModel::onPasswordEdited,
                imeAction = ImeAction.Done,
                onSubmit = viewModel::login,
            )
            LoadingButton(
                stringResource(R.string.login_masuk),
                isLoading = state.isLoading,
                onClick = viewModel::login,
            )
            LinkButton(
                stringResource(R.string.login_belum_punya_akun_daftar),
                onClick = onDaftar,
                enabled = !state.isLoading,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
    }

    if (showServerSettings) {
        ServerSettingsDialog(onDismiss = { showServerSettings = false })
    }
}
