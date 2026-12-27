package com.zaknis.courthub.ui.screen.fee

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zaknis.courthub.R
import com.zaknis.courthub.ui.component.BackTopBar
import com.zaknis.courthub.ui.component.ErrorState
import com.zaknis.courthub.ui.component.FormColumn
import com.zaknis.courthub.ui.component.FormTextField
import com.zaknis.courthub.ui.component.LinkButton
import com.zaknis.courthub.ui.component.LoadingButton
import com.zaknis.courthub.ui.component.LoadingState
import com.zaknis.courthub.ui.component.PickerField
import com.zaknis.courthub.ui.screen.schedule.TanggalDialog
import com.zaknis.courthub.util.formatLengkap
import com.zaknis.courthub.util.formatRupiah
import com.zaknis.courthub.util.formatTanggal
import com.zaknis.courthub.util.hariIniWib

@Composable
fun FeeFormScreen(
    onBack: () -> Unit,
    onSelesai: (pesan: String) -> Unit,
    onPesan: (String) -> Unit,
    viewModel: FeeFormViewModel = viewModel(factory = FeeFormViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.pesanSelesai) { state.pesanSelesai?.let(onSelesai) }
    LaunchedEffect(state.pesan) {
        state.pesan?.let {
            onPesan(it)
            viewModel.onPesanTampil()
        }
    }
    // Kalau keluar saat menyimpan, tidak jelas apakah tagihannya tersimpan.
    BackHandler(enabled = state.isSaving) {}

    Scaffold(
        topBar = {
            BackTopBar(
                title = if (state.isUbah) "Ubah Tagihan" else "Buat Tagihan",
                onBack = { if (!state.isSaving) onBack() },
            )
        },
    ) { innerPadding ->
        val loadError = state.loadError
        val fullSize = Modifier.fillMaxSize().padding(innerPadding)
        when {
            state.isLoading -> LoadingState(fullSize)
            loadError != null -> ErrorState(loadError, viewModel::muat, fullSize)
            else -> FormColumn(innerPadding) { FeeFields(state, viewModel) }
        }
    }

    if (state.isKonfirmasi) {
        val input = state.input
        AlertDialog(
            onDismissRequest = viewModel::batalKonfirmasi,
            title = { Text("Buat tagihan ${input.periode.trim()}?") },
            text = {
                Text(
                    "Tagihan akan dibuat untuk semua anggota aktif.\n\n" +
                        "Nominal: ${formatRupiah(input.nominal.toLongOrNull() ?: 0)}\n" +
                        "Jatuh tempo: ${input.jatuhTempo?.formatTanggal().orEmpty()}"
                )
            },
            confirmButton = { LinkButton("Buat Tagihan", onClick = viewModel::buat) },
            dismissButton = { LinkButton("Batal", onClick = viewModel::batalKonfirmasi) },
        )
    }
}

@Composable
private fun FeeFields(state: FeeFormUiState, viewModel: FeeFormViewModel) {
    val input = state.input
    val errors = state.fieldErrors
    val enabled = !state.isSaving
    val focusManager = LocalFocusManager.current
    var showTanggal by rememberSaveable { mutableStateOf(false) }

    FormTextField(
        value = input.periode,
        onValueChange = viewModel::onPeriodeChange,
        label = "Periode",
        error = errors[FeeField.PERIODE],
        enabled = enabled,
        keterangan = "Contoh: Januari 2027",
    )
    AssistChip(
        onClick = viewModel::isiBulanDepan,
        enabled = enabled,
        label = { Text("Bulan depan (${periodeBulanDepan(hariIniWib())})") },
    )
    FormTextField(
        value = input.nominal,
        onValueChange = viewModel::onNominalChange,
        label = "Nominal",
        error = errors[FeeField.NOMINAL],
        enabled = enabled && !state.isNominalTerkunci,
        keyboardType = KeyboardType.Number,
        imeAction = ImeAction.Done,
        keterangan = if (state.isNominalTerkunci) {
            "Nominal tidak bisa diubah karena sudah ada pembayaran lunas"
        } else {
            null
        },
        prefix = "Rp",
        visualTransformation = RibuanTransformation,
    )
    PickerField(
        value = input.jatuhTempo?.formatLengkap().orEmpty(),
        label = "Jatuh tempo",
        icon = R.drawable.ic_event,
        error = errors[FeeField.JATUH_TEMPO],
        enabled = enabled,
        onClick = {
            focusManager.clearFocus() // menutup keyboard
            showTanggal = true
        },
    )
    LoadingButton(
        text = if (state.isUbah) "Simpan" else "Buat Tagihan",
        isLoading = state.isSaving,
        enabled = state.bisaSimpan,
        onClick = viewModel::simpan,
    )

    if (showTanggal) {
        TanggalDialog(
            tanggal = input.jatuhTempo,
            // Tagihan lama boleh dikoreksi ke tanggal yang sudah lewat.
            minimal = if (state.isUbah) null else hariIniWib(),
            onDismiss = { showTanggal = false },
            onPilih = {
                showTanggal = false
                viewModel.onJatuhTempoChange(it)
            },
        )
    }
}
