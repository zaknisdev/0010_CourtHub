package com.zaknis.courthub.ui.screen.schedule

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.zaknis.courthub.R
import com.zaknis.courthub.data.model.Schedule
import com.zaknis.courthub.ui.component.KartuPutih
import com.zaknis.courthub.util.LOCALE_INDONESIA
import com.zaknis.courthub.util.formatBulan
import com.zaknis.courthub.util.formatLengkap
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle

private val NAMA_HARI =
    DayOfWeek.entries.map { it.getDisplayName(TextStyle.SHORT, LOCALE_INDONESIA) }

enum class Penanda { AKTIF, DIBATALKAN }

/** Tanggal yang punya jadwal. [Penanda.DIBATALKAN] hanya kalau semua jadwalnya dibatalkan. */
internal fun penandaTanggal(items: List<Schedule>): Map<LocalDate, Penanda> =
    items.groupBy { it.tanggal }.mapValues { (_, jadwal) ->
        if (jadwal.all { it.isDibatalkan }) Penanda.DIBATALKAN else Penanda.AKTIF
    }

/** Baris minggu Senin-Minggu. null = sel kosong di luar bulan. */
internal fun mingguDalamBulan(bulan: YearMonth): List<List<LocalDate?>> {
    val kosongDiAwal = bulan.atDay(1).dayOfWeek.value - 1
    val sel = List(kosongDiAwal) { null } + List(bulan.lengthOfMonth()) { bulan.atDay(it + 1) }
    return sel.chunked(7) { minggu -> List(7) { minggu.getOrNull(it) } }
}

@Composable
fun KalenderBulan(
    bulan: YearMonth,
    tanggalDipilih: LocalDate,
    penanda: Map<LocalDate, Penanda>,
    onPilih: (LocalDate) -> Unit,
    onSebelumnya: () -> Unit,
    onBerikutnya: () -> Unit,
) {
    val hariIni = LocalDate.now()
    val minggu = remember(bulan) { mingguDalamBulan(bulan) }

    Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp), Alignment.TopCenter) {
        KartuPutih(Modifier.widthIn(max = 480.dp)) {
            Column(Modifier.padding(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onSebelumnya) {
                        Icon(
                            painterResource(R.drawable.ic_chevron_left),
                            contentDescription = stringResource(R.string.jadwal_bulan_sebelumnya),
                        )
                    }
                    Text(
                        bulan.formatBulan(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onBerikutnya) {
                        Icon(
                            painterResource(R.drawable.ic_chevron_right),
                            contentDescription = stringResource(R.string.jadwal_bulan_berikutnya),
                        )
                    }
                }
                // Nama hari sudah dibacakan di setiap tanggal.
                Row(Modifier.padding(vertical = 4.dp).clearAndSetSemantics {}) {
                    NAMA_HARI.forEach {
                        Text(
                            it,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                minggu.forEach { baris ->
                    Row {
                        baris.forEach { tanggal ->
                            Box(Modifier.weight(1f), Alignment.Center) {
                                if (tanggal != null) {
                                    SelTanggal(
                                        tanggal = tanggal,
                                        isDipilih = tanggal == tanggalDipilih,
                                        isHariIni = tanggal == hariIni,
                                        penanda = penanda[tanggal],
                                        onClick = { onPilih(tanggal) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SelTanggal(
    tanggal: LocalDate,
    isDipilih: Boolean,
    isHariIni: Boolean,
    penanda: Penanda?,
    onClick: () -> Unit,
) {
    val warna = MaterialTheme.colorScheme
    val keterangan = listOfNotNull(
        tanggal.formatLengkap(),
        stringResource(R.string.jadwal_hari_ini).takeIf { isHariIni },
        when (penanda) {
            Penanda.AKTIF -> stringResource(R.string.jadwal_ada_jadwal)
            Penanda.DIBATALKAN -> stringResource(R.string.jadwal_dibatalkan)
            null -> null
        },
    ).joinToString(", ")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(MaterialTheme.shapes.small)
            .selectable(selected = isDipilih, onClick = onClick)
            .semantics { contentDescription = keterangan }
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(if (isDipilih) warna.primary else Color.Transparent)
                .then(
                    if (isHariIni) Modifier.border(2.dp, warna.secondary, CircleShape) else Modifier
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                tanggal.dayOfMonth.toString(),
                color = if (isDipilih) warna.onPrimary else warna.onSurface,
                fontWeight = if (isHariIni) FontWeight.Bold else null,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.clearAndSetSemantics {},
            )
        }
        Box(
            Modifier
                .padding(top = 2.dp)
                .size(6.dp)
                .clip(CircleShape)
                .background(
                    when (penanda) {
                        Penanda.AKTIF -> warna.primary
                        Penanda.DIBATALKAN -> warna.outline
                        null -> Color.Transparent
                    }
                )
        )
    }
}
