package com.zaknis.courthub.ui.screen.beranda

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zaknis.courthub.R
import com.zaknis.courthub.data.local.Role
import com.zaknis.courthub.data.model.DashboardPengurus
import com.zaknis.courthub.data.model.MAKS_ROSTER
import com.zaknis.courthub.data.model.StatusBayar
import com.zaknis.courthub.data.model.selain
import com.zaknis.courthub.ui.component.LabelBadge
import com.zaknis.courthub.ui.component.LoadingButton
import com.zaknis.courthub.ui.component.Nada
import com.zaknis.courthub.ui.screen.fee.WarnaBadge
import com.zaknis.courthub.util.Pemuatan
import com.zaknis.courthub.util.formatPersen
import com.zaknis.courthub.util.formatRupiah
import com.zaknis.courthub.util.hariIniWib

@Composable
fun BerandaPengurusScreen(
    onAnggota: () -> Unit,
    onPendaftar: () -> Unit,
    onJadwal: () -> Unit,
    onDetailJadwal: (id: Int) -> Unit,
    onPresensi: () -> Unit,
    onSesi: (id: Int) -> Unit,
    onPertandingan: () -> Unit,
    onDetailPertandingan: (id: Int) -> Unit,
    onStatistik: () -> Unit,
    onIuran: () -> Unit,
    onAnalisisAi: () -> Unit,
    onLaporan: () -> Unit,
    onNotifikasi: () -> Unit,
    onPengaturanNotifikasi: () -> Unit,
    onProfil: () -> Unit,
    onGantiPassword: () -> Unit,
    onLoggedOut: () -> Unit,
    onPesan: (String) -> Unit,
    viewModel: BerandaViewModel = viewModel(factory = BerandaViewModel.Factory),
    dashboardViewModel: DashboardPengurusViewModel =
        viewModel(factory = DashboardPengurusViewModel.Factory),
) {
    val dashboard by dashboardViewModel.dashboard.collectAsStateWithLifecycle()
    val bukaSesi by dashboardViewModel.bukaSesi.collectAsStateWithLifecycle()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { dashboardViewModel.muat(Pemuatan.DIAM) }
    LaunchedEffect(bukaSesi.pesan) {
        bukaSesi.pesan?.let {
            onPesan(it)
            dashboardViewModel.onPesanTampil()
        }
    }
    LaunchedEffect(bukaSesi.idSesi) {
        bukaSesi.idSesi?.let {
            onSesi(it)
            dashboardViewModel.onSesiDibuka()
        }
    }

    BerandaContent(
        viewModel = viewModel,
        role = Role.PENGURUS,
        menu = listOf(
            MenuBeranda(
                stringResource(R.string.umum_anggota),
                R.drawable.ic_group,
                Nada.UNGU,
                onAnggota,
            ),
            MenuBeranda(
                stringResource(R.string.umum_jadwal),
                R.drawable.ic_event,
                Nada.BIRU,
                onJadwal,
            ),
            MenuBeranda(
                stringResource(R.string.umum_presensi),
                R.drawable.ic_check_circle,
                Nada.HIJAU,
                onPresensi,
            ),
            MenuBeranda(
                stringResource(R.string.umum_pertandingan),
                R.drawable.ic_basketball,
                Nada.ORANYE,
                onPertandingan,
            ),
            MenuBeranda(
                stringResource(R.string.umum_statistik),
                R.drawable.ic_bar_chart,
                Nada.ORANYE,
                onStatistik,
            ),
            MenuBeranda(
                stringResource(R.string.umum_iuran),
                R.drawable.ic_credit_card,
                Nada.KUNING,
                onIuran,
            ),
            MenuBeranda(
                stringResource(R.string.umum_analisis_ai),
                R.drawable.ic_sparkle,
                Nada.UNGU,
                onAnalisisAi,
            ),
            MenuBeranda(
                stringResource(R.string.umum_laporan),
                R.drawable.ic_description,
                Nada.HIJAU,
                onLaporan,
            ),
        ),
        dashboard = dashboard,
        onMuat = dashboardViewModel::muat,
        onNotifikasi = onNotifikasi,
        onPengaturanNotifikasi = onPengaturanNotifikasi,
        onProfil = onProfil,
        onGantiPassword = onGantiPassword,
        onLoggedOut = onLoggedOut,
        utama = {
            KartuLatihan(
                state = dashboard,
                isMembukaSesi = bukaSesi.isMembuka,
                onJadwal = onJadwal,
                onDetailJadwal = onDetailJadwal,
                onBukaSesi = dashboardViewModel::bukaSesi,
                onSesi = onSesi,
            )
        },
    ) {
        BarisAngka(dashboard, onAnggota, onPendaftar, onPresensi, onPertandingan, onIuran)
        val pertandingan = dashboard.data?.pertandingan
        KartuDashboard(
            stringResource(R.string.beranda_pertandingan_berikutnya),
            R.drawable.ic_basketball,
            Nada.ORANYE,
            onClick = {
                if (pertandingan == null) {
                    onPertandingan()
                } else {
                    onDetailPertandingan(pertandingan.id)
                }
            },
        ) {
            IsiKartu(dashboard, tinggi = 72.dp) {
                PertandinganInfo(it.pertandingan) { match ->
                    LabelBadge(
                        stringResource(R.string.umum_roster, match.jumlahRoster, MAKS_ROSTER),
                        MaterialTheme.colorScheme.surfaceVariant,
                        MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun BarisAngka(
    state: DashboardState<DashboardPengurus>,
    onAnggota: () -> Unit,
    onPendaftar: () -> Unit,
    onPresensi: () -> Unit,
    onPertandingan: () -> Unit,
    onIuran: () -> Unit,
) {
    @Composable
    fun Baris(kiri: @Composable (Modifier) -> Unit, kanan: @Composable (Modifier) -> Unit) = Row(
        Modifier.height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val sama = Modifier.weight(1f).fillMaxHeight()
        kiri(sama)
        kanan(sama)
    }

    Baris(
        kiri = { modifier ->
            KartuDashboard(
                stringResource(R.string.beranda_anggota_aktif),
                R.drawable.ic_group,
                Nada.UNGU,
                onAnggota,
                modifier,
                isSempit = true,
            ) {
                IsiKartu(state, tinggi = 28.dp) {
                    Column {
                        AngkaBesar("${it.anggotaAktif}")
                        if (it.pendaftarMenunggu > 0) {
                            SuggestionChip(
                                onClick = onPendaftar,
                                label = {
                                    Text(
                                        stringResource(
                                            R.string.beranda_pendaftar,
                                            it.pendaftarMenunggu,
                                        ),
                                    )
                                },
                            )
                        }
                    }
                }
            }
        },
        kanan = { modifier ->
            KartuDashboard(
                stringResource(R.string.beranda_rata_rata_kehadiran),
                R.drawable.ic_check_circle,
                Nada.HIJAU,
                onPresensi,
                modifier,
                isSempit = true,
            ) {
                IsiKartu(state, tinggi = 28.dp) {
                    Column {
                        AngkaBesar(formatPersen(it.rataKehadiran))
                        TeksRedup(stringResource(R.string.umum_bulan_ini))
                    }
                }
            }
        },
    )
    Baris(
        kiri = { modifier ->
            KartuDashboard(
                stringResource(R.string.beranda_rekor),
                R.drawable.ic_leaderboard,
                Nada.ORANYE,
                onPertandingan,
                modifier,
                isSempit = true,
            ) {
                IsiKartu(state, tinggi = 28.dp) {
                    Column {
                        AngkaBesar("${it.menang}–${it.kalah}")
                        TeksRedup(stringResource(R.string.beranda_menang_kalah))
                    }
                }
            }
        },
        kanan = { modifier ->
            KartuDashboard(
                stringResource(R.string.beranda_tunggakan_iuran),
                R.drawable.ic_credit_card,
                Nada.KUNING,
                onIuran,
                modifier,
                isSempit = true,
            ) {
                IsiKartu(state, tinggi = 28.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        AngkaBesar(formatRupiah(it.totalTunggakan))
                        TeksRedup(stringResource(R.string.beranda_penunggak, it.jumlahPenunggak))
                        if (it.menungguVerifikasi > 0) {
                            WarnaBadge(
                                stringResource(
                                    R.string.umum_menunggu_verifikasi,
                                    it.menungguVerifikasi,
                                ),
                                StatusBayar.MENUNGGU_VERIFIKASI,
                            )
                        }
                    }
                }
            }
        },
    )
}

@Composable
private fun KartuLatihan(
    state: DashboardState<DashboardPengurus>,
    isMembukaSesi: Boolean,
    onJadwal: () -> Unit,
    onDetailJadwal: (id: Int) -> Unit,
    onBukaSesi: (scheduleId: Int) -> Unit,
    onSesi: (id: Int) -> Unit,
) {
    val latihan = state.data?.latihan
    val sesi = state.data?.sesiTerbuka
    sesi.selain(latihan)?.let {
        KartuDashboard(
            stringResource(R.string.beranda_sesi_presensi_terbuka),
            R.drawable.ic_qr_code,
            Nada.ORANYE,
            onClick = { onSesi(it.id) },
            isMenonjol = true,
        ) {
            LatihanInfo(it.latihan) {
                TombolKartu(
                    stringResource(R.string.beranda_lihat_sesi),
                    onClick = { onSesi(it.id) },
                )
            }
        }
    }
    KartuLatihanUtama(
        onClick = { if (latihan == null) onJadwal() else onDetailJadwal(latihan.id) },
    ) {
        IsiKartu(state, tinggi = 72.dp) { data ->
            LatihanInfo(data.latihan, isUtama = true) {
                if (data.bisaBukaSesi(hariIniWib())) {
                    LoadingButton(
                        stringResource(R.string.umum_buka_sesi_presensi),
                        isLoading = isMembukaSesi,
                        onClick = { data.latihan?.let { onBukaSesi(it.id) } },
                    )
                } else if (sesi != null && sesi.latihan.id == data.latihan?.id) {
                    TombolKartuTipis(
                        stringResource(R.string.beranda_lihat_sesi),
                        onClick = { onSesi(sesi.id) },
                    )
                }
            }
        }
    }
}
