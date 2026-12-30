package com.zaknis.courthub.ui.screen.match

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zaknis.courthub.R
import com.zaknis.courthub.data.model.JenisMatch
import com.zaknis.courthub.ui.component.BackTopBar
import com.zaknis.courthub.ui.component.ErrorState
import com.zaknis.courthub.ui.component.FormColumn
import com.zaknis.courthub.ui.component.FormTextField
import com.zaknis.courthub.ui.component.LoadingButton
import com.zaknis.courthub.ui.component.LoadingState
import com.zaknis.courthub.ui.component.PickerField
import com.zaknis.courthub.ui.screen.schedule.JamDialog
import com.zaknis.courthub.ui.screen.schedule.TanggalDialog
import com.zaknis.courthub.util.formatJam
import com.zaknis.courthub.util.formatLengkap
import java.time.LocalTime

private val JAM_AWAL = LocalTime.of(16, 0)

private enum class PemilihMatch { TANGGAL, JAM }

@Composable
fun MatchFormScreen(
    onBack: () -> Unit,
    onSelesai: (pesan: String) -> Unit,
    onPesan: (String) -> Unit,
    viewModel: MatchFormViewModel = viewModel(factory = MatchFormViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.pesanSelesai) { state.pesanSelesai?.let(onSelesai) }
    LaunchedEffect(state.pesan) {
        state.pesan?.let {
            onPesan(it)
            viewModel.onPesanTampil()
        }
    }
    // Kalau keluar saat menyimpan, tidak jelas apakah datanya tersimpan.
    BackHandler(enabled = state.isSaving) {}

    Scaffold(
        topBar = {
            BackTopBar(
                title = stringResource(
                    if (state.isUbah) {
                        R.string.pertandingan_ubah_pertandingan
                    } else {
                        R.string.pertandingan_tambah_pertandingan
                    },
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
            else -> FormColumn(innerPadding) { MatchFields(state, viewModel) }
        }
    }
}

@Composable
private fun MatchFields(state: MatchFormUiState, viewModel: MatchFormViewModel) {
    val input = state.input
    val errors = state.fieldErrors
    val enabled = !state.isSaving
    val focusManager = LocalFocusManager.current
    var terbuka by rememberSaveable { mutableStateOf<PemilihMatch?>(null) }

    fun buka(pemilih: PemilihMatch) {
        focusManager.clearFocus() // menutup keyboard
        terbuka = pemilih
    }

    FormTextField(
        value = input.lawan,
        onValueChange = viewModel::onLawanChange,
        label = stringResource(R.string.pertandingan_nama_lawan),
        capitalization = KeyboardCapitalization.Words,
        error = errors[MatchField.LAWAN],
        enabled = enabled,
    )
    PickerField(
        value = input.tanggal?.formatLengkap().orEmpty(),
        label = stringResource(R.string.umum_tanggal),
        icon = R.drawable.ic_event,
        error = errors[MatchField.TANGGAL],
        enabled = enabled,
        onClick = { buka(PemilihMatch.TANGGAL) },
    )
    PickerField(
        value = input.jam?.formatJam().orEmpty(),
        label = stringResource(R.string.umum_jam),
        icon = R.drawable.ic_schedule,
        error = errors[MatchField.JAM],
        enabled = enabled,
        onClick = { buka(PemilihMatch.JAM) },
    )
    FormTextField(
        value = input.lokasi,
        onValueChange = viewModel::onLokasiChange,
        label = stringResource(R.string.umum_lokasi),
        error = errors[MatchField.LOKASI],
        enabled = enabled,
        imeAction = ImeAction.Done,
    )
    PilihanJenis(input.jenis, errors[MatchField.JENIS], enabled, viewModel::onJenisChange)
    LoadingButton(
        stringResource(R.string.umum_simpan),
        isLoading = state.isSaving,
        onClick = viewModel::simpan,
    )

    when (terbuka) {
        PemilihMatch.TANGGAL -> TanggalDialog(
            tanggal = input.tanggal,
            minimal = null,
            onDismiss = { terbuka = null },
            onPilih = {
                terbuka = null
                viewModel.onTanggalChange(it)
            },
        )
        PemilihMatch.JAM -> JamDialog(
            judul = stringResource(R.string.umum_jam),
            awal = input.jam ?: JAM_AWAL,
            onDismiss = { terbuka = null },
            onPilih = {
                terbuka = null
                viewModel.onJamChange(it)
            },
        )
        null -> Unit
    }
}

@Composable
private fun PilihanJenis(
    selected: JenisMatch,
    error: String?,
    enabled: Boolean,
    onPilih: (JenisMatch) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            stringResource(R.string.umum_jenis_pertandingan),
            style = MaterialTheme.typography.bodyMedium,
        )
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            JenisMatch.entries.forEachIndexed { index, jenis ->
                SegmentedButton(
                    selected = jenis == selected,
                    onClick = { onPilih(jenis) },
                    shape = SegmentedButtonDefaults.itemShape(index, JenisMatch.entries.size),
                    enabled = enabled,
                    colors = SegmentedButtonDefaults.colors(
                        inactiveContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ),
                    label = { Text(jenis.label, maxLines = 1) },
                )
            }
        }
        if (error != null) {
            Text(
                error,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
