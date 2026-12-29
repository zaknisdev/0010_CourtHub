package com.zaknis.courthub.ui.screen.attendance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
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
import com.zaknis.courthub.data.model.RiwayatPresensi
import com.zaknis.courthub.data.model.StatusPresensi
import com.zaknis.courthub.data.repository.RiwayatSaya
import com.zaknis.courthub.ui.component.BackTopBar
import com.zaknis.courthub.ui.component.ErrorState
import com.zaknis.courthub.ui.component.LoadingState
import com.zaknis.courthub.ui.component.MuatSaatDekatBawah
import com.zaknis.courthub.ui.component.isiDaftar
import com.zaknis.courthub.util.Pemuatan
import com.zaknis.courthub.util.formatJam
import com.zaknis.courthub.util.formatRentang

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttendanceHomeScreen(
    onBack: () -> Unit,
    onScan: () -> Unit,
    onPesan: (String) -> Unit,
    viewModel: AttendanceHomeViewModel = viewModel(factory = AttendanceHomeViewModel.Factory),
    kodeViewModel: KirimKodeViewModel = viewModel(factory = KirimKodeViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val riwayat by viewModel.riwayat.collectAsStateWithLifecycle()
    val kode by kodeViewModel.uiState.collectAsStateWithLifecycle()
    var showKode by rememberSaveable { mutableStateOf(false) }

    LifecycleEventEffect(Lifecycle.Event.ON_START) { viewModel.onTampil() }
    LaunchedEffect(state.pesan) {
        state.pesan?.let {
            onPesan(it)
            viewModel.onPesanTampil()
        }
    }
    LaunchedEffect(kode.hasil) {
        if (kode.hasil != null) {
            showKode = false
            viewModel.onTampil()
        }
    }

    Scaffold(
        topBar = { BackTopBar(stringResource(R.string.presensi_saya), onBack) },
    ) { innerPadding ->
        val listState = rememberLazyListState()
        MuatSaatDekatBawah(
            listState = listState,
            pemuatan = riwayat.pemuatan,
            isGagal = riwayat.errorBerikutnya != null,
            onMuat = viewModel::muatRiwayatBerikutnya,
        )
        PullToRefreshBox(
            isRefreshing = riwayat.pemuatan == Pemuatan.SEGARKAN,
            onRefresh = viewModel::segarkan,
            modifier = Modifier.fillMaxSize().padding(innerPadding),
        ) {
            val pesanKosong = stringResource(R.string.presensi_belum_ada_riwayat_presensi)
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                item(key = "sesi") {
                    KartuSesiAktif(
                        state = state,
                        onScan = onScan,
                        onKode = {
                            kodeViewModel.reset()
                            showKode = true
                        },
                        onIzin = viewModel::bukaIzin,
                        onCobaLagi = viewModel::muatSesi,
                    )
                }
                state.riwayat?.let { item(key = "kehadiran") { KartuKehadiran(it) } }
                item(key = "judul") {
                    Text(
                        stringResource(R.string.presensi_riwayat_presensi),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.semantics { heading() },
                    )
                }
                isiDaftar(
                    state = riwayat,
                    kunci = { it.id },
                    pesanKosong = pesanKosong,
                    onCobaLagi = viewModel::muatRiwayatLagi,
                    onMuatBerikutnya = viewModel::muatRiwayatBerikutnya,
                ) { RiwayatRow(it) }
            }
        }
    }

    if (showKode) {
        KodeDialog(kode, kodeViewModel::kirim, onDismiss = { showKode = false })
    }
    kode.hasil?.let { HasilDialog(it, kodeViewModel::reset) }
    state.izin?.let { izin ->
        StatusSheet(
            judul = stringResource(R.string.presensi_ajukan_izin_sakit),
            keterangan = null,
            pilihan = listOf(StatusPresensi.IZIN, StatusPresensi.SAKIT),
            statusAwal = null,
            alasanAwal = null,
            tombol = stringResource(R.string.umum_kirim),
            isMengirim = izin.isMengirim,
            error = izin.error,
            validasiAlasan = ::validasiAlasanIzin,
            onDismiss = viewModel::tutupIzin,
            onKirim = viewModel::kirimIzin,
        )
    }
}

@Composable
private fun KartuSesiAktif(
    state: AttendanceHomeUiState,
    onScan: () -> Unit,
    onKode: () -> Unit,
    onIzin: (sessionId: Int) -> Unit,
    onCobaLagi: () -> Unit,
) {
    Kartu {
        Text(
            stringResource(R.string.presensi_sesi_hari_ini),
            style = MaterialTheme.typography.titleSmall,
        )
        val dimuat = state.sesiAktif
        val aktif = dimuat?.aktif
        when {
            state.errorSesi != null ->
                ErrorState(state.errorSesi, onCobaLagi, Modifier.fillMaxWidth())
            dimuat == null -> LoadingState(Modifier.fillMaxWidth())
            aktif == null -> Text(
                stringResource(R.string.presensi_tidak_ada_sesi_presensi_yang),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            else -> {
                JadwalSesiInfo(aktif.sesi.jadwal)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.presensi_status_saya))
                    if (aktif.statusSaya == null) {
                        Text(
                            stringResource(R.string.presensi_belum_presensi),
                            fontWeight = FontWeight.SemiBold,
                        )
                    } else {
                        StatusPresensiBadge(aktif.statusSaya)
                    }
                }
                if (aktif.statusSaya == null) {
                    val ukuran = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    Button(onScan, ukuran) {
                        Icon(painterResource(R.drawable.ic_qr_code), null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.presensi_scan_qr))
                    }
                    OutlinedButton(onKode, ukuran) {
                        Text(stringResource(R.string.presensi_masukkan_kode))
                    }
                    OutlinedButton(
                        { onIzin(aktif.sesi.id) },
                        ukuran,
                    ) { Text(stringResource(R.string.presensi_ajukan_izin_sakit)) }
                }
            }
        }
    }
}

@Composable
private fun KartuKehadiran(riwayat: RiwayatSaya) {
    Kartu {
        Column {
            Text(
                stringResource(R.string.umum_kehadiran_saya),
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                formatRentang(riwayat.dari, riwayat.sampai),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        PersentaseBar(riwayat.kehadiran.persentase)
        RingkasanChips(riwayat.kehadiran.ringkasan)
    }
}

@Composable
private fun Kartu(isi: @Composable ColumnScope.() -> Unit) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = isi,
        )
    }
}

@Composable
private fun RiwayatRow(riwayat: RiwayatPresensi) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                JadwalSesiInfo(riwayat.jadwal)
                riwayat.alasan?.let {
                    Text(
                        stringResource(R.string.presensi_alasan, it),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                StatusPresensiBadge(riwayat.status)
                if (riwayat.status.isDatang) {
                    Text(
                        riwayat.waktu.toLocalTime().formatJam(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        HorizontalDivider()
    }
}
