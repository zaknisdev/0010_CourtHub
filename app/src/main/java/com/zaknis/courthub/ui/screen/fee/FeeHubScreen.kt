package com.zaknis.courthub.ui.screen.fee

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zaknis.courthub.R
import com.zaknis.courthub.data.model.Penunggak
import com.zaknis.courthub.data.model.RekapKas
import com.zaknis.courthub.data.model.StatusBayar
import com.zaknis.courthub.data.model.Tagihan
import com.zaknis.courthub.ui.component.AvatarImage
import com.zaknis.courthub.ui.component.BackTopBar
import com.zaknis.courthub.ui.component.ChipRow
import com.zaknis.courthub.ui.component.EmptyState
import com.zaknis.courthub.ui.component.ErrorState
import com.zaknis.courthub.ui.component.LinkButton
import com.zaknis.courthub.ui.component.LoadingButton
import com.zaknis.courthub.ui.component.LoadingState
import com.zaknis.courthub.ui.component.MuatSaatDekatBawah
import com.zaknis.courthub.ui.component.PersentaseLingkaran
import com.zaknis.courthub.ui.component.SearchField
import com.zaknis.courthub.ui.component.TambahFab
import com.zaknis.courthub.ui.component.isiDaftar
import com.zaknis.courthub.ui.component.warnaChip
import com.zaknis.courthub.ui.screen.schedule.RentangTanggalDialog
import com.zaknis.courthub.util.Pemuatan
import com.zaknis.courthub.util.formatRentang
import com.zaknis.courthub.util.formatRupiah
import com.zaknis.courthub.util.formatTanggal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeeHubScreen(
    onBack: () -> Unit,
    onDetail: (id: Int) -> Unit,
    onBuat: () -> Unit,
    onIuranSaya: () -> Unit,
    onPesan: (String) -> Unit,
    viewModel: FeeHubViewModel = viewModel(factory = FeeHubViewModel.Factory),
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
                stringResource(R.string.umum_iuran),
                onBack,
            ) { LinkButton(stringResource(R.string.umum_iuran_saya), onIuranSaya) }
        },
        floatingActionButton = {
            if (state.tab == TabIuran.TAGIHAN) TambahFab(
                stringResource(R.string.iuran_buat_tagihan),
                onBuat,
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
            PrimaryTabRow(state.tab.ordinal) {
                TabIuran.entries.forEach { tab ->
                    Tab(
                        selected = tab == state.tab,
                        onClick = { viewModel.pilihTab(tab) },
                        text = { Text(stringResource(tab.label)) },
                        unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            when (state.tab) {
                TabIuran.TAGIHAN -> TagihanTab(state.q, viewModel, onDetail)
                TabIuran.REKAP -> RekapTab(state, viewModel)
            }
        }
    }
}

// --- Tab Tagihan ---

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TagihanTab(q: String, viewModel: FeeHubViewModel, onDetail: (id: Int) -> Unit) {
    val tagihan by viewModel.tagihan.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    MuatSaatDekatBawah(
        listState = listState,
        pemuatan = tagihan.pemuatan,
        isGagal = tagihan.errorBerikutnya != null,
        onMuat = viewModel::muatBerikutnya,
    )

    Column(Modifier.padding(vertical = 12.dp)) {
        SearchField(q, viewModel::cari, stringResource(R.string.iuran_cari_periode))
    }
    PullToRefreshBox(
        isRefreshing = tagihan.pemuatan == Pemuatan.SEGARKAN,
        onRefresh = viewModel::segarkan,
        modifier = Modifier.fillMaxSize(),
    ) {
        val pesanKosong = stringResource(
            if (q.isBlank()) R.string.iuran_belum_ada_tagihan_iuran
            else R.string.iuran_tidak_ada_tagihan_dengan_periode
        )
        LazyColumn(
            state = listState,
            // Ruang bawah supaya kartu terakhir tidak tertutup FAB.
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            isiDaftar(
                state = tagihan,
                kunci = { it.id },
                pesanKosong = pesanKosong,
                onCobaLagi = viewModel::cobaLagi,
                onMuatBerikutnya = viewModel::muatBerikutnya,
            ) { TagihanCard(it, onClick = { onDetail(it.id) }) }
        }
    }
}

@Composable
private fun TagihanCard(tagihan: Tagihan, onClick: () -> Unit) {
    val ringkasan = tagihan.ringkasan
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    tagihan.periode,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    formatRupiah(tagihan.nominal),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            Text(
                stringResource(R.string.umum_jatuh_tempo, tagihan.jatuhTempo.formatTanggal()),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            ProgresBar(ringkasan.lunas.toLong(), ringkasan.jumlahTagihan.toLong())
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.iuran_lunas, ringkasan.lunas, ringkasan.jumlahTagihan),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                if (ringkasan.menunggu > 0) {
                    WarnaBadge(
                        stringResource(R.string.umum_menunggu_verifikasi, ringkasan.menunggu),
                        StatusBayar.MENUNGGU_VERIFIKASI,
                    )
                }
            }
        }
    }
}

// --- Tab Rekap Kas ---

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RekapTab(state: FeeHubUiState, viewModel: FeeHubViewModel) {
    var showRentang by rememberSaveable { mutableStateOf(false) }
    var showPengingat by rememberSaveable { mutableStateOf(false) }
    val adaRentang = state.dari != null && state.sampai != null

    Column(Modifier.padding(top = 8.dp)) {
        ChipRow {
            FilterChip(
                selected = adaRentang,
                onClick = { showRentang = true },
                label = {
                    Text(
                        if (state.dari != null && state.sampai != null) {
                            formatRentang(state.dari, state.sampai)
                        } else {
                            stringResource(R.string.iuran_semua_tanggal)
                        }
                    )
                },
                leadingIcon = {
                    Icon(painterResource(R.drawable.ic_event), null, Modifier.size(18.dp))
                },
                shape = CircleShape,
                colors = warnaChip(),
            )
            if (adaRentang) {
                LinkButton(
                    stringResource(R.string.iuran_semua_tanggal),
                    onClick = { viewModel.pilihRentang(null, null) },
                )
            }
        }
    }
    PullToRefreshBox(
        isRefreshing = state.pemuatanRekap == Pemuatan.SEGARKAN,
        onRefresh = viewModel::segarkan,
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            val rekap = state.rekap
            when {
                state.errorRekap != null -> item {
                    ErrorState(state.errorRekap, viewModel::cobaLagi, Modifier.fillParentMaxSize())
                }
                rekap == null -> item { LoadingState(Modifier.fillParentMaxSize()) }
                else -> isiRekap(
                    rekap = rekap,
                    isMengirimPengingat = state.isMengirimPengingat,
                    onPengingat = { showPengingat = true },
                )
            }
        }
    }

    if (showRentang) {
        RentangTanggalDialog(
            dari = state.dari,
            sampai = state.sampai,
            onDismiss = { showRentang = false },
            onPilih = { dari, sampai ->
                showRentang = false
                viewModel.pilihRentang(dari, sampai)
            },
        )
    }
    if (showPengingat) {
        AlertDialog(
            onDismissRequest = { showPengingat = false },
            title = { Text(stringResource(R.string.iuran_kirim_pengingat_sekarang_tanya)) },
            text = {
                Text(
                    stringResource(R.string.iuran_notifikasi_dikirim_ke_anggota_yang)
                )
            },
            confirmButton = {
                LinkButton(stringResource(R.string.umum_kirim), onClick = {
                    showPengingat = false
                    viewModel.kirimPengingat()
                })
            },
            dismissButton = {
                LinkButton(stringResource(R.string.umum_batal), onClick = { showPengingat = false })
            },
        )
    }
}

private fun LazyListScope.isiRekap(
    rekap: RekapKas,
    isMengirimPengingat: Boolean,
    onPengingat: () -> Unit,
) {
    item { TotalCard(rekap) }
    item {
        LoadingButton(
            stringResource(R.string.iuran_kirim_pengingat_sekarang),
            isLoading = isMengirimPengingat,
            onClick = onPengingat,
        )
    }

    item { JudulBagian(stringResource(R.string.iuran_per_periode)) }
    if (rekap.perPeriode.isEmpty()) {
        item {
            EmptyState(
                stringResource(R.string.iuran_belum_ada_tagihan_pada_rentang),
                Modifier.fillMaxWidth(),
            )
        }
    }
    items(rekap.perPeriode) { PeriodeRow(it) }

    item { JudulBagian(stringResource(R.string.iuran_penunggak, rekap.penunggak.size)) }
    if (rekap.penunggak.isEmpty()) {
        item {
            EmptyState(
                stringResource(R.string.iuran_tidak_ada_iuran_yang_lewat),
                Modifier.fillMaxWidth(),
            )
        }
    }
    items(rekap.penunggak, key = { it.anggota.id }) {
        PenunggakRow(it)
        HorizontalDivider(Modifier.padding(top = 12.dp))
    }
}

@Composable
private fun JudulBagian(teks: String) = Text(
    teks,
    style = MaterialTheme.typography.titleMedium,
    modifier = Modifier.padding(top = 8.dp).semantics { heading() },
)

@Composable
private fun TotalCard(rekap: RekapKas) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PersentaseLingkaran(rekap.persentaseTerbayar, hijauProgres())
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.iuran_terbayar),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        formatRupiah(rekap.totalTerbayar),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Column {
                BarisNominal(
                    stringResource(R.string.iuran_total_tagihan),
                    formatRupiah(rekap.totalTagihan),
                )
                BarisNominal(
                    stringResource(R.string.iuran_tunggakan_lewat_jatuh_tempo),
                    formatRupiah(rekap.totalTunggakan),
                )
            }
            if (rekap.menungguVerifikasi > 0) {
                WarnaBadge(
                    stringResource(R.string.umum_menunggu_verifikasi, rekap.menungguVerifikasi),
                    StatusBayar.MENUNGGU_VERIFIKASI,
                )
            }
        }
    }
}

@Composable
private fun PeriodeRow(item: Tagihan) {
    val ringkasan = item.ringkasan
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(item.periode, style = MaterialTheme.typography.titleSmall)
        ProgresBar(ringkasan.totalTerbayar, ringkasan.totalTagihan)
        Text(
            stringResource(R.string.iuran_dari, formatRupiah(ringkasan.totalTerbayar)) +
                formatRupiah(ringkasan.totalTagihan),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PenunggakRow(item: Penunggak) {
    Row(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AvatarImage(item.anggota.nama, item.anggota.fotoUrl, size = 40.dp)
        Column(Modifier.weight(1f)) {
            Text(item.anggota.nama, style = MaterialTheme.typography.titleSmall)
            Text(
                item.periode.joinToString(", "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                formatRupiah(item.total),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.error,
            )
            Text(
                stringResource(R.string.iuran_tagihan, item.jumlah),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
