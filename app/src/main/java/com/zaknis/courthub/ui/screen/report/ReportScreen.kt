package com.zaknis.courthub.ui.screen.report

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zaknis.courthub.R
import com.zaknis.courthub.data.model.FileLaporan
import com.zaknis.courthub.data.model.JenisLaporan
import com.zaknis.courthub.data.model.JenisMatch
import com.zaknis.courthub.data.model.Laporan
import com.zaknis.courthub.data.model.NamaLaporan
import com.zaknis.courthub.ui.component.BackTopBar
import com.zaknis.courthub.ui.component.ChipRow
import com.zaknis.courthub.ui.component.EmptyState
import com.zaknis.courthub.ui.component.ErrorState
import com.zaknis.courthub.ui.component.LinkButton
import com.zaknis.courthub.ui.component.LoadingButton
import com.zaknis.courthub.ui.component.LoadingState
import com.zaknis.courthub.ui.component.PilihanChip
import com.zaknis.courthub.ui.component.SelectChip
import com.zaknis.courthub.ui.component.Skeleton
import com.zaknis.courthub.ui.screen.fee.BarisNominal
import com.zaknis.courthub.ui.screen.schedule.RentangTanggalDialog
import com.zaknis.courthub.util.formatRentangRingkas
import com.zaknis.courthub.util.formatUkuran
import com.zaknis.courthub.util.formatWaktu
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportScreen(
    onBack: () -> Unit,
    onBuka: (namaFile: String) -> Unit,
    onPesan: (String) -> Unit,
    /** Pesan setelah ekspor, dengan aksi untuk membuka filenya. */
    onTersimpan: (pesan: String, namaFile: String) -> Unit,
    viewModel: ReportViewModel = viewModel(factory = ReportViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LifecycleEventEffect(Lifecycle.Event.ON_START) { viewModel.onTampil() }
    LaunchedEffect(state.pesan) {
        state.pesan?.let {
            if (it.fileBaru == null) onPesan(it.teks) else onTersimpan(it.teks, it.fileBaru)
            viewModel.onPesanTampil()
        }
    }

    Scaffold(
        topBar = { BackTopBar(stringResource(R.string.umum_laporan), onBack) },
    ) { innerPadding ->
        Column(Modifier.fillMaxSize().padding(innerPadding)) {
            PrimaryTabRow(state.tab.ordinal) {
                TabLaporan.entries.forEach { tab ->
                    Tab(
                        selected = tab == state.tab,
                        onClick = { viewModel.pilihTab(tab) },
                        text = { Text(stringResource(tab.label)) },
                        selectedContentColor = MaterialTheme.colorScheme.secondary,
                        unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            when (state.tab) {
                TabLaporan.BUAT -> BuatTab(state, viewModel)
                TabLaporan.FILE -> FileTab(state, viewModel, onBuka)
            }
        }
    }
}

@get:DrawableRes
private val JenisLaporan?.icon: Int
    get() = when (this) {
        JenisLaporan.PRESENSI -> R.drawable.ic_check_circle
        JenisLaporan.IURAN -> R.drawable.ic_credit_card
        JenisLaporan.STATISTIK -> R.drawable.ic_bar_chart
        null -> R.drawable.ic_description
    }

// --- Tab Buat Laporan ---

@Composable
private fun BuatTab(state: ReportUiState, viewModel: ReportViewModel) {
    var showRentang by rememberSaveable { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val lebar = Modifier.padding(horizontal = 16.dp)
        JudulBagian(stringResource(R.string.laporan_jenis_laporan), lebar)
        Column(
            lebar.selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            JenisLaporan.entries.forEach { jenis ->
                KartuJenis(jenis, jenis == state.jenis) { viewModel.pilihJenis(jenis) }
            }
        }

        JudulBagian(stringResource(R.string.umum_periode), lebar)
        ChipRow {
            PeriodeCepat.entries.forEach {
                SelectChip(stringResource(it.label), it == state.periode) {
                    viewModel.pilihPeriode(it)
                }
            }
            val kustom = state.kustom.takeIf { state.periode == null }
            SelectChip(
                kustom?.let { formatRentangRingkas(it.dari, it.sampai) }
                    ?: stringResource(R.string.laporan_pilih_tanggal),
                selected = kustom != null,
            ) { showRentang = true }
        }

        if (state.jenis == JenisLaporan.STATISTIK) {
            JudulBagian(stringResource(R.string.umum_jenis_pertandingan), lebar)
            ChipRow {
                PilihanChip(
                    label = state.jenisMatch?.label ?: stringResource(R.string.umum_semua_jenis),
                    labelSemua = stringResource(R.string.umum_semua_jenis),
                    pilihan = JenisMatch.entries,
                    selected = state.jenisMatch,
                    teks = JenisMatch::label,
                    onSelect = viewModel::pilihJenisMatch,
                )
            }
        }

        JudulBagian(stringResource(R.string.laporan_pratinjau), lebar)
        Column(lebar, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            when {
                state.laporan != null -> Pratinjau(state.laporan, viewModel::muatLaporan)
                state.error != null ->
                    ErrorState(state.error, viewModel::muatLaporan, Modifier.fillMaxWidth())
                else -> Skeleton(Modifier.fillMaxWidth().height(140.dp))
            }
            LoadingButton(
                stringResource(R.string.laporan_ekspor_ke_csv),
                isLoading = state.isMengekspor,
                enabled = state.laporan != null,
                onClick = viewModel::ekspor,
            )
        }
    }

    if (showRentang) {
        RentangTanggalDialog(
            dari = state.kustom?.dari,
            sampai = state.kustom?.sampai,
            onDismiss = { showRentang = false },
            onPilih = { dari, sampai ->
                showRentang = false
                viewModel.pilihRentang(dari, sampai)
            },
        )
    }
}

@Composable
private fun JudulBagian(teks: String, modifier: Modifier) = Text(
    teks,
    style = MaterialTheme.typography.titleMedium,
    modifier = modifier.semantics { heading() },
)

@Composable
private fun KartuJenis(jenis: JenisLaporan, selected: Boolean, onClick: () -> Unit) {
    val warna = MaterialTheme.colorScheme
    Card(
        colors = if (selected) {
            CardDefaults.cardColors(warna.primaryContainer, warna.onPrimaryContainer)
        } else {
            CardDefaults.cardColors(containerColor = warna.surfaceContainerHigh)
        },
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .selectable(selected, role = Role.RadioButton, onClick = onClick)
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(jenis.icon), contentDescription = null)
            Column(Modifier.weight(1f)) {
                Text(jenis.label, style = MaterialTheme.typography.titleMedium)
                Text(
                    when (jenis) {
                        JenisLaporan.PRESENSI -> stringResource(
                            R.string.laporan_kehadiran_latihan_per_anggota,
                        )
                        JenisLaporan.IURAN -> stringResource(
                            R.string.laporan_status_pembayaran_per_tagihan,
                        )
                        JenisLaporan.STATISTIK -> stringResource(
                            R.string.laporan_rata_rata_statistik_per_pemain,
                        )
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            RadioButton(selected = selected, onClick = null)
        }
    }
}

@Composable
private fun Pratinjau(laporan: Laporan, onMuatUlang: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text(
                NamaLaporan(laporan.jenis, laporan.dari, laporan.sampai).judul,
                style = MaterialTheme.typography.titleMedium,
            )
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            laporan.tabel.ringkasan.forEach { BarisNominal(it.namaTampil, it.nilaiTampil) }
            BarisNominal(
                stringResource(R.string.laporan_jumlah_baris_data),
                "${laporan.tabel.baris.size}",
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.laporan_data_per, laporan.diambilPada.formatWaktu()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                LinkButton(stringResource(R.string.laporan_muat_ulang), onMuatUlang)
            }
        }
    }
}

// --- Tab File Laporan ---

@Composable
private fun FileTab(state: ReportUiState, viewModel: ReportViewModel, onBuka: (String) -> Unit) {
    val context = LocalContext.current
    var namaDihapus by rememberSaveable { mutableStateOf<String?>(null) }
    val penuh = Modifier.fillMaxSize()

    when {
        state.errorFile != null -> ErrorState(state.errorFile, viewModel::muatUlangFile, penuh)
        state.files == null -> LoadingState(penuh)
        state.files.isEmpty() -> EmptyState(
            stringResource(R.string.laporan_belum_ada_file_laporan),
            penuh,
        )
        else -> LazyColumn(penuh, contentPadding = PaddingValues(vertical = 8.dp)) {
            items(state.files, key = { it.nama }) { file ->
                FileRow(
                    file = file,
                    onBuka = { onBuka(file.nama) },
                    onBagikan = {
                        if (!context.bagikanLaporan(file.file)) viewModel.onGagalBagikan()
                    },
                    onHapus = { namaDihapus = file.nama },
                )
                HorizontalDivider()
            }
        }
    }

    namaDihapus?.let { nama ->
        AlertDialog(
            onDismissRequest = { namaDihapus = null },
            title = { Text(stringResource(R.string.laporan_hapus_tanya, nama)) },
            text = { Text(stringResource(R.string.laporan_file_akan_dihapus_dari_perangkat)) },
            confirmButton = {
                LinkButton(stringResource(R.string.umum_hapus), onClick = {
                    namaDihapus = null
                    viewModel.hapus(nama)
                })
            },
            dismissButton = {
                LinkButton(stringResource(R.string.umum_batal), onClick = { namaDihapus = null })
            },
        )
    }
}

@Composable
private fun FileRow(
    file: FileLaporan,
    onBuka: () -> Unit,
    onBagikan: () -> Unit,
    onHapus: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    @Composable
    fun Item(teks: String, onClick: () -> Unit) = DropdownMenuItem(
        text = { Text(teks) },
        onClick = {
            expanded = false
            onClick()
        },
    )

    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onBuka)
            .padding(start = 16.dp, top = 12.dp, end = 4.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painterResource(file.keterangan?.jenis.icon),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(28.dp),
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(file.judul, style = MaterialTheme.typography.titleSmall)
            Text(
                "${file.dibuat.formatWaktu()} · ${formatUkuran(file.ukuran)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Box {
            IconButton(onClick = { expanded = true }) {
                Icon(
                    painterResource(R.drawable.ic_more_vert),
                    contentDescription = stringResource(R.string.laporan_menu, file.judul),
                )
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                Item(stringResource(R.string.umum_buka), onBuka)
                Item(stringResource(R.string.laporan_bagikan), onBagikan)
                Item(stringResource(R.string.umum_hapus), onHapus)
            }
        }
    }
}

/** @return false kalau filenya sudah tidak ada atau tidak ada aplikasi tujuan. */
private fun Context.bagikanLaporan(file: File): Boolean {
    if (!file.exists()) return false
    val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
    val kirim = Intent(Intent.ACTION_SEND)
        .setType("text/csv")
        .putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    // Izin baca lewat chooser mengikuti clipData, bukan EXTRA_STREAM.
    kirim.clipData = ClipData.newRawUri(file.name, uri)
    return try {
        startActivity(Intent.createChooser(kirim, getString(R.string.laporan_bagikan_laporan)))
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}
