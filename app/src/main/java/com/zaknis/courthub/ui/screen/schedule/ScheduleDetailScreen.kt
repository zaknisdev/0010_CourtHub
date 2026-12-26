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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zaknis.courthub.data.model.Schedule
import com.zaknis.courthub.ui.component.AlasanDialog
import com.zaknis.courthub.ui.component.BackTopBar
import com.zaknis.courthub.ui.component.ErrorState
import com.zaknis.courthub.ui.component.InfoRow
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
            BackTopBar("Detail Jadwal", onBack = { if (!state.isProcessing) onBack() })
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
            judul = "Batalkan jadwal?",
            penjelasan = "Jadwal tetap terlihat dengan tanda Dibatalkan dan tidak bisa " +
                "diaktifkan lagi.",
            aksi = "Batalkan Jadwal",
            onDismiss = { dialog = null },
            onAksi = { alasan ->
                dialog = null
                viewModel.batalkan(alasan)
            },
        )
        DialogDetail.HAPUS -> AlertDialog(
            onDismissRequest = { dialog = null },
            title = { Text("Hapus jadwal?") },
            text = { Text("Jadwal ini dihapus permanen dan tidak bisa dikembalikan.") },
            confirmButton = {
                LinkButton("Hapus", onClick = {
                    dialog = null
                    viewModel.hapus()
                })
            },
            dismissButton = { LinkButton("Kembali", onClick = { dialog = null }) },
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
            Column {
                InfoRow("Jam", formatJam(jadwal.jamMulai, jadwal.jamSelesai))
                InfoRow("Lokasi", jadwal.lokasi)
                InfoRow("Materi", jadwal.materi ?: "-")
                InfoRow("Catatan", jadwal.catatan ?: "-")
                InfoRow("Berulang", if (jadwal.berulang) "Setiap minggu" else "Tidak")
                InfoRow("Status", if (jadwal.isDibatalkan) "Dibatalkan" else "Aktif")
            }
            val ukuran = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            if (state.bisaBukaSesi) {
                Button(onBukaSesi, ukuran, !state.isProcessing) { Text("Buka Sesi Presensi") }
            }
            if (state.bisaLihatSesi) {
                Button(onLihatSesi, ukuran, !state.isProcessing) { Text("Lihat Sesi Presensi") }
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
        OutlinedButton(onUbah, ukuran, enabled) { Text("Ubah") }
        OutlinedButton({ onDialog(DialogDetail.BATALKAN) }, ukuran, enabled) {
            Text("Batalkan Jadwal")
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
        ) { Text("Hapus") }
    } else {
        Text(
            "Jadwal dengan presensi hanya bisa dibatalkan",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
