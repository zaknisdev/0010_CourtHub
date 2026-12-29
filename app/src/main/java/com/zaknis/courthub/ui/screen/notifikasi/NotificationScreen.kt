package com.zaknis.courthub.ui.screen.notifikasi

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxDefaults
import androidx.compose.material3.SwipeToDismissBoxState
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zaknis.courthub.R
import com.zaknis.courthub.data.model.Notifikasi
import com.zaknis.courthub.data.model.TipeNotifikasi
import com.zaknis.courthub.ui.component.BackTopBar
import com.zaknis.courthub.ui.component.ChipRow
import com.zaknis.courthub.ui.component.IkonKotak
import com.zaknis.courthub.ui.component.KartuPutih
import com.zaknis.courthub.ui.component.LinkButton
import com.zaknis.courthub.ui.component.MuatSaatDekatBawah
import com.zaknis.courthub.ui.component.Nada
import com.zaknis.courthub.ui.component.SelectChip
import com.zaknis.courthub.ui.component.TabPil
import com.zaknis.courthub.ui.component.isiDaftar
import com.zaknis.courthub.util.DaftarState
import com.zaknis.courthub.util.Pemuatan
import com.zaknis.courthub.util.waktuRelatif
import java.time.Instant

val TipeNotifikasi.icon: Int
    get() = when (this) {
        TipeNotifikasi.JADWAL -> R.drawable.ic_event
        TipeNotifikasi.PENGINGAT -> R.drawable.ic_notifications
        TipeNotifikasi.PERTANDINGAN -> R.drawable.ic_basketball
        TipeNotifikasi.IURAN -> R.drawable.ic_credit_card
    }

private val TipeNotifikasi.nada: Nada
    get() = when (this) {
        TipeNotifikasi.JADWAL -> Nada.BIRU
        TipeNotifikasi.PENGINGAT -> Nada.HIJAU
        TipeNotifikasi.PERTANDINGAN -> Nada.ORANYE
        TipeNotifikasi.IURAN -> Nada.KUNING
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationScreen(
    onBack: () -> Unit,
    onPengaturan: () -> Unit,
    onPesan: (String) -> Unit,
    viewModel: NotificationViewModel = viewModel(factory = NotificationViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val notifikasi by viewModel.notifikasi.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    LifecycleEventEffect(Lifecycle.Event.ON_START) { viewModel.onTampil() }
    LaunchedEffect(state.pesan) {
        state.pesan?.let {
            onPesan(it)
            viewModel.onPesanTampil()
        }
    }
    val pesanDihapus = stringResource(R.string.notifikasi_dihapus)
    val urungkan = stringResource(R.string.notifikasi_urungkan)
    // Lamanya diatur ViewModel; Snackbar tertutup sendiri saat efek ini dibatalkan.
    LaunchedEffect(state.bisaDiurungkan) {
        val id = state.bisaDiurungkan ?: return@LaunchedEffect
        val hasil = snackbar.showSnackbar(
            pesanDihapus,
            actionLabel = urungkan,
            duration = SnackbarDuration.Indefinite,
        )
        if (hasil == SnackbarResult.ActionPerformed) viewModel.urungkan(id)
    }

    Scaffold(
        topBar = {
            BackTopBar(stringResource(R.string.umum_notifikasi), onBack) {
                IconButton(onClick = onPengaturan) {
                    Icon(
                        painterResource(R.drawable.ic_settings),
                        stringResource(R.string.umum_pengaturan_notifikasi),
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { innerPadding ->
        Column(Modifier.fillMaxSize().padding(innerPadding)) {
            TabPil(
                label = listOf(
                    stringResource(R.string.umum_semua),
                    stringResource(R.string.notifikasi_belum_dibaca),
                ),
                dipilih = if (state.hanyaBelumDibaca) 1 else 0,
                onPilih = { viewModel.pilihTab(it == 1) },
            )
            Box(Modifier.padding(top = 8.dp)) {
                ChipRow {
                    SelectChip(
                        stringResource(R.string.notifikasi_semua_tipe),
                        state.tipe == null,
                    ) { viewModel.pilihTipe(null) }
                    TipeNotifikasi.entries.forEach {
                        SelectChip(it.label, it == state.tipe) { viewModel.pilihTipe(it) }
                    }
                }
            }
            LinkButton(
                state.tipe?.let {
                    stringResource(R.string.notifikasi_tandai_semua_dibaca, it.label)
                }
                    ?: stringResource(R.string.notifikasi_tandai_semua_dibaca_2),
                onClick = viewModel::tandaiSemuaDibaca,
                enabled = state.adaBelumDibaca && !state.isMenandaiSemua,
                modifier = Modifier.align(Alignment.End).padding(end = 8.dp),
            )
            PullToRefreshBox(
                isRefreshing = notifikasi.pemuatan == Pemuatan.SEGARKAN,
                onRefresh = viewModel::segarkan,
                modifier = Modifier.fillMaxSize(),
            ) { Daftar(notifikasi, state.hanyaBelumDibaca, viewModel) }
        }
    }
}

@Composable
private fun Daftar(
    notifikasi: DaftarState<Notifikasi>,
    hanyaBelumDibaca: Boolean,
    viewModel: NotificationViewModel,
) {
    val listState = rememberLazyListState()
    MuatSaatDekatBawah(
        listState = listState,
        pemuatan = notifikasi.pemuatan,
        isGagal = notifikasi.errorBerikutnya != null,
        onMuat = viewModel::muatBerikutnya,
    )
    val sekarang = remember(notifikasi) { Instant.now() }
    val pesanKosong = stringResource(
        if (hanyaBelumDibaca) R.string.notifikasi_semua_notifikasi_sudah_dibaca
        else R.string.notifikasi_belum_ada_notifikasi
    )
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        isiDaftar(
            state = notifikasi,
            kunci = { it.id },
            pesanKosong = pesanKosong,
            onCobaLagi = viewModel::cobaLagi,
            onMuatBerikutnya = viewModel::muatBerikutnya,
        ) {
            GeserHapus(onHapus = { viewModel.hapus(it.id) }) {
                NotifikasiRow(
                    notifikasi = it,
                    waktu = waktuRelatif(it.dibuatPada, sekarang),
                    onClick = { viewModel.tandaiDibaca(it) },
                    onHapus = { viewModel.hapus(it.id) },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GeserHapus(onHapus: () -> Unit, isi: @Composable () -> Unit) {
    // Sengaja bukan rememberSwipeToDismissBoxState: itu menyimpan posisi tergeser, sehingga baris
    // yang diurungkan langsung terhapus lagi begitu tampil kembali.
    val batasGeser = SwipeToDismissBoxDefaults.positionalThreshold
    val geser = remember {
        SwipeToDismissBoxState(SwipeToDismissBoxValue.Settled, batasGeser)
    }
    SwipeToDismissBox(
        state = geser,
        onDismiss = { onHapus() },
        backgroundContent = {
            Box(
                Modifier
                    .fillMaxSize()
                    .clip(MaterialTheme.shapes.medium)
                    .background(MaterialTheme.colorScheme.errorContainer)
                    .padding(horizontal = 24.dp),
                contentAlignment = if (
                    geser.dismissDirection == SwipeToDismissBoxValue.StartToEnd
                ) {
                    Alignment.CenterStart
                } else {
                    Alignment.CenterEnd
                },
            ) {
                Icon(
                    painterResource(R.drawable.ic_delete),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
        },
    ) { isi() }
}

@Composable
private fun NotifikasiRow(
    notifikasi: Notifikasi,
    waktu: String,
    onClick: () -> Unit,
    onHapus: () -> Unit,
) {
    val keadaan = stringResource(
        if (notifikasi.dibaca) {
            R.string.notifikasi_sudah_dibaca
        } else {
            R.string.notifikasi_belum_dibaca
        }
    )
    val hapus = stringResource(R.string.umum_hapus)
    KartuPutih {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(
                    onClickLabel = stringResource(R.string.notifikasi_tandai_dibaca),
                    onClick = onClick,
                )
                .semantics {
                    stateDescription = keadaan
                    // Pengganti gerakan geser untuk pembaca layar.
                    customActions = listOf(
                        CustomAccessibilityAction(hapus) {
                            onHapus()
                            true
                        }
                    )
                }
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            IkonKotak(
                notifikasi.tipe.icon,
                notifikasi.tipe.nada,
                keterangan = notifikasi.tipe.label,
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    notifikasi.judul,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (notifikasi.dibaca) FontWeight.Normal else FontWeight.Bold,
                )
                Text(notifikasi.isi, style = MaterialTheme.typography.bodyMedium)
                Text(
                    waktu,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (!notifikasi.dibaca) {
                Box(
                    Modifier
                        .padding(top = 6.dp)
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
            }
        }
    }
}
