package com.zaknis.courthub.ui.screen.beranda

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.zaknis.courthub.R
import com.zaknis.courthub.data.model.Latihan
import com.zaknis.courthub.data.model.PertandinganBerikutnya
import com.zaknis.courthub.ui.component.IkonKotak
import com.zaknis.courthub.ui.component.KartuUtama
import com.zaknis.courthub.ui.component.LinkButton
import com.zaknis.courthub.ui.component.Nada
import com.zaknis.courthub.ui.component.Skeleton
import com.zaknis.courthub.ui.screen.attendance.JadwalSesiInfo
import com.zaknis.courthub.ui.screen.match.JenisBadge
import com.zaknis.courthub.ui.screen.match.judulMatch
import com.zaknis.courthub.util.formatJam
import com.zaknis.courthub.util.formatLengkap

/**
 * @param isMenonjol untuk hal yang perlu segera ditindak, mis. sesi presensi yang terbuka.
 * @param isSempit untuk kartu setengah lebar: judulnya di bawah ikon, bukan di sampingnya.
 */
@Composable
fun KartuDashboard(
    judul: String,
    @DrawableRes icon: Int,
    nada: Nada,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isMenonjol: Boolean = false,
    isSempit: Boolean = false,
    isi: @Composable ColumnScope.() -> Unit,
) {
    val warna = MaterialTheme.colorScheme
    Card(
        onClick = onClick,
        colors = if (isMenonjol) {
            CardDefaults.cardColors(warna.primaryContainer, warna.onPrimaryContainer)
        } else {
            CardDefaults.cardColors(containerColor = warna.surfaceContainerHigh)
        },
        modifier = modifier.fillMaxWidth(),
    ) {
        val teksJudul = @Composable {
            Text(
                judul,
                style = MaterialTheme.typography.labelLarge,
                color = if (isMenonjol) warna.onPrimaryContainer else warna.onSurfaceVariant,
            )
        }
        Column(
            Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(if (isSempit) 8.dp else 12.dp),
        ) {
            if (isSempit) {
                IkonKotak(icon, nada, ukuran = 36.dp)
                teksJudul()
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IkonKotak(icon, nada, ukuran = 36.dp)
                    teksJudul()
                }
            }
            isi()
        }
    }
}

/** Kartu utama Beranda: latihan terdekat. */
@Composable
fun KartuLatihanUtama(onClick: () -> Unit, isi: @Composable ColumnScope.() -> Unit) =
    KartuUtama(onClick = onClick) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painterResource(R.drawable.ic_event),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
            Text(
                stringResource(R.string.beranda_latihan_berikutnya),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        isi()
    }

/** Isi satu kartu: data, kerangka saat memuat, atau tulisan kecil kalau gagal. */
@Composable
fun <T : Any> IsiKartu(
    state: DashboardState<T>,
    tinggi: Dp,
    isi: @Composable (T) -> Unit,
) {
    when {
        state.data != null -> isi(state.data)
        state.pemuatan != null -> Skeleton(Modifier.fillMaxWidth().height(tinggi))
        else -> TeksRedup(stringResource(R.string.beranda_tidak_dapat_dimuat))
    }
}

@Composable
fun TeksRedup(teks: String) = Text(
    teks,
    style = MaterialTheme.typography.bodyMedium,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
)

@Composable
fun AngkaBesar(teks: String) = Text(
    teks,
    style = MaterialTheme.typography.headlineSmall,
)

/** Pesan gagal yang tidak menghalangi kartu dan menu di bawahnya. */
@Composable
fun GagalMemuat(pesan: String, onCobaLagi: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(start = 16.dp, top = 4.dp, end = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                pesan,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f).padding(vertical = 8.dp),
            )
            LinkButton(stringResource(R.string.umum_coba_lagi), onCobaLagi)
        }
    }
}

/**
 * @param isUtama tanggalnya lebih besar, untuk [KartuLatihanUtama].
 * @param aksi tombol atau status presensi di bawah info jadwalnya.
 */
@Composable
fun LatihanInfo(latihan: Latihan?, isUtama: Boolean = false, aksi: @Composable () -> Unit = {}) {
    if (latihan == null) {
        TeksRedup(stringResource(R.string.beranda_belum_ada_latihan_yang_dijadwalkan))
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        JadwalSesiInfo(latihan.jadwal, isBesar = isUtama)
        aksi()
    }
}

/** @param roster keterangan roster, isinya berbeda untuk Pengurus dan Anggota. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PertandinganInfo(
    pertandingan: PertandinganBerikutnya?,
    roster: @Composable (PertandinganBerikutnya) -> Unit,
) {
    if (pertandingan == null) {
        TeksRedup(stringResource(R.string.beranda_belum_ada_pertandingan_yang_dijadwalkan))
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            judulMatch(pertandingan.lawan),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            "${pertandingan.tanggal.formatLengkap()}, ${pertandingan.jam.formatJam()}",
            style = MaterialTheme.typography.bodyMedium,
        )
        TeksRedup(pertandingan.lokasi)
        FlowRow(
            Modifier.padding(top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            JenisBadge(pertandingan.jenis)
            roster(pertandingan)
        }
    }
}

@Composable
fun TombolKartu(teks: String, onClick: () -> Unit) =
    Button(onClick, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(teks) }

@Composable
fun TombolKartuTipis(teks: String, onClick: () -> Unit) =
    OutlinedButton(onClick, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text(teks) }
