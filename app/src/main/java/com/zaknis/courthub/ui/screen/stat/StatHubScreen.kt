package com.zaknis.courthub.ui.screen.stat

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zaknis.courthub.R
import com.zaknis.courthub.data.model.JenisMatch
import com.zaknis.courthub.data.model.KategoriStat
import com.zaknis.courthub.data.model.PeringkatPemain
import com.zaknis.courthub.data.remote.dto.POSISI_BASKET
import com.zaknis.courthub.ui.component.AvatarImage
import com.zaknis.courthub.ui.component.BackTopBar
import com.zaknis.courthub.ui.component.ChipRow
import com.zaknis.courthub.ui.component.EmptyState
import com.zaknis.courthub.ui.component.MuatSaatDekatBawah
import com.zaknis.courthub.ui.component.PilihanChip
import com.zaknis.courthub.ui.component.SearchField
import com.zaknis.courthub.ui.component.SelectChip
import com.zaknis.courthub.ui.component.isiDaftar
import com.zaknis.courthub.ui.screen.match.PemainRow
import com.zaknis.courthub.ui.theme.MedaliEmas
import com.zaknis.courthub.ui.theme.MedaliPerak
import com.zaknis.courthub.ui.theme.MedaliPerunggu
import com.zaknis.courthub.ui.theme.Neutral950
import com.zaknis.courthub.util.DaftarState
import com.zaknis.courthub.util.Pemuatan
import com.zaknis.courthub.util.formatAngka

/** Pengurus melihat tiga tab, Anggota hanya leaderboard (REQ-STA-7). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatHubScreen(
    onBack: () -> Unit,
    onPemain: (id: Int) -> Unit,
    onPesan: (String) -> Unit,
    viewModel: StatHubViewModel = viewModel(factory = StatHubViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LifecycleEventEffect(Lifecycle.Event.ON_START) { viewModel.onTampil() }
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
                    if (state.isPengurus) {
                        R.string.umum_statistik
                    } else {
                        R.string.umum_leaderboard_tim
                    },
                ),
                onBack,
            )
        },
    ) { innerPadding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
        ) {
            if (state.isPengurus) {
                PrimaryTabRow(state.tab.ordinal) {
                    TabStat.entries.forEach { tab ->
                        Tab(
                            selected = tab == state.tab,
                            onClick = { viewModel.pilihTab(tab) },
                            text = { Text(stringResource(tab.label)) },
                            unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            when (state.tab) {
                TabStat.LEADERBOARD -> LeaderboardTab(state, viewModel, onPemain)
                TabStat.PEMAIN -> PemainTab(state, viewModel, onPemain)
                TabStat.CARI -> CariTab(state, viewModel, onPemain)
            }
        }
    }
}

@Composable
private fun LeaderboardTab(
    state: StatHubUiState,
    viewModel: StatHubViewModel,
    onPemain: (id: Int) -> Unit,
) {
    Column(Modifier.padding(top = 8.dp)) {
        ChipRow {
            KategoriStat.entries.forEach {
                SelectChip(it.label, it == state.kategori) { viewModel.pilihKategori(it) }
            }
        }
        ChipRow {
            PilihanChip(
                label = state.jenis?.label
                    ?: stringResource(R.string.umum_semua_jenis_pertandingan),
                labelSemua = stringResource(R.string.umum_semua_jenis_pertandingan),
                pilihan = JenisMatch.entries,
                selected = state.jenis,
                teks = JenisMatch::label,
                onSelect = viewModel::pilihJenis,
            )
        }
    }
    val peringkat by viewModel.peringkat.collectAsStateWithLifecycle()
    DaftarTab(
        state = peringkat,
        pesanKosong = if (state.kategori.isPersen) {
            stringResource(R.string.statistik_belum_ada_pemain_dengan_percobaan)
        } else {
            stringResource(R.string.statistik_belum_ada_statistik_untuk_kategori)
        },
        kunci = { it.pemain.id },
        viewModel = viewModel,
    ) { item ->
        PeringkatRow(
            item = item,
            kategori = state.kategori,
            isSaya = item.pemain.id == state.user?.id,
            onClick = if (state.bisaDibuka(item.pemain)) {
                { onPemain(item.pemain.id) }
            } else {
                null
            },
        )
    }
}

@Composable
private fun PemainTab(
    state: StatHubUiState,
    viewModel: StatHubViewModel,
    onPemain: (id: Int) -> Unit,
) {
    Column(Modifier.padding(top = 12.dp)) {
        SearchField(
            state.qPemain,
            viewModel::cariPemain,
            stringResource(R.string.umum_cari_nama_pemain),
        )
        ChipRow {
            POSISI_BASKET.keys.forEach { posisi ->
                SelectChip(posisi, state.posisi == posisi) { viewModel.pilihPosisi(posisi) }
            }
        }
    }
    val pemain by viewModel.pemain.collectAsStateWithLifecycle()
    DaftarTab(
        state = pemain,
        pesanKosong = stringResource(R.string.statistik_pemain_tidak_ditemukan),
        kunci = { it.pemain.id },
        viewModel = viewModel,
    ) { item ->
        PemainRow(
            nama = item.pemain.nama,
            fotoUrl = item.pemain.fotoUrl,
            nomorPunggung = item.pemain.nomorPunggung,
            posisi = item.pemain.posisi,
            keterangan = stringResource(
                R.string.statistik_pertandingan_ppg_rpg_apg,
                item.games,
                formatAngka(item.ppg),
                formatAngka(item.rpg),
                formatAngka(item.apg),
            ),
            modifier = Modifier
                .clickable { onPemain(item.pemain.id) }
                .padding(horizontal = 16.dp),
        )
    }
}

@Composable
private fun CariTab(
    state: StatHubUiState,
    viewModel: StatHubViewModel,
    onPemain: (id: Int) -> Unit,
) {
    Column(Modifier.padding(vertical = 12.dp)) {
        SearchField(
            state.qCari,
            viewModel::cari,
            stringResource(R.string.statistik_cari_nama_pemain_atau_lawan),
        )
    }
    if (state.qCari.isBlank()) {
        EmptyState(
            stringResource(R.string.statistik_ketik_nama_pemain_atau_nama),
            Modifier.fillMaxSize(),
        )
        return
    }
    val hasilCari by viewModel.hasilCari.collectAsStateWithLifecycle()
    DaftarTab(
        state = hasilCari,
        pesanKosong = stringResource(R.string.statistik_tidak_ditemukan),
        kunci = { it.statId },
        viewModel = viewModel,
    ) { hasil ->
        BarisStatRow(
            judul = stringResource(R.string.umum_vs_2, hasil.nama, hasil.lawan),
            tanggal = hasil.tanggal,
            angka = ringkasAngka(
                hasil.poin,
                hasil.rebound,
                hasil.assist,
            ) + stringResource(R.string.statistik_eff, hasil.eff),
            onClick = { onPemain(hasil.pemainId) },
        )
    }
}

/** Daftar satu tab: tarik untuk memperbarui, halaman berikutnya dimuat saat menggulir. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> DaftarTab(
    state: DaftarState<T>,
    pesanKosong: String,
    kunci: (T) -> Any,
    viewModel: StatHubViewModel,
    isi: @Composable (T) -> Unit,
) {
    val listState = rememberLazyListState()
    MuatSaatDekatBawah(
        listState = listState,
        pemuatan = state.pemuatan,
        isGagal = state.errorBerikutnya != null,
        onMuat = viewModel::muatBerikutnya,
    )
    PullToRefreshBox(
        isRefreshing = state.pemuatan == Pemuatan.SEGARKAN,
        onRefresh = viewModel::segarkan,
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(bottom = 24.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            isiDaftar(
                state = state,
                kunci = kunci,
                pesanKosong = pesanKosong,
                onCobaLagi = viewModel::cobaLagi,
                onMuatBerikutnya = viewModel::muatBerikutnya,
            ) { item ->
                isi(item)
                HorizontalDivider()
            }
        }
    }
}

@Composable
private fun PeringkatRow(
    item: PeringkatPemain,
    kategori: KategoriStat,
    isSaya: Boolean,
    onClick: (() -> Unit)?,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (onClick == null) Modifier else Modifier.clickable(onClick = onClick))
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Peringkat(item.rank)
        AvatarImage(item.pemain.nama, item.pemain.fotoUrl, size = 40.dp)
        Column(Modifier.weight(1f)) {
            Text(
                if (isSaya) {
                    stringResource(R.string.statistik_saya, item.pemain.nama)
                } else {
                    item.pemain.nama
                },
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                stringResource(R.string.statistik_pertandingan, item.games),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            formatNilai(kategori, item.nilai),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
    }
}

/** Medali untuk peringkat 1–3. */
@Composable
private fun Peringkat(rank: Int) {
    val medali = when (rank) {
        1 -> MedaliEmas
        2 -> MedaliPerak
        3 -> MedaliPerunggu
        else -> Color.Transparent
    }
    val keterangan = stringResource(R.string.statistik_peringkat)
    Box(
        Modifier
            .size(32.dp)
            .background(medali, CircleShape)
            .semantics { contentDescription = keterangan },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            rank.toString(),
            style = MaterialTheme.typography.titleSmall,
            color = if (rank <= 3) Neutral950 else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
