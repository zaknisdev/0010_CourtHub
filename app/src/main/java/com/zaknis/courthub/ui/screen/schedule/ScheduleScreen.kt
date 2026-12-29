package com.zaknis.courthub.ui.screen.schedule

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zaknis.courthub.R
import com.zaknis.courthub.data.remote.dto.ScheduleStatus
import com.zaknis.courthub.ui.component.BackTopBar
import com.zaknis.courthub.ui.component.ChipRow
import com.zaknis.courthub.ui.component.EmptyState
import com.zaknis.courthub.ui.component.ErrorState
import com.zaknis.courthub.ui.component.LinkButton
import com.zaknis.courthub.ui.component.LoadingState
import com.zaknis.courthub.ui.component.MuatSaatDekatBawah
import com.zaknis.courthub.ui.component.SearchField
import com.zaknis.courthub.ui.component.SelectChip
import com.zaknis.courthub.ui.component.TambahFab
import com.zaknis.courthub.ui.component.warnaChip
import com.zaknis.courthub.util.Pemuatan
import com.zaknis.courthub.util.formatRentang


// Ruang bawah supaya kartu terakhir tidak tertutup FAB.
private val JARAK_ISI = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 96.dp)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleScreen(
    onBack: () -> Unit,
    onDetail: (id: Int) -> Unit,
    onTambah: () -> Unit,
    onPesan: (String) -> Unit,
    viewModel: ScheduleViewModel = viewModel(factory = ScheduleViewModel.Factory),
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
                stringResource(R.string.umum_jadwal),
                onBack,
            ) { ModeToggle(state.mode, viewModel::pilihMode) }
        },
        floatingActionButton = {
            if (state.isPengurus) TambahFab(stringResource(R.string.jadwal_tambah_jadwal), onTambah)
        },
    ) { innerPadding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
        ) {
            val isDaftar = state.mode == ScheduleMode.DAFTAR
            if (isDaftar) FilterBar(state.filter, viewModel)
            val pemuatan = if (isDaftar) state.pemuatan else state.kalender.pemuatan
            PullToRefreshBox(
                isRefreshing = pemuatan == Pemuatan.SEGARKAN,
                onRefresh = viewModel::segarkan,
                modifier = Modifier.fillMaxSize(),
            ) {
                if (isDaftar) {
                    ScheduleList(state, onDetail, viewModel)
                } else {
                    ScheduleCalendar(state.kalender, onDetail, viewModel)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ModeToggle(selected: ScheduleMode, onSelect: (ScheduleMode) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.padding(end = 12.dp)) {
        ScheduleMode.entries.forEach { mode ->
            SegmentedButton(
                selected = mode == selected,
                onClick = { onSelect(mode) },
                shape = SegmentedButtonDefaults.itemShape(mode.ordinal, ScheduleMode.entries.size),
                icon = {},
                label = { Text(stringResource(mode.label), maxLines = 1) },
            )
        }
    }
}

@Composable
private fun FilterBar(filter: ScheduleFilter, viewModel: ScheduleViewModel) {
    var showRentang by rememberSaveable { mutableStateOf(false) }

    Column(Modifier.padding(top = 12.dp)) {
        SearchField(
            filter.q,
            viewModel::cari,
            stringResource(R.string.jadwal_cari_lokasi_atau_materi),
        )
        ChipRow {
            SelectChip(
                stringResource(R.string.umum_semua),
                filter.status == null,
            ) { viewModel.pilihStatus(null) }
            SelectChip(stringResource(R.string.umum_aktif), filter.status == ScheduleStatus.AKTIF) {
                viewModel.pilihStatus(ScheduleStatus.AKTIF)
            }
            SelectChip(
                stringResource(R.string.jadwal_dibatalkan_2),
                filter.status == ScheduleStatus.DIBATALKAN,
            ) {
                viewModel.pilihStatus(ScheduleStatus.DIBATALKAN)
            }
        }
        ChipRow {
            val rentang = if (filter.dari != null && filter.sampai != null) {
                formatRentang(filter.dari, filter.sampai)
            } else {
                null
            }
            FilterChip(
                selected = rentang != null,
                onClick = { showRentang = true },
                label = { Text(rentang ?: stringResource(R.string.jadwal_rentang_tanggal)) },
                leadingIcon = {
                    Icon(
                        painterResource(R.drawable.ic_event),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                },
                shape = CircleShape,
                colors = warnaChip(),
            )
            if (filter.isAktif) LinkButton(
                stringResource(R.string.umum_reset_filter),
                onClick = viewModel::resetFilter,
            )
        }
    }

    if (showRentang) {
        RentangTanggalDialog(
            dari = filter.dari,
            sampai = filter.sampai,
            onDismiss = { showRentang = false },
            onPilih = { dari, sampai ->
                showRentang = false
                viewModel.pilihRentang(dari, sampai)
            },
        )
    }
}

@Composable
private fun ScheduleList(
    state: ScheduleUiState,
    onDetail: (id: Int) -> Unit,
    viewModel: ScheduleViewModel,
) {
    val listState = rememberLazyListState()
    val perTanggal = remember(state.items) { state.items.groupBy { it.tanggal } }
    MuatSaatDekatBawah(
        listState = listState,
        pemuatan = state.pemuatan,
        isGagal = state.errorHalamanBerikutnya != null,
        onMuat = viewModel::muatHalamanBerikutnya,
    )

    // Status kosong/error juga di dalam LazyColumn supaya tetap bisa ditarik untuk memuat ulang.
    LazyColumn(
        state = listState,
        contentPadding = JARAK_ISI,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        when {
            state.items.isNotEmpty() -> perTanggal.forEach { (tanggal, jadwal) ->
                item(key = tanggal.toString()) { TanggalHeader(tanggal) }
                items(jadwal, key = { it.id }) { ScheduleCard(it) { onDetail(it.id) } }
            }
            state.error != null -> item {
                ErrorState(state.error, viewModel::cobaLagi, Modifier.fillParentMaxSize())
            }
            state.pemuatan == Pemuatan.AWAL -> item {
                LoadingState(Modifier.fillParentMaxSize())
            }
            state.filter.isAktif -> item {
                EmptyState(
                    message = stringResource(R.string.umum_tidak_ada_yang_cocok_dengan),
                    modifier = Modifier.fillParentMaxSize(),
                    actionLabel = stringResource(R.string.umum_reset_filter),
                    onAction = viewModel::resetFilter,
                )
            }
            else -> item {
                EmptyState(
                    stringResource(R.string.jadwal_belum_ada_jadwal_latihan),
                    Modifier.fillParentMaxSize(),
                )
            }
        }

        if (state.pemuatan == Pemuatan.HALAMAN_BERIKUTNYA) {
            item { LoadingState(Modifier.fillMaxWidth().padding(12.dp)) }
        }
        state.errorHalamanBerikutnya?.let {
            item { ErrorState(it, viewModel::muatHalamanBerikutnya, Modifier.fillMaxWidth()) }
        }
    }
}

@Composable
private fun ScheduleCalendar(
    state: KalenderUiState,
    onDetail: (id: Int) -> Unit,
    viewModel: ScheduleViewModel,
) {
    val items = state.items.orEmpty()
    val penanda = remember(state.items) { penandaTanggal(items) }
    val jadwalTanggal = remember(state.items, state.tanggal) {
        items.filter { it.tanggal == state.tanggal }.sortedBy { it.jamMulai }
    }

    LazyColumn(
        contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            KalenderBulan(
                bulan = state.bulan,
                tanggalDipilih = state.tanggal,
                penanda = penanda,
                onPilih = viewModel::pilihTanggal,
                onSebelumnya = viewModel::bulanSebelumnya,
                onBerikutnya = viewModel::bulanBerikutnya,
            )
        }
        when {
            state.error != null -> item {
                ErrorState(state.error, viewModel::cobaLagi, Modifier.fillMaxWidth())
            }
            state.items == null -> item {
                LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 16.dp))
            }
            else -> {
                item { TanggalHeader(state.tanggal, Modifier.padding(horizontal = 16.dp)) }
                if (jadwalTanggal.isEmpty()) {
                    item {
                        EmptyState(
                            stringResource(R.string.jadwal_belum_ada_jadwal_latihan),
                            Modifier.fillMaxWidth(),
                        )
                    }
                }
                items(jadwalTanggal, key = { it.id }) {
                    ScheduleCard(it, Modifier.padding(horizontal = 16.dp)) { onDetail(it.id) }
                }
            }
        }
    }
}
