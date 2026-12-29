package com.zaknis.courthub.ui.screen.member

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zaknis.courthub.R
import com.zaknis.courthub.data.local.Role
import com.zaknis.courthub.data.remote.dto.MemberDto
import com.zaknis.courthub.data.remote.dto.MemberStatus
import com.zaknis.courthub.data.remote.dto.POSISI_BASKET
import com.zaknis.courthub.ui.component.AvatarImage
import com.zaknis.courthub.ui.component.BackTopBar
import com.zaknis.courthub.ui.component.ChipRow
import com.zaknis.courthub.ui.component.EmptyState
import com.zaknis.courthub.ui.component.ErrorState
import com.zaknis.courthub.ui.component.LinkButton
import com.zaknis.courthub.ui.component.LoadingState
import com.zaknis.courthub.ui.component.MuatSaatDekatBawah
import com.zaknis.courthub.ui.component.PilihanChip
import com.zaknis.courthub.ui.component.RoleBadge
import com.zaknis.courthub.ui.component.SearchField
import com.zaknis.courthub.ui.component.SelectChip
import com.zaknis.courthub.ui.component.StatusBadge
import com.zaknis.courthub.ui.component.TambahFab
import com.zaknis.courthub.util.Pemuatan
import java.time.Year

private const val JUMLAH_PILIHAN_ANGKATAN = 10

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemberListScreen(
    onBack: () -> Unit,
    onDetail: (id: Int) -> Unit,
    onTambah: () -> Unit,
    onPesan: (String) -> Unit,
    viewModel: MemberListViewModel = viewModel(factory = MemberListViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var idDitolak by rememberSaveable { mutableStateOf<Int?>(null) }

    LifecycleEventEffect(Lifecycle.Event.ON_START) { viewModel.onTampil() }
    LaunchedEffect(state.pesan) {
        state.pesan?.let {
            onPesan(it)
            viewModel.onPesanTampil()
        }
    }

    Scaffold(
        topBar = { BackTopBar(stringResource(R.string.umum_anggota), onBack) },
        floatingActionButton = {
            if (state.tab == MemberTab.ANGGOTA) {
                TambahFab(stringResource(R.string.anggota_tambah_anggota), onTambah)
            }
        },
    ) { innerPadding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
        ) {
            MemberTabs(state.tab, state.jumlahPendaftar, viewModel::pilihTab)
            FilterBar(state.tab, state.filter, viewModel)
            PullToRefreshBox(
                isRefreshing = state.pemuatan == Pemuatan.SEGARKAN,
                onRefresh = viewModel::segarkan,
                modifier = Modifier.fillMaxSize(),
            ) {
                MemberList(
                    state = state,
                    onDetail = onDetail,
                    onTolak = { idDitolak = it },
                    viewModel = viewModel,
                )
            }
        }
    }

    val ditolak = state.items.find { it.id == idDitolak }
    if (ditolak != null) {
        RejectDialog(
            nama = ditolak.nama,
            onDismiss = { idDitolak = null },
            onTolak = { alasan ->
                idDitolak = null
                viewModel.tolak(ditolak.id, alasan)
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MemberTabs(selected: MemberTab, jumlahPendaftar: Int, onSelect: (MemberTab) -> Unit) {
    PrimaryTabRow(selectedTabIndex = selected.ordinal) {
        Tab(
            selected = selected == MemberTab.ANGGOTA,
            onClick = { onSelect(MemberTab.ANGGOTA) },
            text = { Text(stringResource(R.string.umum_anggota)) },
            selectedContentColor = MaterialTheme.colorScheme.secondary,
            unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Tab(
            selected = selected == MemberTab.PENDAFTAR,
            onClick = { onSelect(MemberTab.PENDAFTAR) },
            text = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.anggota_pendaftar))
                    if (jumlahPendaftar > 0) {
                        Badge(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ) { Text(jumlahPendaftar.toString()) }
                    }
                }
            },
            selectedContentColor = MaterialTheme.colorScheme.secondary,
            unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun FilterBar(tab: MemberTab, filter: MemberFilter, viewModel: MemberListViewModel) {
    Column(Modifier.padding(top = 12.dp)) {
        SearchField(filter.q, viewModel::cari, stringResource(R.string.umum_cari_nama_atau_nim))
        ChipRow {
            AngkatanChip(filter.angkatan, viewModel::pilihAngkatan)
            if (tab == MemberTab.ANGGOTA) {
                SelectChip(
                    stringResource(R.string.umum_aktif),
                    filter.status == MemberStatus.AKTIF,
                ) {
                    viewModel.pilihStatus(MemberStatus.AKTIF)
                }
                SelectChip(
                    stringResource(R.string.umum_nonaktif),
                    filter.status == MemberStatus.NONAKTIF,
                ) {
                    viewModel.pilihStatus(MemberStatus.NONAKTIF)
                }
            }
            if (filter.isAktif(tab)) LinkButton(
                stringResource(R.string.umum_reset_filter),
                onClick = viewModel::resetFilter,
            )
        }
        if (tab == MemberTab.ANGGOTA) {
            ChipRow {
                POSISI_BASKET.keys.forEach { posisi ->
                    SelectChip(posisi, filter.posisi == posisi) { viewModel.pilihPosisi(posisi) }
                }
            }
        }
    }
}

@Composable
private fun AngkatanChip(selected: Int?, onSelect: (Int?) -> Unit) {
    val pilihan = remember { List(JUMLAH_PILIHAN_ANGKATAN) { Year.now().value - it } }
    PilihanChip(
        label = if (selected == null) {
            stringResource(R.string.umum_angkatan)
        } else {
            stringResource(R.string.anggota_angkatan, selected)
        },
        labelSemua = stringResource(R.string.anggota_semua_angkatan),
        pilihan = pilihan,
        selected = selected,
        teks = Int::toString,
        onSelect = onSelect,
    )
}

@Composable
private fun MemberList(
    state: MemberListUiState,
    onDetail: (id: Int) -> Unit,
    onTolak: (id: Int) -> Unit,
    viewModel: MemberListViewModel,
) {
    val listState = rememberLazyListState()
    MuatSaatDekatBawah(
        listState = listState,
        pemuatan = state.pemuatan,
        isGagal = state.errorHalamanBerikutnya != null,
        onMuat = viewModel::muatHalamanBerikutnya,
    )

    // Status kosong/error juga di dalam LazyColumn supaya tetap bisa ditarik untuk memuat ulang.
    LazyColumn(
        state = listState,
        // Ruang bawah supaya kartu terakhir tidak tertutup FAB.
        contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        when {
            state.items.isNotEmpty() -> items(state.items, key = { it.id }) { member ->
                MemberCard(
                    member = member,
                    isProcessing = member.id in state.idDiproses,
                    onClick = { onDetail(member.id) },
                    onSetujui = { viewModel.setujui(member.id) },
                    onTolak = { onTolak(member.id) },
                )
            }
            state.error != null -> item {
                ErrorState(state.error, viewModel::cobaLagi, Modifier.fillParentMaxSize())
            }
            state.pemuatan == Pemuatan.AWAL -> item {
                LoadingState(Modifier.fillParentMaxSize())
            }
            state.filter.isAktif(state.tab) -> item {
                EmptyState(
                    message = stringResource(R.string.umum_tidak_ada_yang_cocok_dengan),
                    modifier = Modifier.fillParentMaxSize(),
                    actionLabel = stringResource(R.string.umum_reset_filter),
                    onAction = viewModel::resetFilter,
                )
            }
            else -> item {
                EmptyState(
                    message = if (state.tab == MemberTab.ANGGOTA) {
                        stringResource(R.string.anggota_belum_ada_anggota)
                    } else {
                        stringResource(R.string.anggota_tidak_ada_pendaftar_baru)
                    },
                    modifier = Modifier.fillParentMaxSize(),
                )
            }
        }

        if (state.pemuatan == Pemuatan.HALAMAN_BERIKUTNYA) {
            item { LoadingState(Modifier.fillMaxWidth().padding(12.dp)) }
        }
        state.errorHalamanBerikutnya?.let {
            item {
                ErrorState(it, viewModel::muatHalamanBerikutnya, Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun MemberCard(
    member: MemberDto,
    isProcessing: Boolean,
    onClick: () -> Unit,
    onSetujui: () -> Unit,
    onTolak: () -> Unit,
) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AvatarImage(member.nama, member.fotoUrl, size = 48.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        member.nama,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(member.nim, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        listOfNotNull(
                            member.posisi,
                            member.nomorPunggung?.let { "#$it" },
                            stringResource(R.string.anggota_angkatan, member.angkatan),
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    horizontalAlignment = Alignment.End,
                ) {
                    StatusBadge(member.status)
                    if (member.role == Role.PENGURUS) RoleBadge(member.role)
                }
            }
            if (member.status == MemberStatus.MENUNGGU) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(
                        onClick = onTolak,
                        enabled = !isProcessing,
                        modifier = Modifier.weight(1f),
                    ) { Text(stringResource(R.string.umum_tolak)) }
                    Button(
                        onClick = onSetujui,
                        enabled = !isProcessing,
                        modifier = Modifier.weight(1f),
                    ) { Text(stringResource(R.string.anggota_setujui)) }
                }
            }
        }
    }
}

@Composable
private fun RejectDialog(nama: String, onDismiss: () -> Unit, onTolak: (alasan: String) -> Unit) {
    var alasan by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.anggota_tolak_pendaftaran_tanya)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.anggota_akun_menjadi_nonaktif_dan_tidak, nama))
                OutlinedTextField(
                    value = alasan,
                    onValueChange = { alasan = it.take(255) },
                    label = { Text(stringResource(R.string.umum_alasan_opsional)) },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                    ),
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            LinkButton(stringResource(R.string.umum_tolak), onClick = { onTolak(alasan) })
        },
        dismissButton = { LinkButton(stringResource(R.string.umum_batal), onClick = onDismiss) },
    )
}
