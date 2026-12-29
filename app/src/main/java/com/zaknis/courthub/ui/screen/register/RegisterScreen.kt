package com.zaknis.courthub.ui.screen.register

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zaknis.courthub.R
import com.zaknis.courthub.ui.component.BackTopBar
import com.zaknis.courthub.ui.component.ErrorBanner
import com.zaknis.courthub.ui.component.FormColumn
import com.zaknis.courthub.ui.component.FormTextField
import com.zaknis.courthub.ui.component.LinkButton
import com.zaknis.courthub.ui.component.LoadingButton
import com.zaknis.courthub.ui.component.PasswordField

@Composable
fun RegisterScreen(
    onBack: () -> Unit,
    viewModel: RegisterViewModel = viewModel(factory = RegisterViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val enabled = !state.isLoading
    val errors = state.fieldErrors

    Scaffold(
        topBar = { BackTopBar(stringResource(R.string.daftar_akun), onBack) },
    ) { innerPadding ->
        FormColumn(innerPadding) {
            state.error?.let { ErrorBanner(it) }

            FormTextField(
                value = state.nama,
                onValueChange = viewModel::onNamaChange,
                label = stringResource(R.string.umum_nama),
                capitalization = KeyboardCapitalization.Words,
                error = errors[RegisterField.NAMA],
                enabled = enabled,
            )
            FormTextField(
                value = state.nim,
                onValueChange = viewModel::onNimChange,
                label = stringResource(R.string.umum_nim),
                error = errors[RegisterField.NIM],
                enabled = enabled,
                keyboardType = KeyboardType.Number,
            )
            FormTextField(
                value = state.email,
                onValueChange = viewModel::onEmailChange,
                label = stringResource(R.string.umum_email),
                error = errors[RegisterField.EMAIL],
                enabled = enabled,
                keyboardType = KeyboardType.Email,
            )
            FormTextField(
                value = state.noHp,
                onValueChange = viewModel::onNoHpChange,
                label = stringResource(R.string.umum_no_hp),
                error = errors[RegisterField.NO_HP],
                enabled = enabled,
                keyboardType = KeyboardType.Phone,
            )
            FormTextField(
                value = state.angkatan,
                onValueChange = viewModel::onAngkatanChange,
                label = stringResource(R.string.umum_angkatan),
                error = errors[RegisterField.ANGKATAN],
                enabled = enabled,
                keyboardType = KeyboardType.Number,
            )
            PasswordField(
                state = viewModel.password,
                label = stringResource(R.string.umum_password),
                error = errors[RegisterField.PASSWORD],
                enabled = enabled,
                onEdited = viewModel::onPasswordEdited,
            )
            PasswordField(
                state = viewModel.konfirmasi,
                label = stringResource(R.string.daftar_konfirmasi_password),
                error = errors[RegisterField.KONFIRMASI],
                enabled = enabled,
                onEdited = viewModel::onKonfirmasiEdited,
                imeAction = ImeAction.Done,
                onSubmit = viewModel::daftar,
            )
            LoadingButton(
                stringResource(R.string.daftar_daftar),
                isLoading = state.isLoading,
                onClick = viewModel::daftar,
            )
        }
    }

    if (state.isBerhasil) {
        AlertDialog(
            onDismissRequest = onBack,
            title = { Text(stringResource(R.string.daftar_pendaftaran_terkirim)) },
            text = {
                Text(stringResource(R.string.daftar_pendaftaran_terkirim_akun_kamu_akan))
            },
            confirmButton = {
                LinkButton(stringResource(R.string.daftar_ke_halaman_masuk), onClick = onBack)
            },
        )
    }
}
