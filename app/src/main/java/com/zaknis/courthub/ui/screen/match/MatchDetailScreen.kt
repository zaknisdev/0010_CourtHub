package com.zaknis.courthub.ui.screen.match

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zaknis.courthub.data.model.MAKS_ROSTER
import com.zaknis.courthub.data.model.MatchDetail
import com.zaknis.courthub.data.model.StatusMatch
import com.zaknis.courthub.data.repository.aksi
import com.zaknis.courthub.ui.component.AlasanDialog
import com.zaknis.courthub.ui.component.BackTopBar
import com.zaknis.courthub.ui.component.ErrorState
import com.zaknis.courthub.ui.component.InfoRow
import com.zaknis.courthub.ui.component.LinkButton
import com.zaknis.courthub.ui.component.LoadingState
import com.zaknis.courthub.util.formatJam
import com.zaknis.courthub.util.formatLengkap

private enum class DialogMatch { BATALKAN, HAPUS }

@Composable
fun MatchDetailScreen(
    onBack: () -> Unit,
    onUbah: () -> Unit,
    onRoster: () -> Unit,
    onSkor: () -> Unit,
    onStatistik: () -> Unit,
    onSaranStarter: () -> Unit,
    onDihapus: (pesan: String) -> Unit,
    onPesan: (String) -> Unit,
    viewModel: MatchDetailViewModel = viewModel(factory = MatchDetailViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var dialog by rememberSaveable { mutableStateOf<DialogMatch?>(null) }

    LifecycleEventEffect(Lifecycle.Event.ON_START) { viewModel.muat() }
    LaunchedEffect(state.pesan) {
        state.pesan?.let {
            onPesan(it)
            viewModel.onPesanTampil()
        }
    }
    LaunchedEffect(state.pesanDihapus) { state.pesanDihapus?.let(onDihapus) }
    // Kalau keluar saat aksi berjalan, hasilnya tidak pernah terlihat.
    BackHandler(enabled = state.isProcessing) {}

    Scaffold(
        topBar = {
            BackTopBar("Detail Pertandingan", onBack = { if (!state.isProcessing) onBack() })
        },
    ) { innerPadding ->
        Column(Modifier.fillMaxSize().padding(innerPadding)) {
            if (state.isProcessing) LinearProgressIndicator(Modifier.fillMaxWidth())
            val detail = state.detail
            val error = state.error
            when {
                detail != null -> Isi(detail) {
                    if (state.isPengurus) {
                        Aksi(
                            state = state,
                            onUbah = onUbah,
                            onRoster = onRoster,
                            onSkor = onSkor,
                            onStatistik = onStatistik,
                            onSaranStarter = onSaranStarter,
                            onDialog = { dialog = it },
                        )
                    }
                }
                error != null -> ErrorState(error, viewModel::muat, Modifier.fillMaxSize())
                else -> LoadingState(Modifier.fillMaxSize())
            }
        }
    }

    when (dialog) {
        DialogMatch.BATALKAN -> AlasanDialog(
            judul = "Batalkan pertandingan?",
            penjelasan = "Pertandingan tetap terlihat dengan tanda Dibatalkan dan tidak bisa " +
                "diaktifkan lagi.",
            aksi = "Batalkan Pertandingan",
            onDismiss = { dialog = null },
            onAksi = { alasan ->
                dialog = null
                viewModel.batalkan(alasan)
            },
        )
        DialogMatch.HAPUS -> AlertDialog(
            onDismissRequest = { dialog = null },
            title = { Text("Hapus pertandingan?") },
            text = {
                Text("Pertandingan beserta roster dan skornya dihapus permanen.")
            },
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
private fun Isi(detail: MatchDetail, aksi: @Composable () -> Unit) {
    val match = detail.match
    Box(Modifier.fillMaxSize(), Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                judulMatch(match.lawan),
                style = MaterialTheme.typography.headlineSmall,
                textDecoration =
                    if (match.isDibatalkan) TextDecoration.LineThrough else null,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                JenisBadge(match.jenis)
                StatusMatchBadge(match.status)
            }
            if (match.skor != null) SkorAkhir(match.skor, match.hasil)
            Column {
                InfoRow("Tanggal", match.tanggal.formatLengkap())
                InfoRow("Jam", match.jam.formatJam())
                InfoRow("Lokasi", match.lokasi)
            }
            Judul("Skor per babak")
            if (match.skorBabak.isEmpty()) {
                Keterangan("Skor belum diisi")
            } else {
                TabelSkor(match)
            }
            Judul("Roster ${detail.roster.size}/$MAKS_ROSTER")
            if (detail.roster.isEmpty()) {
                Keterangan("Roster belum diatur")
            } else {
                Column {
                    detail.roster.forEach {
                        PemainRow(it.nama, it.fotoUrl, it.nomorPunggung, it.posisi)
                    }
                }
            }
            aksi()
        }
    }
}

@Composable
private fun Judul(teks: String) = Text(
    teks,
    style = MaterialTheme.typography.titleMedium,
    modifier = Modifier.padding(top = 8.dp).semantics { heading() },
)

@Composable
private fun Keterangan(teks: String) = Text(
    teks,
    style = MaterialTheme.typography.bodyMedium,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
)

@Composable
private fun Aksi(
    state: MatchDetailUiState,
    onUbah: () -> Unit,
    onRoster: () -> Unit,
    onSkor: () -> Unit,
    onStatistik: () -> Unit,
    onSaranStarter: () -> Unit,
    onDialog: (DialogMatch) -> Unit,
) {
    val enabled = !state.isProcessing
    val ukuran = Modifier.fillMaxWidth().heightIn(min = 48.dp)
    if (state.bisaInputStatistik) {
        Button(onStatistik, ukuran, enabled) { Text("Input Statistik") }
    }
    if (state.bisaSaranStarter) {
        OutlinedButton(onSaranStarter, ukuran, enabled) { Text("Saran Starting Five (AI)") }
    }
    if (state.bisaDiubah) {
        val sudahSelesai = state.detail?.match?.status == StatusMatch.SELESAI
        if (sudahSelesai) {
            OutlinedButton(onSkor, ukuran, enabled) { Text("Koreksi Skor") }
        } else {
            Button(onSkor, ukuran, enabled) { Text("Isi Skor") }
        }
        OutlinedButton(onRoster, ukuran, enabled) { Text("Atur Roster") }
        OutlinedButton(onUbah, ukuran, enabled) { Text("Ubah") }
    }
    if (state.bisaDibatalkan) {
        OutlinedButton({ onDialog(DialogMatch.BATALKAN) }, ukuran, enabled) {
            Text("Batalkan Pertandingan")
        }
    }
    if (state.bisaDihapus) {
        OutlinedButton(
            onClick = { onDialog(DialogMatch.HAPUS) },
            modifier = ukuran,
            enabled = enabled,
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = MaterialTheme.colorScheme.error
            ),
        ) { Text("Hapus") }
    } else {
        Keterangan("Pertandingan yang sudah punya statistik pemain tidak bisa dihapus")
    }
}
