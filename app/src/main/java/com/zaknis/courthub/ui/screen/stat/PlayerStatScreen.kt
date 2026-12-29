package com.zaknis.courthub.ui.screen.stat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zaknis.courthub.R
import com.zaknis.courthub.data.model.KategoriStat
import com.zaknis.courthub.data.model.RingkasanStat
import com.zaknis.courthub.data.model.StatPemain
import com.zaknis.courthub.data.model.assist
import com.zaknis.courthub.data.model.poin
import com.zaknis.courthub.data.model.rebound
import com.zaknis.courthub.data.repository.StatRepository
import com.zaknis.courthub.ui.component.BackTopBar
import com.zaknis.courthub.ui.component.ChipRow
import com.zaknis.courthub.ui.component.EmptyState
import com.zaknis.courthub.ui.component.ErrorBanner
import com.zaknis.courthub.ui.component.ErrorState
import com.zaknis.courthub.ui.component.KartuPutih
import com.zaknis.courthub.ui.component.KartuUtama
import com.zaknis.courthub.ui.component.LinkButton
import com.zaknis.courthub.ui.component.LoadingState
import com.zaknis.courthub.ui.component.SearchField
import com.zaknis.courthub.ui.component.SelectChip
import com.zaknis.courthub.ui.screen.match.PemainRow

private const val KOLOM_ANGKA = 3

/** @param isSaya statistik milik user yang login: tanpa aksi ubah dan hapus. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerStatScreen(
    isSaya: Boolean,
    onBack: () -> Unit,
    onEvaluasi: (userId: Int) -> Unit,
    onPesan: (String) -> Unit,
    viewModel: PlayerStatViewModel = viewModel(factory = PlayerStatViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.pesan) {
        state.pesan?.let {
            onPesan(it)
            viewModel.onPesanTampil()
        }
    }

    Scaffold(
        topBar = {
            BackTopBar(
                stringResource(
                    if (isSaya) R.string.umum_statistik_saya else R.string.statistik_pemain,
                ),
                onBack,
            )
        },
    ) { innerPadding ->
        val stat = state.stat
        val error = state.error
        val isi = Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .consumeWindowInsets(innerPadding)
            .imePadding()
        when {
            stat != null -> PullToRefreshBox(state.isRefreshing, viewModel::segarkan, isi) {
                IsiStat(stat, state, bisaUbah = state.isPengurus && !isSaya, onEvaluasi, viewModel)
            }
            error != null -> ErrorState(error, viewModel::muat, isi)
            else -> LoadingState(isi)
        }
    }

    state.ubah?.let { UbahStatDialog(it, state.stat?.pemain?.nama.orEmpty(), viewModel) }
}

@Composable
private fun IsiStat(
    stat: StatPemain,
    state: PlayerStatUiState,
    bisaUbah: Boolean,
    onEvaluasi: (userId: Int) -> Unit,
    viewModel: PlayerStatViewModel,
) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Column(
                Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                KartuUtama {
                    PemainRow(
                        nama = stat.pemain.nama,
                        fotoUrl = stat.pemain.fotoUrl,
                        nomorPunggung = stat.pemain.nomorPunggung,
                        posisi = stat.pemain.posisi,
                        keterangan = stringResource(
                            R.string.statistik_pertandingan,
                            stat.ringkasan.games,
                        ),
                    )
                }
                GridAngka(stat.ringkasan)
                OutlinedButton(
                    onClick = { onEvaluasi(stat.pemain.id) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Icon(painterResource(R.drawable.ic_sparkle), null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.umum_evaluasi_ai))
                }
                Judul(stringResource(R.string.statistik_tren_performa))
            }
        }
        item { Tren(state, viewModel) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    Modifier.padding(horizontal = 16.dp),
                ) { Judul(stringResource(R.string.statistik_riwayat_pertandingan)) }
                if (stat.gameLog.isNotEmpty()) {
                    SearchField(
                        state.q,
                        viewModel::cari,
                        stringResource(R.string.umum_cari_nama_lawan),
                    )
                }
            }
        }
        if (state.gameLog.isEmpty()) {
            item {
                EmptyState(
                    if (stat.gameLog.isEmpty()) {
                        stringResource(R.string.umum_belum_ada_statistik)
                    } else {
                        stringResource(R.string.statistik_lawan_tidak_ditemukan)
                    },
                    Modifier.fillMaxWidth(),
                )
            }
        }
        items(state.gameLog, key = { it.id }) { baris ->
            KartuPutih(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                BarisStatRow(
                    judul = stringResource(R.string.umum_vs, baris.lawan),
                    tanggal = baris.tanggal,
                    angka = with(baris.angka) { ringkasAngka(poin, rebound, assist) } +
                        stringResource(R.string.statistik_eff, baris.eff),
                    onClick = if (bisaUbah) ({ viewModel.mulaiUbah(baris) }) else null,
                )
            }
        }
    }
}

@Composable
private fun Judul(teks: String) = Text(
    teks,
    style = MaterialTheme.typography.titleMedium,
    modifier = Modifier.padding(top = 12.dp).semantics { heading() },
)

@Composable
private fun GridAngka(ringkasan: RingkasanStat) {
    // Urutan: rata-rata, EFF, lalu persentase.
    val urutan = KategoriStat.entries.sortedBy { it.isPersen }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        urutan.chunked(KOLOM_ANGKA).forEach { baris ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                baris.forEach { kategori ->
                    KartuAngka(kategori, ringkasan.nilai[kategori], Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun KartuAngka(kategori: KategoriStat, nilai: Double?, modifier: Modifier) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        modifier = modifier.semantics(mergeDescendants = true) {},
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(
                kategori.label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                nilai?.let { formatNilai(kategori, it) } ?: "–",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun Tren(state: PlayerStatUiState, viewModel: PlayerStatViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ChipRow {
            MetrikTren.entries.forEach {
                SelectChip(
                    stringResource(it.label),
                    it == state.metrik,
                ) { viewModel.pilihMetrik(it) }
            }
        }
        if (state.tren.isEmpty()) {
            EmptyState(
                stringResource(R.string.statistik_grafik_tampil_setelah_ada_statistik),
                Modifier.fillMaxWidth(),
            )
        } else {
            KartuPutih(Modifier.padding(horizontal = 16.dp)) {
                Box(Modifier.padding(start = 8.dp, top = 12.dp, end = 12.dp, bottom = 12.dp)) {
                    GrafikTren(state.tren, state.metrik)
                }
            }
        }
        ChipRow {
            SelectChip(
                stringResource(R.string.statistik_5_terakhir),
                state.jumlahTren != StatRepository.MAKS_TREN,
            ) {
                viewModel.pilihJumlahTren(pendek = true)
            }
            SelectChip(
                stringResource(R.string.statistik_10_terakhir),
                state.jumlahTren == StatRepository.MAKS_TREN,
            ) {
                viewModel.pilihJumlahTren(pendek = false)
            }
        }
    }
}

@Composable
private fun UbahStatDialog(ubah: UbahBaris, nama: String, viewModel: PlayerStatViewModel) {
    var showHapus by rememberSaveable { mutableStateOf(false) }
    if (showHapus) {
        HapusStatDialog(
            nama = nama,
            lawan = ubah.baris.lawan,
            onDismiss = { showHapus = false },
            onHapus = {
                showHapus = false
                viewModel.hapus()
            },
        )
        return
    }
    AlertDialog(
        onDismissRequest = viewModel::batalUbah,
        // Ketukan di luar dialog tidak boleh menghilangkan isian.
        properties = DialogProperties(dismissOnClickOutside = false),
        title = { Text(stringResource(R.string.statistik_ubah_statistik_vs, ubah.baris.lawan)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (ubah.error != null) ErrorBanner(ubah.error)
                StatFields(ubah.input, enabled = !ubah.isSaving, viewModel::onInputChange)
                LinkButton(
                    stringResource(R.string.statistik_hapus_statistik),
                    { showHapus = true },
                    enabled = !ubah.isSaving,
                )
            }
        },
        confirmButton = {
            LinkButton(
                stringResource(
                    if (ubah.isSaving) R.string.statistik_menyimpan else R.string.umum_simpan,
                ),
                onClick = viewModel::simpan,
                enabled = !ubah.isSaving && ubah.input.errors.isEmpty(),
            )
        },
        dismissButton = {
            LinkButton(
                stringResource(R.string.umum_batal),
                onClick = viewModel::batalUbah,
                enabled = !ubah.isSaving,
            )
        },
    )
}
