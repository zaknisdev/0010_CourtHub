package com.zaknis.courthub.ui.screen.fee

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zaknis.courthub.R
import com.zaknis.courthub.data.model.Pembayaran
import com.zaknis.courthub.data.model.StatusBayar
import com.zaknis.courthub.data.model.Tagihan
import com.zaknis.courthub.ui.component.AvatarImage
import com.zaknis.courthub.ui.component.BackTopBar
import com.zaknis.courthub.ui.component.EmptyState
import com.zaknis.courthub.ui.component.ErrorState
import com.zaknis.courthub.ui.component.LoadingState
import com.zaknis.courthub.ui.component.SearchField
import com.zaknis.courthub.util.Pemuatan
import com.zaknis.courthub.util.formatRupiah
import com.zaknis.courthub.util.formatTanggal

private enum class DialogTagihan { SINKRONKAN, HAPUS }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeeDetailScreen(
    onBack: () -> Unit,
    onUbah: () -> Unit,
    onDihapus: (pesan: String) -> Unit,
    onPesan: (String) -> Unit,
    viewModel: FeeDetailViewModel = viewModel(factory = FeeDetailViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var dialog by rememberSaveable { mutableStateOf<DialogTagihan?>(null) }

    LifecycleEventEffect(Lifecycle.Event.ON_START) { viewModel.onTampil() }
    LaunchedEffect(state.pesan) {
        state.pesan?.let {
            onPesan(it)
            viewModel.onPesanTampil()
        }
    }
    LaunchedEffect(state.pesanDihapus) { state.pesanDihapus?.let(onDihapus) }
    // Kalau keluar saat aksi berjalan, hasilnya tidak pernah terlihat.
    BackHandler(enabled = state.isProcessing) {}

    Scaffold(
        topBar = {
            BackTopBar(
                stringResource(R.string.iuran_detail_tagihan),
                onBack = { if (!state.isProcessing) onBack() },
            ) {
                state.tagihan?.let { tagihan ->
                    MenuTagihan(
                        adaLunas = tagihan.adaLunas,
                        enabled = !state.isProcessing,
                        onUbah = onUbah,
                        onDialog = { dialog = it },
                    )
                }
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
            if (state.isProcessing) LinearProgressIndicator(Modifier.fillMaxWidth())
            SearchField(state.q, viewModel::cari, stringResource(R.string.umum_cari_nama_atau_nim))
            StatusBayarChips(state.status, viewModel::pilihStatus)
            PullToRefreshBox(
                isRefreshing = state.pemuatan == Pemuatan.SEGARKAN,
                onRefresh = viewModel::segarkan,
                modifier = Modifier.fillMaxSize(),
            ) { DaftarPembayaran(state, viewModel::cobaLagi, viewModel::buka) }
        }
    }

    val dibuka = state.dibuka
    val tagihan = state.tagihan
    if (dibuka != null && tagihan != null) {
        PembayaranSheet(
            pembayaran = dibuka,
            tagihan = tagihan,
            enabled = !state.isProcessing,
            onDismiss = viewModel::tutup,
            onAksi = viewModel::jalankan,
        )
    }
    when (dialog) {
        DialogTagihan.SINKRONKAN -> KonfirmasiDialog(
            judul = stringResource(R.string.iuran_sinkronkan_anggota_tanya),
            isi = stringResource(R.string.iuran_anggota_aktif_yang_belum_punya),
            aksi = stringResource(R.string.iuran_sinkronkan),
            onDismiss = { dialog = null },
            onAksi = {
                dialog = null
                viewModel.sinkronkan()
            },
        )
        DialogTagihan.HAPUS -> KonfirmasiDialog(
            judul = stringResource(R.string.iuran_hapus_tagihan_tanya),
            isi = stringResource(
                R.string.iuran_tagihan_beserta_bukti_pembayaran_semua,
                tagihan?.periode.orEmpty(),
            ),
            aksi = stringResource(R.string.umum_hapus),
            onDismiss = { dialog = null },
            onAksi = {
                dialog = null
                viewModel.hapus()
            },
        )
        null -> Unit
    }
}

@Composable
private fun MenuTagihan(
    adaLunas: Boolean,
    enabled: Boolean,
    onUbah: () -> Unit,
    onDialog: (DialogTagihan) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    @Composable
    fun Item(
        teks: String,
        enabled: Boolean = true,
        keterangan: String? = null,
        onClick: () -> Unit,
    ) = DropdownMenuItem(
        text = {
            Column {
                Text(teks)
                if (keterangan != null) {
                    Text(keterangan, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        enabled = enabled,
        onClick = {
            expanded = false
            onClick()
        },
    )

    Box {
        IconButton(onClick = { expanded = true }, enabled = enabled) {
            Icon(
                painterResource(R.drawable.ic_more_vert),
                contentDescription = stringResource(R.string.iuran_menu_tagihan),
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            Item(stringResource(R.string.umum_ubah), onClick = onUbah)
            Item(
                stringResource(R.string.iuran_sinkronkan_anggota),
            ) { onDialog(DialogTagihan.SINKRONKAN) }
            Item(
                stringResource(R.string.umum_hapus),
                enabled = !adaLunas,
                keterangan = stringResource(
                    R.string.iuran_sudah_ada_pembayaran_lunas,
                ).takeIf { adaLunas },
            ) { onDialog(DialogTagihan.HAPUS) }
        }
    }
}

@Composable
private fun DaftarPembayaran(
    state: FeeDetailUiState,
    onCobaLagi: () -> Unit,
    onBuka: (Pembayaran) -> Unit,
) {
    val lebar = Modifier.fillMaxWidth().padding(vertical = 24.dp)
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        state.tagihan?.let { item(key = "ringkasan") { RingkasanCard(it) } }
        val pembayaran = state.pembayaran
        when {
            state.error != null -> item { ErrorState(state.error, onCobaLagi, lebar) }
            pembayaran == null -> item { LoadingState(lebar) }
            pembayaran.isEmpty() -> item {
                EmptyState(
                    if (state.isFilterAktif) {
                        stringResource(R.string.iuran_tidak_ada_anggota_yang_cocok)
                    } else {
                        stringResource(R.string.iuran_belum_ada_anggota_yang_ditagih)
                    },
                    lebar,
                )
            }
            else -> items(pembayaran, key = { it.id }) {
                PembayaranRow(it, enabled = !state.isProcessing, onClick = { onBuka(it) })
                HorizontalDivider()
            }
        }
    }
}

@Composable
private fun RingkasanCard(tagihan: Tagihan) {
    val ringkasan = tagihan.ringkasan
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Column {
                Text(
                    tagihan.periode,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    stringResource(
                        R.string.iuran_per_anggota_jatuh_tempo,
                        formatRupiah(tagihan.nominal),
                    ) +
                        tagihan.jatuhTempo.formatTanggal(),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            ProgresBar(ringkasan.lunas.toLong(), ringkasan.jumlahTagihan.toLong())
            Text(
                stringResource(
                    R.string.iuran_lunas_menunggu_belum_bayar,
                    ringkasan.lunas,
                    ringkasan.jumlahTagihan,
                    ringkasan.menunggu,
                    ringkasan.belumBayar,
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
            Column {
                BarisNominal(
                    stringResource(R.string.iuran_terbayar),
                    formatRupiah(ringkasan.totalTerbayar),
                )
                BarisNominal(
                    stringResource(R.string.iuran_total_tagihan),
                    formatRupiah(ringkasan.totalTagihan),
                )
            }
        }
    }
}

@Composable
private fun PembayaranRow(pembayaran: Pembayaran, enabled: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AvatarImage(pembayaran.anggota.nama, pembayaran.anggota.fotoUrl, size = 40.dp)
        Column(Modifier.weight(1f)) {
            Text(pembayaran.anggota.nama, style = MaterialTheme.typography.titleSmall)
            val info = listOfNotNull(
                pembayaran.anggota.nim,
                pembayaran.metode?.label.takeIf { pembayaran.status == StatusBayar.LUNAS },
                pembayaran.tanggal?.formatTanggal()
                    .takeIf { pembayaran.status == StatusBayar.LUNAS },
            )
            Text(
                info.joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        StatusBayarBadge(pembayaran.status)
    }
}
