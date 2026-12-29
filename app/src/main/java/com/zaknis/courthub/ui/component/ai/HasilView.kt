package com.zaknis.courthub.ui.component.ai

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zaknis.courthub.R
import com.zaknis.courthub.data.model.Analysis
import com.zaknis.courthub.data.model.ArahTren
import com.zaknis.courthub.data.model.HariLatihan
import com.zaknis.courthub.data.model.HasilAnalisis
import com.zaknis.courthub.data.model.Starter
import com.zaknis.courthub.ui.component.AvatarImage
import com.zaknis.courthub.ui.component.LabelBadge
import com.zaknis.courthub.ui.screen.match.PemainRow
import com.zaknis.courthub.ui.screen.match.judulMatch
import com.zaknis.courthub.ui.theme.GreenBar
import com.zaknis.courthub.ui.theme.GreenBarLight
import com.zaknis.courthub.util.formatLengkap

/** Isi hasil sesuai tipenya, beserta siapa atau pertandingan apa yang dianalisis. */
@Composable
fun HasilView(analisis: Analysis) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        analisis.target?.let { PemainRow(it.nama, it.fotoUrl, it.nomorPunggung, it.posisi) }
        analisis.match?.let {
            Column {
                Text(judulMatch(it.lawan), style = MaterialTheme.typography.titleLarge)
                Text(
                    "${it.tanggal.formatLengkap()} · ${it.jenis.label}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        when (val hasil = analisis.hasil) {
            is HasilAnalisis.Evaluasi -> EvaluasiView(hasil)
            is HasilAnalisis.Latihan -> LatihanView(hasil)
            is HasilAnalisis.StartingFive -> StartingFiveView(hasil)
        }
    }
}

@Composable
private fun Kartu(judul: String, isi: @Composable ColumnScope.() -> Unit) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                judul,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.semantics { heading() },
            )
            isi()
        }
    }
}

@Composable
private fun warnaHijau(): Color = if (isSystemInDarkTheme()) GreenBarLight else GreenBar

// --- Evaluasi ---

@Composable
private fun EvaluasiView(hasil: HasilAnalisis.Evaluasi) {
    val oranye = MaterialTheme.colorScheme.primary
    Kartu(stringResource(R.string.umum_ringkasan)) { Text(hasil.ringkasan) }
    Kartu(stringResource(R.string.ai_kekuatan)) {
        hasil.kekuatan.forEach { Butir(it, R.drawable.ic_check_circle, warnaHijau()) }
    }
    Kartu(stringResource(R.string.ai_kelemahan)) {
        hasil.kelemahan.forEach { Butir(it, R.drawable.ic_warning, oranye) }
    }
    Kartu(stringResource(R.string.ai_tren)) {
        val (icon, warna) = when (hasil.arahTren) {
            ArahTren.NAIK -> R.drawable.ic_trending_up to warnaHijau()
            ArahTren.TURUN -> R.drawable.ic_trending_down to MaterialTheme.colorScheme.error
            ArahTren.STABIL ->
                R.drawable.ic_trending_flat to MaterialTheme.colorScheme.onSurfaceVariant
        }
        Butir(hasil.arahTren.label, icon, warna, tebal = true)
        Text(hasil.penjelasanTren)
    }
    Kartu(stringResource(R.string.ai_perbandingan_dengan_tim)) { Text(hasil.perbandinganTim) }
}

@Composable
private fun Butir(teks: String, @DrawableRes icon: Int, warna: Color, tebal: Boolean = false) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(painterResource(icon), null, Modifier.size(24.dp), tint = warna)
        Text(teks, fontWeight = if (tebal) FontWeight.SemiBold else null)
    }
}

// --- Latihan ---

@Composable
private fun LatihanView(hasil: HasilAnalisis.Latihan) {
    Kartu(stringResource(R.string.ai_fokus)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            hasil.fokus.forEach {
                LabelBadge(
                    it,
                    MaterialTheme.colorScheme.primaryContainer,
                    MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
        Text(stringResource(R.string.ai_sesi_per_minggu, hasil.frekuensiPerMinggu))
    }
    hasil.program.forEachIndexed { index, hari -> SesiCard(hari, terbukaAwal = index == 0) }
    Kartu(stringResource(R.string.umum_catatan)) { Text(hasil.catatan) }
}

@Composable
private fun SesiCard(sesi: HariLatihan, terbukaAwal: Boolean) {
    var terbuka by rememberSaveable { mutableStateOf(terbukaAwal) }
    val total = sesi.latihan.sumOf { it.durasiMenit }
    val keadaan =
        stringResource(if (terbuka) R.string.umum_terbuka else R.string.ai_tertutup)
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button) { terbuka = !terbuka }
                .semantics { stateDescription = keadaan }
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    sesi.hari,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(sesi.fokus, style = MaterialTheme.typography.bodyMedium)
                Text(
                    stringResource(R.string.ai_latihan_total_menit, sesi.latihan.size, total),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                painterResource(R.drawable.ic_arrow_drop_down),
                contentDescription = null,
                modifier = Modifier.rotate(if (terbuka) 180f else 0f),
            )
        }
        AnimatedVisibility(terbuka) {
            Column(
                Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                sesi.latihan.forEach {
                    HorizontalDivider()
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(it.nama, style = MaterialTheme.typography.titleSmall)
                        Text(
                            stringResource(R.string.ai_menit, it.durasiMenit, it.setRepetisi),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                        Text(it.deskripsi, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

// --- Starting five ---

/** Kode ("P1") dipakai kalau akunnya sudah tidak ada. */
val Starter.namaTampil: String get() = pemain?.nama ?: kode

@Composable
private fun StartingFiveView(hasil: HasilAnalisis.StartingFive) {
    LapanganView(hasil.lineup)
    hasil.lineup.forEach { StarterCard(it) }
    Kartu(stringResource(R.string.umum_catatan)) { Text(hasil.catatan) }
}

@Composable
private fun StarterCard(starter: Starter) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AvatarImage(starter.namaTampil, starter.pemain?.fotoUrl, size = 48.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    listOfNotNull(
                        starter.namaTampil,
                        starter.pemain?.nomorPunggung?.let { "#$it" },
                    ).joinToString(" "),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(starter.alasan, style = MaterialTheme.typography.bodyMedium)
            }
            LabelBadge(
                starter.posisi,
                MaterialTheme.colorScheme.primary,
                MaterialTheme.colorScheme.onPrimary,
            )
        }
    }
}
