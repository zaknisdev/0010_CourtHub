package com.zaknis.courthub.ui.screen.member

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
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
import com.zaknis.courthub.ui.component.BackTopBar
import com.zaknis.courthub.ui.component.LinkButton
import java.time.Year

/** Halaman berikutnya mulai dimuat saat tersisa sekian kartu di bawah layar. */
private const val JARAK_MUAT = 5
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
        topBar = { BackTopBar("Anggota", onBack) },
        floatingActionButton = {
            if (state.tab == MemberTab.ANGGOTA) {
                ExtendedFloatingActionButton(
                    text = { Text("Tambah Anggota") },
                    // Teks ExtendedFloatingActionButton diabaikan pembaca layar, jadi label ada di ikon.
                    icon = {
                        Icon(
                            painterResource(R.drawable.ic_add),
                            contentDescription = "Tambah Anggota",
                        )
                    },
                    onClick = onTambah,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                )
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
            text = { Text("Anggota") },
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
                    Text("Pendaftar")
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
    val focusManager = LocalFocusManager.current
    Column(Modifier.padding(top = 12.dp)) {
        OutlinedTextField(
            value = filter.q,
            onValueChange = viewModel::cari,
            placeholder = { Text("Cari nama atau NIM") },
            leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
            trailingIcon = {
                if (filter.q.isNotEmpty()) {
                    IconButton(onClick = { viewModel.cari("") }) {
                        Icon(
                            painterResource(R.drawable.ic_close),
                            contentDescription = "Hapus pencarian",
                        )
                    }
                }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            // Hasil sudah muncul saat mengetik, jadi tombol Cari cukup menutup keyboard.
            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        )
        ChipRow {
            AngkatanChip(filter.angkatan, viewModel::pilihAngkatan)
            if (tab == MemberTab.ANGGOTA) {
                SelectChip("Aktif", filter.status == MemberStatus.AKTIF) {
                    viewModel.pilihStatus(MemberStatus.AKTIF)
                }
                SelectChip("Nonaktif", filter.status == MemberStatus.NONAKTIF) {
                    viewModel.pilihStatus(MemberStatus.NONAKTIF)
                }
            }
            if (filter.isAktif(tab)) LinkButton("Reset filter", onClick = viewModel::resetFilter)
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
private fun ChipRow(content: @Composable () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) { content() }
}

@Composable
private fun SelectChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(selected = selected, onClick = onClick, label = { Text(label) })
}

@Composable
private fun AngkatanChip(selected: Int?, onSelect: (Int?) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val pilihan = remember { List(JUMLAH_PILIHAN_ANGKATAN) { Year.now().value - it } }

    @Composable
    fun Item(label: String, value: Int?) = DropdownMenuItem(
        text = { Text(label) },
        onClick = {
            expanded = false
            onSelect(value)
        },
    )

    Box {
        FilterChip(
            selected = selected != null,
            onClick = { expanded = true },
            label = { Text(if (selected == null) "Angkatan" else "Angkatan $selected") },
            trailingIcon = {
                Icon(
                    painterResource(R.drawable.ic_arrow_drop_down),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            },
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            Item("Semua angkatan", null)
            pilihan.forEach { Item(it.toString(), it) }
        }
    }
}

@Composable
private fun MemberList(
    state: MemberListUiState,
    onDetail: (id: Int) -> Unit,
    onTolak: (id: Int) -> Unit,
    viewModel: MemberListViewModel,
) {
    val listState = rememberLazyListState()
    val isDekatBawah by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val terakhir = info.visibleItemsInfo.lastOrNull()?.index ?: return@derivedStateOf false
            terakhir >= info.totalItemsCount - 1 - JARAK_MUAT
        }
    }
    // pemuatan ikut jadi key: kalau satu halaman belum memenuhi layar, halaman berikutnya
    // langsung dimuat begitu yang sebelumnya selesai.
    LaunchedEffect(isDekatBawah, state.pemuatan) {
        // Setelah gagal, tunggu pengguna menekan Coba Lagi supaya tidak mencoba terus-menerus.
        if (isDekatBawah && state.errorHalamanBerikutnya == null) viewModel.muatHalamanBerikutnya()
    }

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
                MessageContent(
                    message = state.error,
                    modifier = Modifier.fillParentMaxSize(),
                    actionLabel = "Coba Lagi",
                    onAction = viewModel::cobaLagi,
                )
            }
            state.pemuatan == Pemuatan.AWAL -> item {
                LoadingContent(Modifier.fillParentMaxSize())
            }
            state.filter.isAktif(state.tab) -> item {
                MessageContent(
                    message = "Tidak ada yang cocok dengan pencarian atau filter",
                    modifier = Modifier.fillParentMaxSize(),
                    actionLabel = "Reset filter",
                    onAction = viewModel::resetFilter,
                )
            }
            else -> item {
                MessageContent(
                    message = if (state.tab == MemberTab.ANGGOTA) {
                        "Belum ada anggota"
                    } else {
                        "Tidak ada pendaftar baru"
                    },
                    modifier = Modifier.fillParentMaxSize(),
                )
            }
        }

        if (state.pemuatan == Pemuatan.HALAMAN_BERIKUTNYA) {
            item { LoadingContent(Modifier.fillMaxWidth().padding(12.dp)) }
        }
        state.errorHalamanBerikutnya?.let {
            item {
                MessageContent(
                    message = it,
                    modifier = Modifier.fillMaxWidth(),
                    actionLabel = "Coba Lagi",
                    onAction = viewModel::muatHalamanBerikutnya,
                )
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
                MemberAvatar(member.nama, member.fotoPath, size = 48.dp)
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
                            "Angkatan ${member.angkatan}",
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
                    if (member.role == Role.PENGURUS) PengurusBadge()
                }
            }
            if (member.status == MemberStatus.MENUNGGU) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(
                        onClick = onTolak,
                        enabled = !isProcessing,
                        modifier = Modifier.weight(1f),
                    ) { Text("Tolak") }
                    Button(
                        onClick = onSetujui,
                        enabled = !isProcessing,
                        modifier = Modifier.weight(1f),
                    ) { Text("Setujui") }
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
        title = { Text("Tolak pendaftaran?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Akun $nama menjadi nonaktif dan tidak bisa login.")
                OutlinedTextField(
                    value = alasan,
                    onValueChange = { alasan = it.take(255) },
                    label = { Text("Alasan (opsional)") },
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = { LinkButton("Tolak", onClick = { onTolak(alasan) }) },
        dismissButton = { LinkButton("Batal", onClick = onDismiss) },
    )
}
