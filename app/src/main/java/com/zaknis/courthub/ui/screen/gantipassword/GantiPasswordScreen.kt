package com.zaknis.courthub.ui.screen.gantipassword

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zaknis.courthub.R
import com.zaknis.courthub.ui.component.BackTopBar
import com.zaknis.courthub.ui.component.ErrorBanner
import com.zaknis.courthub.ui.component.FormColumn
import com.zaknis.courthub.ui.component.LinkButton
import com.zaknis.courthub.ui.component.LoadingButton
import com.zaknis.courthub.ui.component.PasswordField

/**
 * @param wajib true kalau password diatur ulang Pengurus: tanpa tombol kembali, hanya bisa
 *   mengganti password atau keluar.
 */
@Composable
fun GantiPasswordScreen(
    wajib: Boolean,
    onBack: () -> Unit,
    onBerhasil: () -> Unit,
    onKeluar: () -> Unit,
    viewModel: GantiPasswordViewModel = viewModel(factory = GantiPasswordViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val enabled = !state.isLoading

    LaunchedEffect(state.isBerhasil) { if (state.isBerhasil) onBerhasil() }
    LaunchedEffect(state.isKeluar) { if (state.isKeluar) onKeluar() }

    Scaffold(
        topBar = {
            BackTopBar(
                stringResource(R.string.umum_ganti_password),
                onBack = onBack.takeUnless { wajib },
            )
        },
    ) { innerPadding ->
        FormColumn(innerPadding) {
            if (wajib) {
                Text(
                    stringResource(R.string.password_kamu_diatur_ulang_pengurus),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            state.error?.let { ErrorBanner(it) }

            PasswordField(
                state = viewModel.lama,
                label = stringResource(R.string.password_lama),
                error = state.lamaError,
                enabled = enabled,
                onEdited = viewModel::onLamaEdited,
            )
            PasswordField(
                state = viewModel.baru,
                label = stringResource(R.string.password_baru),
                error = state.baruError,
                enabled = enabled,
                onEdited = viewModel::onBaruEdited,
            )
            PasswordField(
                state = viewModel.konfirmasi,
                label = stringResource(R.string.password_konfirmasi_password_baru),
                error = state.konfirmasiError,
                enabled = enabled,
                onEdited = viewModel::onKonfirmasiEdited,
                imeAction = ImeAction.Done,
                onSubmit = viewModel::simpan,
            )
            LoadingButton(
                stringResource(R.string.umum_simpan),
                isLoading = state.isLoading,
                onClick = viewModel::simpan,
            )
            if (wajib) {
                LinkButton(
                    stringResource(R.string.umum_keluar),
                    onClick = viewModel::keluar,
                    enabled = enabled,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
            }
        }
    }
}
