package com.zaknis.courthub.ui.screen.attendance

import android.content.ClipData
import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.toClipEntry
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zaknis.courthub.R
import com.zaknis.courthub.data.model.DetailSesi
import com.zaknis.courthub.data.model.Presensi
import com.zaknis.courthub.data.model.StatusPresensi
import com.zaknis.courthub.ui.component.BackTopBar
import com.zaknis.courthub.ui.component.EmptyState
import com.zaknis.courthub.ui.component.ErrorBanner
import com.zaknis.courthub.ui.component.ErrorState
import com.zaknis.courthub.ui.component.LinkButton
import com.zaknis.courthub.ui.component.LoadingButton
import com.zaknis.courthub.ui.component.LoadingState
import com.zaknis.courthub.ui.theme.Neutral950
import com.zaknis.courthub.ui.theme.OrangeDeep
import com.zaknis.courthub.util.formatJam
import kotlinx.coroutines.launch

private enum class TabSesi { SUDAH, BELUM }

@Composable
fun SessionScreen(
    onBack: () -> Unit,
    onPesan: (String) -> Unit,
    viewModel: SessionViewModel = viewModel(factory = SessionViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var showTutup by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(lifecycle, viewModel) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) { viewModel.pantau() }
    }
    LaunchedEffect(state.pesan) {
        state.pesan?.let {
            onPesan(it)
            viewModel.onPesanTampil()
        }
    }

    val detail = state.detail
    val isTerbuka = detail?.sesi?.isTerbuka == true
    Scaffold(
        topBar = { BackTopBar(stringResource(R.string.presensi_sesi_presensi), onBack) },
        bottomBar = {
            if (isTerbuka) {
                Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
                    Box(Modifier.navigationBarsPadding().padding(16.dp, 12.dp)) {
                        LoadingButton(
                            stringResource(R.string.presensi_tutup_sesi),
                            state.isMenutup,
                            { showTutup = true },
                        )
                    }
                }
            }
        },
        // Layar tidak boleh mati selagi QR sedang dipindai bergantian.
        modifier = if (isTerbuka) Modifier.keepScreenOn() else Modifier,
    ) { innerPadding ->
        val ukuran = Modifier.fillMaxSize().padding(innerPadding)
        val error = state.error
        when {
            detail != null -> IsiSesi(detail, state.gagalPerbarui, viewModel, onPesan, ukuran)
            error != null -> ErrorState(error, viewModel::cobaLagi, ukuran)
            else -> LoadingState(ukuran)
        }
    }

    val alasanWajib = stringResource(R.string.presensi_alasan_wajib_diisi)
    state.koreksi?.let { target ->
        key(target.orang.userId) {
            StatusSheet(
                judul = stringResource(
                    if (target.presensi == null) {
                        R.string.presensi_catat_presensi
                    } else {
                        R.string.presensi_koreksi_status
                    },
                ),
                keterangan = "${target.orang.nama} · ${target.orang.nim}",
                pilihan = StatusPresensi.entries,
                statusAwal = target.presensi?.status,
                alasanAwal = target.presensi?.alasan,
                tombol = stringResource(R.string.umum_simpan),
                isMengirim = target.isMengirim,
                error = target.error,
                validasiAlasan = { if (it.isEmpty()) alasanWajib else null },
                onDismiss = viewModel::tutupKoreksi,
                onKirim = viewModel::simpanKoreksi,
            )
        }
    }
    if (showTutup) {
        AlertDialog(
            onDismissRequest = { showTutup = false },
            title = { Text(stringResource(R.string.presensi_tutup_sesi_presensi_tanya)) },
            text = { Text(stringResource(R.string.presensi_anggota_yang_belum_presensi_akan)) },
            confirmButton = {
                LinkButton(stringResource(R.string.presensi_tutup_sesi), onClick = {
                    showTutup = false
                    viewModel.tutupSesi()
                })
            },
            dismissButton = {
                LinkButton(stringResource(R.string.umum_batal), onClick = { showTutup = false })
            },
        )
    }
    state.hasilTutup?.let { ringkasan ->
        AlertDialog(
            onDismissRequest = viewModel::onHasilTutupDilihat,
            title = { Text(stringResource(R.string.presensi_sesi_ditutup)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.presensi_total_anggota, ringkasan.total))
                    RingkasanChips(ringkasan)
                }
            },
            confirmButton = {
                LinkButton(
                    stringResource(R.string.umum_selesai),
                    onClick = viewModel::onHasilTutupDilihat,
                )
            },
        )
    }
}

@Composable
private fun IsiSesi(
    detail: DetailSesi,
    gagalPerbarui: Boolean,
    viewModel: SessionViewModel,
    onPesan: (String) -> Unit,
    modifier: Modifier,
) {
    var tab by rememberSaveable { mutableStateOf(TabSesi.SUDAH) }
    val sesi = detail.sesi
    val tampil = if (sesi.isTerbuka) tab else TabSesi.SUDAH

    LazyColumn(modifier, contentPadding = PaddingValues(vertical = 16.dp)) {
        item {
            Column(
                Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    JadwalSesiInfo(sesi.jadwal, Modifier.weight(1f))
                    SesiBadge(sesi.isTerbuka)
                }
                detail.kode?.let { KartuQr(it.kode, it.qrText, onPesan) }
                RingkasanChips(detail.ringkasan)
                if (gagalPerbarui) {
                    ErrorBanner(
                        stringResource(R.string.presensi_data_belum_diperbarui_periksa_koneksi),
                    )
                }
            }
        }
        item {
            if (sesi.isTerbuka) {
                PrimaryTabRow(tampil.ordinal, Modifier.padding(top = 8.dp)) {
                    Tab(
                        selected = tampil == TabSesi.SUDAH,
                        onClick = { tab = TabSesi.SUDAH },
                        text = {
                            Text(
                                stringResource(
                                    R.string.presensi_sudah_presensi,
                                    detail.presensi.size,
                                ),
                            )
                        },
                        unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Tab(
                        selected = tampil == TabSesi.BELUM,
                        onClick = { tab = TabSesi.BELUM },
                        text = {
                            Text(
                                stringResource(
                                    R.string.presensi_belum_presensi_2,
                                    detail.belumPresensi.size,
                                ),
                            )
                        },
                        unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                HorizontalDivider(Modifier.padding(top = 16.dp))
            }
        }
        when (tampil) {
            TabSesi.SUDAH -> {
                if (detail.presensi.isEmpty()) {
                    item {
                        EmptyState(
                            stringResource(R.string.presensi_belum_ada_yang_presensi),
                            Modifier.fillMaxWidth(),
                        )
                    }
                }
                items(detail.presensi, key = { "p${it.id}" }) { presensi ->
                    PresensiRow(presensi) { viewModel.bukaKoreksi(presensi.orang, presensi) }
                }
            }
            TabSesi.BELUM -> {
                if (detail.belumPresensi.isEmpty()) {
                    item {
                        EmptyState(
                            stringResource(R.string.presensi_semua_anggota_sudah_presensi),
                            Modifier.fillMaxWidth(),
                        )
                    }
                }
                items(detail.belumPresensi, key = { "b${it.userId}" }) { orang ->
                    OrangRow(orang, Modifier.clickable(
                        onClickLabel = stringResource(R.string.presensi_catat_presensi),
                    ) {
                        viewModel.bukaKoreksi(orang, null)
                    })
                }
            }
        }
    }
}

@Composable
private fun PresensiRow(presensi: Presensi, onClick: () -> Unit) {
    OrangRow(
        orang = presensi.orang,
        modifier = Modifier.clickable(
            onClickLabel = stringResource(R.string.presensi_koreksi_status),
            onClick = onClick,
        ),
        bawah = {
            presensi.alasan?.let {
                Text(it, style = MaterialTheme.typography.bodySmall)
            }
        },
        kanan = {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                StatusPresensiBadge(presensi.status)
                Text(
                    presensi.waktu.toLocalTime().formatJam(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
    )
}

/** Selalu berlatar putih, juga di mode gelap, supaya QR terbaca kamera. */
@Composable
private fun KartuQr(kode: String, qrText: String, onPesan: (String) -> Unit) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val labelKode = stringResource(R.string.presensi_kode_presensi)
    val pesanDisalin = stringResource(R.string.presensi_kode_disalin)

    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White, contentColor = Neutral950),
        border = CardDefaults.outlinedCardBorder(),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            QrImage(qrText, Modifier.size(260.dp))
            Text(
                kode,
                style = MaterialTheme.typography.displaySmall,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                letterSpacing = 6.sp,
            )
            TextButton(
                onClick = {
                    scope.launch {
                        val clip = ClipData.newPlainText(labelKode, kode)
                        clipboard.setClipEntry(clip.toClipEntry())
                        // Mulai Android 13, sistem sudah menampilkan pemberitahuannya sendiri.
                        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                            onPesan(pesanDisalin)
                        }
                    }
                },
                colors = ButtonDefaults.textButtonColors(contentColor = OrangeDeep),
            ) {
                Icon(painterResource(R.drawable.ic_copy), null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.presensi_salin_kode))
            }
        }
    }
}
