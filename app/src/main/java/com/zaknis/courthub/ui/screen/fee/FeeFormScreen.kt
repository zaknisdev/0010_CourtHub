package com.zaknis.courthub.ui.screen.fee

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.res.stringResource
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
                title = stringResource(
                    if (state.isUbah) R.string.iuran_ubah_tagihan else R.string.iuran_buat_tagihan,
                ),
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
            title = {
                Text(stringResource(R.string.iuran_buat_tagihan_tanya, input.periode.trim()))
            },
            text = {
                Text(
                    stringResource(
                        R.string.iuran_tagihan_akan_dibuat_untuk_semua,
                        formatRupiah(input.nominal.toLongOrNull() ?: 0),
                        input.jatuhTempo?.formatTanggal().orEmpty(),
                    )
                )
            },
            confirmButton = {
                LinkButton(stringResource(R.string.iuran_buat_tagihan), onClick = viewModel::buat)
            },
            dismissButton = {
                LinkButton(
                    stringResource(R.string.umum_batal),
                    onClick = viewModel::batalKonfirmasi,
                )
            },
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
        label = stringResource(R.string.umum_periode),
        error = errors[FeeField.PERIODE],
        enabled = enabled,
        keterangan = stringResource(R.string.iuran_contoh_januari_2027),
    )
    AssistChip(
        onClick = viewModel::isiBulanDepan,
        enabled = enabled,
        colors = AssistChipDefaults.assistChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        label = {
            Text(stringResource(R.string.iuran_bulan_depan, periodeBulanDepan(hariIniWib())))
        },
    )
    FormTextField(
        value = input.nominal,
        onValueChange = viewModel::onNominalChange,
        label = stringResource(R.string.iuran_nominal),
        error = errors[FeeField.NOMINAL],
        enabled = enabled && !state.isNominalTerkunci,
        keyboardType = KeyboardType.Number,
        imeAction = ImeAction.Done,
        keterangan = if (state.isNominalTerkunci) {
            stringResource(R.string.iuran_nominal_tidak_bisa_diubah_karena)
        } else {
            null
        },
        prefix = stringResource(R.string.iuran_rp),
        visualTransformation = RibuanTransformation,
    )
    PickerField(
        value = input.jatuhTempo?.formatLengkap().orEmpty(),
        label = stringResource(R.string.iuran_jatuh_tempo),
        icon = R.drawable.ic_event,
        error = errors[FeeField.JATUH_TEMPO],
        enabled = enabled,
        onClick = {
            focusManager.clearFocus() // menutup keyboard
            showTanggal = true
        },
    )
    LoadingButton(
        text = stringResource(
            if (state.isUbah) R.string.umum_simpan else R.string.iuran_buat_tagihan,
        ),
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
