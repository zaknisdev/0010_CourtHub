package com.zaknis.courthub.ui.screen.attendance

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zaknis.courthub.R
import com.zaknis.courthub.data.model.SesiPresensi
import com.zaknis.courthub.data.remote.dto.SessionStatus
import com.zaknis.courthub.ui.component.BackTopBar
import com.zaknis.courthub.ui.component.ChipRow
import com.zaknis.courthub.ui.component.EmptyState
import com.zaknis.courthub.ui.component.ErrorState
import com.zaknis.courthub.ui.component.LinkButton
import com.zaknis.courthub.ui.component.LoadingState
import com.zaknis.courthub.ui.component.MuatSaatDekatBawah
import com.zaknis.courthub.ui.component.SearchField
import com.zaknis.courthub.ui.component.SelectChip
import com.zaknis.courthub.ui.component.isiDaftar
import com.zaknis.courthub.ui.component.warnaChip
import com.zaknis.courthub.ui.screen.schedule.RentangTanggalDialog
import com.zaknis.courthub.util.DaftarState
import com.zaknis.courthub.util.Pemuatan
import com.zaknis.courthub.util.formatRentang

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttendanceRecapScreen(
    onBack: () -> Unit,
    onSesi: (id: Int) -> Unit,
    onPresensiSaya: () -> Unit,
    onPesan: (String) -> Unit,
    viewModel: AttendanceRecapViewModel = viewModel(factory = AttendanceRecapViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val sesi by viewModel.sesi.collectAsStateWithLifecycle()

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
                stringResource(R.string.umum_presensi),
                onBack,
            ) { LinkButton(stringResource(R.string.presensi_saya), onPresensiSaya) }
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
                TabRekap.entries.forEach { tab ->
                    Tab(
                        selected = tab == state.tab,
                        onClick = { viewModel.pilihTab(tab) },
                        text = { Text(stringResource(tab.label)) },
                        unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            val isRekap = state.tab == TabRekap.REKAP
            FilterBar(state, viewModel)
            PullToRefreshBox(
                isRefreshing = Pemuatan.SEGARKAN ==
                    if (isRekap) state.pemuatan else sesi.pemuatan,
                onRefresh = viewModel::segarkan,
                modifier = Modifier.fillMaxSize(),
            ) {
                if (isRekap) {
                    DaftarRekap(state, viewModel::cobaLagi)
                } else {
                    DaftarSesi(sesi, onSesi, viewModel)
                }
            }
        }
    }
}

@Composable
private fun FilterBar(state: AttendanceRecapUiState, viewModel: AttendanceRecapViewModel) {
    var showRentang by rememberSaveable { mutableStateOf(false) }

    Column(Modifier.padding(top = 12.dp)) {
        if (state.tab == TabRekap.REKAP) {
            SearchField(state.q, viewModel::cari, stringResource(R.string.umum_cari_nama_atau_nim))
        }
        ChipRow {
            FilterChip(
                selected = true,
                onClick = { showRentang = true },
                label = { Text(formatRentang(state.dari, state.sampai)) },
                leadingIcon = {
                    Icon(painterResource(R.drawable.ic_event), null, Modifier.size(18.dp))
                },
                shape = CircleShape,
                colors = warnaChip(),
            )
            if (state.tab == TabRekap.RIWAYAT) {
                SelectChip(
                    stringResource(R.string.umum_terbuka),
                    state.statusSesi == SessionStatus.TERBUKA,
                ) {
                    viewModel.pilihStatusSesi(
                        SessionStatus.TERBUKA.takeIf { it != state.statusSesi }
                    )
                }
                SelectChip(
                    stringResource(R.string.presensi_ditutup),
                    state.statusSesi == SessionStatus.DITUTUP,
                ) {
                    viewModel.pilihStatusSesi(
                        SessionStatus.DITUTUP.takeIf { it != state.statusSesi }
                    )
                }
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
}

@Composable
private fun DaftarRekap(state: AttendanceRecapUiState, onCobaLagi: () -> Unit) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        val rekap = state.rekap
        when {
            state.error != null -> item {
                ErrorState(state.error, onCobaLagi, Modifier.fillParentMaxSize())
            }
            rekap == null -> item { LoadingState(Modifier.fillParentMaxSize()) }
            rekap.isEmpty() -> item {
                EmptyState(
                    stringResource(
                        if (state.q.isBlank()) {
                            R.string.presensi_belum_ada_data_presensi
                        } else {
                            R.string.presensi_anggota_tidak_ditemukan
                        },
                    ),
                    Modifier.fillParentMaxSize(),
                )
            }
            else -> items(rekap, key = { it.orang.userId }) { item ->
                OrangRow(item.orang, bawah = {
                    PersentaseBar(item.kehadiran.persentase)
                    if (item.kehadiran.persentase != null) {
                        RingkasanChips(item.kehadiran.ringkasan, singkat = true)
                    }
                })
                HorizontalDivider()
            }
        }
    }
}

@Composable
private fun DaftarSesi(
    state: DaftarState<SesiPresensi>,
    onSesi: (id: Int) -> Unit,
    viewModel: AttendanceRecapViewModel,
) {
    val listState = rememberLazyListState()
    MuatSaatDekatBawah(
        listState = listState,
        pemuatan = state.pemuatan,
        isGagal = state.errorBerikutnya != null,
        onMuat = viewModel::muatSesiBerikutnya,
    )
    val pesanKosong = stringResource(R.string.presensi_tidak_ada_sesi_presensi_pada)
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        isiDaftar(
            state = state,
            kunci = { it.id },
            pesanKosong = pesanKosong,
            onCobaLagi = viewModel::cobaLagi,
            onMuatBerikutnya = viewModel::muatSesiBerikutnya,
        ) { sesi ->
            Card(
                onClick = { onSesi(sesi.id) },
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(Modifier.padding(16.dp), Arrangement.spacedBy(12.dp)) {
                    JadwalSesiInfo(sesi.jadwal, Modifier.weight(1f))
                    SesiBadge(sesi.isTerbuka)
                }
            }
        }
    }
}
