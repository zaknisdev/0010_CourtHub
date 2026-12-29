package com.zaknis.courthub.ui.screen.schedule

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zaknis.courthub.R
import com.zaknis.courthub.data.model.Schedule
import com.zaknis.courthub.ui.component.AlasanDialog
import com.zaknis.courthub.ui.component.BackTopBar
import com.zaknis.courthub.ui.component.ErrorState
import com.zaknis.courthub.ui.component.InfoRow
import com.zaknis.courthub.ui.component.KartuPutih
import com.zaknis.courthub.ui.component.LinkButton
import com.zaknis.courthub.ui.component.LoadingState
import com.zaknis.courthub.util.formatJam
import com.zaknis.courthub.util.formatLengkap

private enum class DialogDetail { BATALKAN, HAPUS }

@Composable
fun ScheduleDetailScreen(
    onBack: () -> Unit,
    onUbah: () -> Unit,
    onSesi: (id: Int) -> Unit,
    onDihapus: (pesan: String) -> Unit,
    onPesan: (String) -> Unit,
    viewModel: ScheduleDetailViewModel = viewModel(factory = ScheduleDetailViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var dialog by rememberSaveable { mutableStateOf<DialogDetail?>(null) }

    LifecycleEventEffect(Lifecycle.Event.ON_START) { viewModel.muat() }
    LaunchedEffect(state.pesan) {
        state.pesan?.let {
            onPesan(it)
            viewModel.onPesanTampil()
        }
    }
    LaunchedEffect(state.idSesi) {
        state.idSesi?.let {
            onSesi(it)
            viewModel.onSesiDibuka()
        }
    }
    LaunchedEffect(state.pesanDihapus) { state.pesanDihapus?.let(onDihapus) }
    // Kalau keluar saat aksi berjalan, hasilnya tidak pernah terlihat.
    BackHandler(enabled = state.isProcessing) {}

    Scaffold(
        topBar = {
            BackTopBar(
                stringResource(R.string.jadwal_detail_jadwal),
                onBack = { if (!state.isProcessing) onBack() },
            )
        },
    ) { innerPadding ->
        Column(Modifier.fillMaxSize().padding(innerPadding)) {
            if (state.isProcessing) LinearProgressIndicator(Modifier.fillMaxWidth())
            val jadwal = state.jadwal
            val error = state.error
            when {
                jadwal != null -> ScheduleInfo(
                    jadwal = jadwal,
                    state = state,
                    onUbah = onUbah,
                    onBukaSesi = viewModel::bukaSesi,
                    onLihatSesi = viewModel::lihatSesi,
                    onDialog = { dialog = it },
                )
                error != null -> ErrorState(error, viewModel::muat, Modifier.fillMaxSize())
                else -> LoadingState(Modifier.fillMaxSize())
            }
        }
    }

    when (dialog) {
        DialogDetail.BATALKAN -> AlasanDialog(
            judul = stringResource(R.string.jadwal_batalkan_jadwal_tanya),
            penjelasan = stringResource(R.string.jadwal_tetap_terlihat_dengan_tanda),
            aksi = stringResource(R.string.jadwal_batalkan_jadwal),
            onDismiss = { dialog = null },
            onAksi = { alasan ->
                dialog = null
                viewModel.batalkan(alasan)
            },
        )
        DialogDetail.HAPUS -> AlertDialog(
            onDismissRequest = { dialog = null },
            title = { Text(stringResource(R.string.jadwal_hapus_jadwal_tanya)) },
            text = { Text(stringResource(R.string.jadwal_ini_dihapus_permanen_dan)) },
            confirmButton = {
                LinkButton(stringResource(R.string.umum_hapus), onClick = {
                    dialog = null
                    viewModel.hapus()
                })
            },
            dismissButton = {
                LinkButton(stringResource(R.string.umum_batal), onClick = { dialog = null })
            },
        )
        null -> Unit
    }
}

@Composable
private fun ScheduleInfo(
    jadwal: Schedule,
    state: ScheduleDetailUiState,
    onUbah: () -> Unit,
    onBukaSesi: () -> Unit,
    onLihatSesi: () -> Unit,
    onDialog: (DialogDetail) -> Unit,
) {
    Box(Modifier.fillMaxSize(), Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(jadwal.tanggal.formatLengkap(), style = MaterialTheme.typography.headlineSmall)
            ScheduleBadges(jadwal)
            KartuPutih {
                InfoRow(
                    stringResource(R.string.umum_jam),
                    formatJam(jadwal.jamMulai, jadwal.jamSelesai),
                )
                InfoRow(stringResource(R.string.umum_lokasi), jadwal.lokasi)
                InfoRow(stringResource(R.string.jadwal_materi), jadwal.materi ?: "-")
                InfoRow(stringResource(R.string.umum_catatan), jadwal.catatan ?: "-")
                InfoRow(
                    stringResource(R.string.jadwal_berulang),
                    stringResource(
                        if (jadwal.berulang) {
                            R.string.jadwal_setiap_minggu
                        } else {
                            R.string.jadwal_tidak
                        },
                    ),
                )
                InfoRow(
                    stringResource(R.string.umum_status),
                    stringResource(
                        if (jadwal.isDibatalkan) {
                            R.string.jadwal_dibatalkan_2
                        } else {
                            R.string.umum_aktif
                        },
                    ),
                )
            }
            val ukuran = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            if (state.bisaBukaSesi) {
                Button(
                    onBukaSesi,
                    ukuran,
                    !state.isProcessing,
                ) { Text(stringResource(R.string.umum_buka_sesi_presensi)) }
            }
            if (state.bisaLihatSesi) {
                Button(
                    onLihatSesi,
                    ukuran,
                    !state.isProcessing,
                ) { Text(stringResource(R.string.jadwal_lihat_sesi_presensi)) }
            }
            if (state.isPengurus) Aksi(state, onUbah, onDialog)
        }
    }
}

@Composable
private fun Aksi(
    state: ScheduleDetailUiState,
    onUbah: () -> Unit,
    onDialog: (DialogDetail) -> Unit,
) {
    val enabled = !state.isProcessing
    val ukuran = Modifier.fillMaxWidth().heightIn(min = 48.dp)
    if (state.bisaDiubah) {
        OutlinedButton(onUbah, ukuran, enabled) { Text(stringResource(R.string.umum_ubah)) }
        OutlinedButton({ onDialog(DialogDetail.BATALKAN) }, ukuran, enabled) {
            Text(stringResource(R.string.jadwal_batalkan_jadwal))
        }
    }
    if (state.bisaDihapus) {
        OutlinedButton(
            onClick = { onDialog(DialogDetail.HAPUS) },
            modifier = ukuran,
            enabled = enabled,
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = MaterialTheme.colorScheme.error
            ),
        ) { Text(stringResource(R.string.umum_hapus)) }
    } else {
        Text(
            stringResource(R.string.jadwal_dengan_presensi_hanya_bisa),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
