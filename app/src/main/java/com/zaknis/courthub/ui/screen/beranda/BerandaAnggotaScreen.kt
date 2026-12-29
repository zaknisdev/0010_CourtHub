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
            MenuBeranda("Profil", R.drawable.ic_person, onProfil),
            MenuBeranda("Jadwal", R.drawable.ic_event, onJadwal),
            MenuBeranda("Presensi", R.drawable.ic_check_circle, onPresensi),
            MenuBeranda("Pertandingan", R.drawable.ic_basketball, onPertandingan),
            MenuBeranda("Statistik Saya", R.drawable.ic_bar_chart, onStatistik),
            MenuBeranda("Leaderboard Tim", R.drawable.ic_leaderboard, onLeaderboard),
            MenuBeranda("Iuran Saya", R.drawable.ic_credit_card, onIuran),
            MenuBeranda("Evaluasi AI", R.drawable.ic_sparkle) { state.userId?.let(onEvaluasiAi) },
        ),
        dashboard = dashboard,
        onMuat = dashboardViewModel::muat,
        onNotifikasi = onNotifikasi,
        onPengaturanNotifikasi = onPengaturanNotifikasi,
        onProfil = onProfil,
        onGantiPassword = onGantiPassword,
        onLoggedOut = onLoggedOut,
    ) {
        val latihan = dashboard.data?.latihan
        val sesi = dashboard.data?.sesiTerbuka
        sesi.selain(latihan)?.let {
            KartuDashboard("Sesi presensi terbuka", onPresensi, isMenonjol = true) {
                LatihanInfo(it.latihan) { PresensiSaya(it, onPresensi) }
            }
        }
        KartuDashboard(
            "Latihan berikutnya",
            onClick = { if (latihan == null) onJadwal() else onDetailJadwal(latihan.id) },
        ) {
            IsiKartu(dashboard, tinggi = 72.dp) { data ->
                LatihanInfo(data.latihan) {
                    if (sesi != null && sesi.latihan.id == data.latihan?.id) {
                        PresensiSaya(sesi, onPresensi)
                    }
                }
            }
        }
        KartuDashboard("Kehadiran saya", onPresensi) {
            IsiKartu(dashboard, tinggi = 88.dp) { Kehadiran(it.kehadiran) }
        }
        KartuDashboard("Statistik saya", onStatistik) {
            IsiKartu(dashboard, tinggi = 48.dp) { Statistik(it.statistik) }
        }
        val pertandingan = dashboard.data?.pertandingan
        KartuDashboard(
            "Pertandingan berikutnya",
            onClick = {
                if (pertandingan == null) onPertandingan() else onDetailPertandingan(pertandingan.id)
            },
        ) {
            IsiKartu(dashboard, tinggi = 72.dp) {
                PertandinganInfo(it.pertandingan) { match ->
                    // Hijau yang sama dengan "Lunas".
                    if (match.sayaDiRoster) WarnaBadge("Kamu masuk roster", StatusBayar.LUNAS)
                }
            }
        }
        KartuDashboard("Iuran saya", onIuran) {
            IsiKartu(dashboard, tinggi = 72.dp) { Iuran(it.iuran) }
        }
    }
}

@Composable
private fun PresensiSaya(sesi: SesiTerbuka, onPresensi: () -> Unit) {
    if (sesi.statusSaya == null) {
        TombolKartu("Presensi Sekarang", onPresensi)
        return
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Presensi kamu sudah tercatat", style = MaterialTheme.typography.bodyMedium)
        StatusPresensiBadge(sesi.statusSaya)
    }
}

@Composable
private fun Kehadiran(kehadiran: KehadiranSaya) {
    if (kehadiran.persentase == null) {
        TeksRedup("Belum ada sesi presensi yang selesai")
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
                "${kehadiran.hadir + kehadiran.terlambat} dari ${kehadiran.totalSesi} sesi",
                style = MaterialTheme.typography.titleMedium,
            )
            if (kehadiran.terlambat > 0) TeksRedup("Termasuk ${kehadiran.terlambat} terlambat")
            TeksRedup("30 hari terakhir")
        }
    }
}

@Composable
private fun Statistik(statistik: StatistikSaya?) {
    if (statistik == null) {
        TeksRedup("Belum ada statistik")
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth()) {
            listOf(
                "PPG" to statistik.ppg,
                "RPG" to statistik.rpg,
                "APG" to statistik.apg,
                "EFF" to statistik.eff,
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
        TeksRedup("Rata-rata dari ${statistik.games} pertandingan")
    }
}

@Composable
private fun Iuran(iuran: IuranBelumLunas) {
    if (iuran.jumlah == 0) {
        TeksRedup("Tidak ada iuran yang belum lunas")
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        AngkaBesar(formatRupiah(iuran.total))
        TeksRedup(
            "${iuran.jumlah} tagihan belum lunas" +
                if (iuran.menungguVerifikasi > 0) {
                    ", ${iuran.menungguVerifikasi} menunggu verifikasi"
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
                TeksRedup("Jatuh tempo ${tagihan.jatuhTempo.formatTanggal()}")
                if (tagihan.jatuhTempo < hariIniWib()) {
                    LabelBadge(
                        "Lewat jatuh tempo",
                        MaterialTheme.colorScheme.errorContainer,
                        MaterialTheme.colorScheme.onErrorContainer,
                    )
                }
            }
            StatusBayarBadge(tagihan.status)
        }
    }
}
