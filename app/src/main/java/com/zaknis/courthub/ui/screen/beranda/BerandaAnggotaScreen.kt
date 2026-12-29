package com.zaknis.courthub.ui.screen.beranda

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.zaknis.courthub.R
import com.zaknis.courthub.data.local.Role
import com.zaknis.courthub.data.model.IuranBelumLunas
import com.zaknis.courthub.data.model.KehadiranSaya
import com.zaknis.courthub.data.model.SesiTerbuka
import com.zaknis.courthub.data.model.StatistikSaya
import com.zaknis.courthub.data.model.StatusBayar
import com.zaknis.courthub.data.model.selain
import com.zaknis.courthub.ui.component.LabelBadge
import com.zaknis.courthub.ui.component.Nada
import com.zaknis.courthub.ui.component.PersentaseLingkaran
import com.zaknis.courthub.ui.screen.attendance.StatusPresensiBadge
import com.zaknis.courthub.ui.screen.attendance.warnaPersentase
import com.zaknis.courthub.ui.screen.fee.StatusBayarBadge
import com.zaknis.courthub.ui.screen.fee.WarnaBadge
import com.zaknis.courthub.util.Pemuatan
import com.zaknis.courthub.util.formatAngka
import com.zaknis.courthub.util.formatRupiah
import com.zaknis.courthub.util.formatTanggal
import com.zaknis.courthub.util.hariIniWib

@Composable
fun BerandaAnggotaScreen(
    onJadwal: () -> Unit,
    onDetailJadwal: (id: Int) -> Unit,
    onPresensi: () -> Unit,
    onPertandingan: () -> Unit,
    onDetailPertandingan: (id: Int) -> Unit,
    onStatistik: () -> Unit,
    onLeaderboard: () -> Unit,
    onIuran: () -> Unit,
    onEvaluasiAi: (userId: Int) -> Unit,
    onNotifikasi: () -> Unit,
    onPengaturanNotifikasi: () -> Unit,
    onProfil: () -> Unit,
    onGantiPassword: () -> Unit,
    onLoggedOut: () -> Unit,
    viewModel: BerandaViewModel = viewModel(factory = BerandaViewModel.Factory),
    dashboardViewModel: DashboardAnggotaViewModel =
        viewModel(factory = DashboardAnggotaViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val dashboard by dashboardViewModel.dashboard.collectAsStateWithLifecycle()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { dashboardViewModel.muat(Pemuatan.DIAM) }

    BerandaContent(
        viewModel = viewModel,
        role = Role.ANGGOTA,
        menu = listOf(
            MenuBeranda(
                stringResource(R.string.umum_profil),
                R.drawable.ic_person,
                Nada.UNGU,
                onProfil,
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
                stringResource(R.string.umum_statistik_saya),
                R.drawable.ic_bar_chart,
                Nada.ORANYE,
                onStatistik,
            ),
            MenuBeranda(
                stringResource(R.string.umum_leaderboard_tim),
                R.drawable.ic_leaderboard,
                Nada.KUNING,
                onLeaderboard,
            ),
            MenuBeranda(
                stringResource(R.string.umum_iuran_saya),
                R.drawable.ic_credit_card,
                Nada.KUNING,
                onIuran,
            ),
            MenuBeranda(
                stringResource(R.string.umum_evaluasi_ai),
                R.drawable.ic_sparkle,
                Nada.UNGU,
            ) { state.userId?.let(onEvaluasiAi) },
        ),
        dashboard = dashboard,
        onMuat = dashboardViewModel::muat,
        onNotifikasi = onNotifikasi,
        onPengaturanNotifikasi = onPengaturanNotifikasi,
        onProfil = onProfil,
        onGantiPassword = onGantiPassword,
        onLoggedOut = onLoggedOut,
        utama = {
            val latihan = dashboard.data?.latihan
            val sesi = dashboard.data?.sesiTerbuka
            sesi.selain(latihan)?.let {
                KartuDashboard(
                    stringResource(R.string.beranda_sesi_presensi_terbuka),
                    R.drawable.ic_qr_code,
                    Nada.ORANYE,
                    onPresensi,
                    isMenonjol = true,
                ) {
                    LatihanInfo(it.latihan) { PresensiSaya(it, onPresensi) }
                }
            }
            KartuLatihanUtama(
                onClick = { if (latihan == null) onJadwal() else onDetailJadwal(latihan.id) },
            ) {
                IsiKartu(dashboard, tinggi = 72.dp) { data ->
                    LatihanInfo(data.latihan, isUtama = true) {
                        if (sesi != null && sesi.latihan.id == data.latihan?.id) {
                            PresensiSaya(sesi, onPresensi)
                        }
                    }
                }
            }
        },
    ) {
        KartuDashboard(
            stringResource(R.string.umum_kehadiran_saya),
            R.drawable.ic_check_circle,
            Nada.HIJAU,
            onPresensi,
        ) {
            IsiKartu(dashboard, tinggi = 88.dp) { Kehadiran(it.kehadiran) }
        }
        KartuDashboard(
            stringResource(R.string.beranda_statistik_saya),
            R.drawable.ic_bar_chart,
            Nada.ORANYE,
            onStatistik,
        ) {
            IsiKartu(dashboard, tinggi = 48.dp) { Statistik(it.statistik) }
        }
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
                    // Hijau yang sama dengan "Lunas".
                    if (match.sayaDiRoster) WarnaBadge(
                        stringResource(R.string.beranda_kamu_masuk_roster),
                        StatusBayar.LUNAS,
                    )
                }
            }
        }
        KartuDashboard(
            stringResource(R.string.beranda_iuran_saya),
            R.drawable.ic_credit_card,
            Nada.KUNING,
            onIuran,
        ) {
            IsiKartu(dashboard, tinggi = 72.dp) { Iuran(it.iuran) }
        }
    }
}

@Composable
private fun PresensiSaya(sesi: SesiTerbuka, onPresensi: () -> Unit) {
    if (sesi.statusSaya == null) {
        TombolKartu(stringResource(R.string.beranda_presensi_sekarang), onPresensi)
        return
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.beranda_presensi_kamu_sudah_tercatat),
            style = MaterialTheme.typography.bodyMedium,
        )
        StatusPresensiBadge(sesi.statusSaya)
    }
}

@Composable
private fun Kehadiran(kehadiran: KehadiranSaya) {
    if (kehadiran.persentase == null) {
        TeksRedup(stringResource(R.string.umum_belum_ada_sesi_presensi_yang))
        return
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PersentaseLingkaran(kehadiran.persentase, warnaPersentase(kehadiran.persentase))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            // Datang terlambat tetap dihitung hadir, sama dengan persentasenya.
            Text(
                stringResource(
                    R.string.beranda_dari_sesi,
                    kehadiran.hadir + kehadiran.terlambat,
                    kehadiran.totalSesi,
                ),
                style = MaterialTheme.typography.titleMedium,
            )
            if (kehadiran.terlambat > 0) TeksRedup(
                stringResource(R.string.beranda_termasuk_terlambat, kehadiran.terlambat),
            )
            TeksRedup(stringResource(R.string.beranda_30_hari_terakhir))
        }
    }
}

@Composable
private fun Statistik(statistik: StatistikSaya?) {
    if (statistik == null) {
        TeksRedup(stringResource(R.string.umum_belum_ada_statistik))
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth()) {
            listOf(
                stringResource(R.string.beranda_ppg) to statistik.ppg,
                stringResource(R.string.beranda_rpg) to statistik.rpg,
                stringResource(R.string.beranda_apg) to statistik.apg,
                stringResource(R.string.umum_eff) to statistik.eff,
            ).forEach { (label, nilai) ->
                Column(
                    Modifier.weight(1f).semantics(mergeDescendants = true) {},
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    AngkaBesar(formatAngka(nilai))
                    TeksRedup(label)
                }
            }
        }
        TeksRedup(stringResource(R.string.beranda_rata_rata_dari_pertandingan, statistik.games))
    }
}

@Composable
private fun Iuran(iuran: IuranBelumLunas) {
    if (iuran.jumlah == 0) {
        TeksRedup(stringResource(R.string.beranda_tidak_ada_iuran_yang_belum))
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        AngkaBesar(formatRupiah(iuran.total))
        TeksRedup(
            stringResource(R.string.beranda_tagihan_belum_lunas, iuran.jumlah) +
                if (iuran.menungguVerifikasi > 0) {
                    stringResource(R.string.beranda_menunggu_verifikasi, iuran.menungguVerifikasi)
                } else {
                    ""
                }
        )
        val tagihan = iuran.terdekat ?: return@Column
        HorizontalDivider(Modifier.padding(vertical = 8.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    "${tagihan.periode} · ${formatRupiah(tagihan.nominal)}",
                    style = MaterialTheme.typography.titleSmall,
                )
                TeksRedup(
                    stringResource(R.string.umum_jatuh_tempo, tagihan.jatuhTempo.formatTanggal()),
                )
                if (tagihan.jatuhTempo < hariIniWib()) {
                    LabelBadge(
                        stringResource(R.string.beranda_lewat_jatuh_tempo),
                        MaterialTheme.colorScheme.errorContainer,
                        MaterialTheme.colorScheme.onErrorContainer,
                    )
                }
            }
            StatusBayarBadge(tagihan.status)
        }
    }
}
