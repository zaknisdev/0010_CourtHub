package com.zaknis.courthub.ui.screen.gantipassword

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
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
        topBar = { BackTopBar("Ganti password", onBack = onBack.takeUnless { wajib }) },
    ) { innerPadding ->
        FormColumn(innerPadding) {
            if (wajib) {
                Text(
                    "Password kamu diatur ulang Pengurus, buat password baru dulu",
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            state.error?.let { ErrorBanner(it) }

            PasswordField(
                state = viewModel.lama,
                label = "Password lama",
                error = state.lamaError,
                enabled = enabled,
                onEdited = viewModel::onLamaEdited,
            )
            PasswordField(
                state = viewModel.baru,
                label = "Password baru",
                error = state.baruError,
                enabled = enabled,
                onEdited = viewModel::onBaruEdited,
            )
            PasswordField(
                state = viewModel.konfirmasi,
                label = "Konfirmasi password baru",
                error = state.konfirmasiError,
                enabled = enabled,
                onEdited = viewModel::onKonfirmasiEdited,
                imeAction = ImeAction.Done,
                onSubmit = viewModel::simpan,
            )
            LoadingButton(
                "Simpan password",
                isLoading = state.isLoading,
                onClick = viewModel::simpan,
            )
            if (wajib) {
                LinkButton(
                    "Keluar",
                    onClick = viewModel::keluar,
                    enabled = enabled,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
            }
        }
    }
}
