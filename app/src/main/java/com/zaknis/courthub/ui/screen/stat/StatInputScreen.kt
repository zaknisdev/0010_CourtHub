package com.zaknis.courthub.ui.screen.stat

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.error
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zaknis.courthub.R
import com.zaknis.courthub.data.model.assist
import com.zaknis.courthub.data.model.poin
import com.zaknis.courthub.data.model.rebound
import com.zaknis.courthub.ui.component.BackTopBar
import com.zaknis.courthub.ui.component.EmptyState
import com.zaknis.courthub.ui.component.ErrorState
import com.zaknis.courthub.ui.component.LinkButton
import com.zaknis.courthub.ui.component.LoadingButton
import com.zaknis.courthub.ui.component.LoadingState
import com.zaknis.courthub.ui.screen.match.PemainRow
import com.zaknis.courthub.ui.screen.match.judulMatch
import com.zaknis.courthub.ui.theme.GreenBar
import com.zaknis.courthub.ui.theme.GreenBarLight
import com.zaknis.courthub.ui.theme.GreenDeep
import com.zaknis.courthub.ui.theme.GreenPale
import com.zaknis.courthub.ui.theme.YellowDeep
import com.zaknis.courthub.ui.theme.YellowPale

@Composable
fun StatInputScreen(
    onBack: () -> Unit,
    onPesan: (String) -> Unit,
    viewModel: StatInputViewModel = viewModel(factory = StatInputViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showKeluar by rememberSaveable { mutableStateOf(false) }
    var idDihapus by rememberSaveable { mutableStateOf<Int?>(null) }

    LaunchedEffect(state.pesan) {
        state.pesan?.let {
            onPesan(it)
            viewModel.onPesanTampil()
        }
    }

    fun kembali() {
        when {
            // Kalau keluar saat menyimpan, tidak jelas apakah datanya tersimpan.
            state.isProcessing -> Unit
            state.adaPerubahan -> showKeluar = true
            else -> onBack()
        }
    }
    BackHandler(enabled = state.isProcessing || state.adaPerubahan, onBack = ::kembali)

    val isian = state.isian
    Scaffold(
        topBar = { BackTopBar("Input Statistik", onBack = ::kembali) },
        bottomBar = {
            if (!isian.isNullOrEmpty()) {
                Box(
                    Modifier
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 12.dp)
                ) {
                    LoadingButton(
                        text = "Simpan Semua",
                        isLoading = state.isProcessing,
                        onClick = viewModel::simpan,
                        enabled = state.bisaDisimpan,
                    )
                }
            }
        },
    ) { innerPadding ->
        val isi = Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .consumeWindowInsets(innerPadding)
            .imePadding()
        val error = state.error
        when {
            error != null -> ErrorState(error, viewModel::muat, isi)
            isian == null -> LoadingState(isi)
            isian.isEmpty() -> EmptyState("Roster pertandingan ini masih kosong", isi)
            else -> Column(isi) {
                Header(state)
                DaftarIsian(isian, state, viewModel::ubah, onHapus = { idDihapus = it })
            }
        }
    }

    state.peringatan?.let {
        AlertDialog(
            onDismissRequest = viewModel::onPeringatanDitutup,
            title = { Text("Statistik tersimpan, periksa lagi") },
            text = { Text(it) },
            confirmButton = { LinkButton("Mengerti", onClick = viewModel::onPeringatanDitutup) },
        )
    }
    isian?.find { it.pemain.id == idDihapus }?.let { dihapus ->
        HapusStatDialog(
            nama = dihapus.pemain.nama,
            lawan = state.lawan,
            onDismiss = { idDihapus = null },
            onHapus = {
                idDihapus = null
                viewModel.hapus(dihapus)
            },
        )
    }
    if (showKeluar) {
        AlertDialog(
            onDismissRequest = { showKeluar = false },
            title = { Text("Keluar tanpa menyimpan?") },
            text = { Text("Statistik yang belum disimpan akan hilang.") },
            confirmButton = {
                LinkButton("Keluar", onClick = {
                    showKeluar = false
                    onBack()
                })
            },
            dismissButton = { LinkButton("Lanjut mengisi", onClick = { showKeluar = false }) },
        )
    }
}

/** Selalu terlihat di atas daftar supaya selisih poinnya terpantau saat mengetik. */
@Composable
private fun Header(state: StatInputUiState) {
    val selisih = state.totalPoin - state.skorTim
    val (pucat, gelap) =
        if (selisih == 0) GreenPale to GreenDeep else YellowPale to YellowDeep
    val dark = isSystemInDarkTheme()
    Column(
        Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            judulMatch(state.lawan),
            style = MaterialTheme.typography.titleLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Surface(
            color = if (dark) gelap else pucat,
            contentColor = if (dark) pucat else gelap,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(12.dp)) {
                Text(
                    "Total poin pemain: ${state.totalPoin} / Skor tim: ${state.skorTim}",
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    when {
                        selisih == 0 -> "Sudah sesuai"
                        selisih < 0 -> "Kurang ${-selisih} poin"
                        else -> "Lebih $selisih poin"
                    },
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun DaftarIsian(
    isian: List<IsianPemain>,
    state: StatInputUiState,
    onUbah: (userId: Int, InputStat) -> Unit,
    onHapus: (userId: Int) -> Unit,
) {
    var terbuka by rememberSaveable { mutableStateOf(emptyList<Int>()) }
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(isian, key = { it.pemain.id }) { item ->
            val id = item.pemain.id
            KartuPemain(
                item = item,
                isTerbuka = id in terbuka,
                enabled = !state.isProcessing,
                onBukaTutup = { terbuka = if (id in terbuka) terbuka - id else terbuka + id },
                onUbah = { onUbah(id, it) },
                onHapus = { onHapus(id) },
            )
        }
    }
}

@Composable
private fun KartuPemain(
    item: IsianPemain,
    isTerbuka: Boolean,
    enabled: Boolean,
    onBukaTutup: () -> Unit,
    onUbah: (InputStat) -> Unit,
    onHapus: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        val angka = item.input.angka
        PemainRow(
            nama = item.pemain.nama,
            fotoUrl = item.pemain.fotoUrl,
            nomorPunggung = item.pemain.nomorPunggung,
            posisi = item.pemain.posisi,
            keterangan = when {
                item.input.errors.isNotEmpty() -> "Ada isian yang salah"
                item.isTerisi -> ringkasAngka(angka.poin, angka.rebound, angka.assist)
                else -> "Belum diisi"
            },
            modifier = Modifier
                .clickable(
                    onClickLabel = if (isTerbuka) "Tutup" else "Buka",
                    role = Role.Button,
                    onClick = onBukaTutup,
                )
                .padding(horizontal = 16.dp, vertical = 4.dp),
        ) {
            if (item.isTerisi && item.input.errors.isEmpty()) {
                Icon(
                    painterResource(R.drawable.ic_check_circle),
                    contentDescription = "Terisi",
                    tint = if (isSystemInDarkTheme()) GreenBarLight else GreenBar,
                )
            }
            Icon(
                painterResource(R.drawable.ic_arrow_drop_down),
                contentDescription = null,
                modifier = Modifier.rotate(if (isTerbuka) 180f else 0f),
            )
        }
        if (isTerbuka) {
            Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp)) {
                StatFields(item.input, enabled, onUbah)
                if (item.isTersimpan) {
                    LinkButton("Hapus statistik", onHapus, enabled = enabled)
                } else if (item.isTerisi) {
                    LinkButton("Kosongkan", { onUbah(InputStat()) }, enabled = enabled)
                }
            }
        }
    }
}
