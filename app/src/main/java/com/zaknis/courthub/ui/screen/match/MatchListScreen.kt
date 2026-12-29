package com.zaknis.courthub.ui.screen.match

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zaknis.courthub.R
import com.zaknis.courthub.data.model.HasilMatch
import com.zaknis.courthub.data.model.JenisMatch
import com.zaknis.courthub.data.model.Match
import com.zaknis.courthub.data.model.Rekor
import com.zaknis.courthub.data.model.StatusMatch
import com.zaknis.courthub.ui.component.BackTopBar
import com.zaknis.courthub.ui.component.ChipRow
import com.zaknis.courthub.ui.component.LinkButton
import com.zaknis.courthub.ui.component.MuatSaatDekatBawah
import com.zaknis.courthub.ui.component.PilihanChip
import com.zaknis.courthub.ui.component.SearchField
import com.zaknis.courthub.ui.component.TambahFab
import com.zaknis.courthub.ui.component.isiDaftar
import com.zaknis.courthub.util.DaftarState
import com.zaknis.courthub.util.Pemuatan
import com.zaknis.courthub.util.formatJam
import com.zaknis.courthub.util.formatLengkap
import com.zaknis.courthub.util.formatPersen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatchListScreen(
    onBack: () -> Unit,
    onDetail: (id: Int) -> Unit,
    onTambah: () -> Unit,
    onPesan: (String) -> Unit,
    viewModel: MatchListViewModel = viewModel(factory = MatchListViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val pertandingan by viewModel.pertandingan.collectAsStateWithLifecycle()

    LifecycleEventEffect(Lifecycle.Event.ON_START) { viewModel.onTampil() }
    LaunchedEffect(state.pesan) {
        state.pesan?.let {
            onPesan(it)
            viewModel.onPesanTampil()
        }
    }

    Scaffold(
        topBar = { BackTopBar(stringResource(R.string.umum_pertandingan), onBack) },
        floatingActionButton = {
            if (state.isPengurus) TambahFab(
                stringResource(R.string.pertandingan_tambah_pertandingan),
                onTambah,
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
            FilterBar(state.filter, viewModel)
            PullToRefreshBox(
                isRefreshing = pertandingan.pemuatan == Pemuatan.SEGARKAN,
                onRefresh = viewModel::segarkan,
                modifier = Modifier.fillMaxSize(),
            ) { MatchList(state, pertandingan, onDetail, viewModel) }
        }
    }
}

@Composable
private fun FilterBar(filter: MatchFilter, viewModel: MatchListViewModel) {
    SearchField(filter.q, viewModel::cari, stringResource(R.string.umum_cari_nama_lawan))
    ChipRow {
        PilihanChip(
            label = filter.jenis?.label ?: stringResource(R.string.pertandingan_jenis),
            labelSemua = stringResource(R.string.umum_semua_jenis),
            pilihan = JenisMatch.entries,
            selected = filter.jenis,
            teks = JenisMatch::label,
            onSelect = viewModel::pilihJenis,
        )
        PilihanChip(
            label = filter.status?.label ?: stringResource(R.string.umum_status),
            labelSemua = stringResource(R.string.pertandingan_semua_status),
            pilihan = StatusMatch.entries,
            selected = filter.status,
            teks = StatusMatch::label,
            onSelect = viewModel::pilihStatus,
        )
        PilihanChip(
            label = filter.hasil?.label ?: stringResource(R.string.pertandingan_hasil),
            labelSemua = stringResource(R.string.pertandingan_semua_hasil),
            pilihan = HasilMatch.entries,
            selected = filter.hasil,
            teks = HasilMatch::label,
            onSelect = viewModel::pilihHasil,
        )
        if (filter.isAktif) LinkButton(
            stringResource(R.string.umum_reset_filter),
            onClick = viewModel::resetFilter,
        )
    }
}

@Composable
private fun MatchList(
    state: MatchListUiState,
    pertandingan: DaftarState<Match>,
    onDetail: (id: Int) -> Unit,
    viewModel: MatchListViewModel,
) {
    val listState = rememberLazyListState()
    MuatSaatDekatBawah(
        listState = listState,
        pemuatan = pertandingan.pemuatan,
        isGagal = pertandingan.errorBerikutnya != null,
        onMuat = viewModel::muatBerikutnya,
    )
    val pesanKosong = stringResource(
        if (state.filter.isAktif) R.string.pertandingan_tidak_ada_pertandingan_yang_cocok
        else R.string.pertandingan_belum_ada_pertandingan
    )
    LazyColumn(
        state = listState,
        // Ruang bawah supaya kartu terakhir tidak tertutup FAB.
        contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item(key = "rekor") { RekorCard(state.rekor, state.filter.jenis) }
        isiDaftar(
            state = pertandingan,
            kunci = { it.id },
            pesanKosong = pesanKosong,
            onCobaLagi = viewModel::cobaLagi,
            onMuatBerikutnya = viewModel::muatBerikutnya,
        ) { MatchCard(it, onClick = { onDetail(it.id) }) }
    }
}

@Composable
private fun RekorCard(rekor: Rekor?, jenis: JenisMatch?) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    if (rekor == null) {
                        stringResource(R.string.pertandingan_rekor_2)
                    } else {
                        stringResource(R.string.pertandingan_rekor, rekor.menang, rekor.kalah)
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    jenis?.label ?: stringResource(R.string.umum_semua_jenis_pertandingan),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            rekor?.persentaseMenang?.let {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        formatPersen(it),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        stringResource(R.string.pertandingan_menang),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
}

@Composable
private fun MatchCard(match: Match, onClick: () -> Unit) {
    val coretan = if (match.isDibatalkan) TextDecoration.LineThrough else null
    val abuAbu = MaterialTheme.colorScheme.onSurfaceVariant
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                judulMatch(match.lawan),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (match.isDibatalkan) abuAbu else Color.Unspecified,
                textDecoration = coretan,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                "${match.tanggal.formatLengkap()} · ${match.jam.formatJam()}",
                style = MaterialTheme.typography.bodyMedium,
                color = abuAbu,
                textDecoration = coretan,
            )
            Text(
                match.lokasi,
                style = MaterialTheme.typography.bodyMedium,
                color = abuAbu,
                textDecoration = coretan,
            )
            if (match.status == StatusMatch.SELESAI && match.skor != null) {
                SkorAkhir(match.skor, match.hasil)
            }
            Row(Modifier.padding(top = 4.dp), Arrangement.spacedBy(8.dp)) {
                JenisBadge(match.jenis)
                StatusMatchBadge(match.status)
            }
        }
    }
}
