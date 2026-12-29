package com.zaknis.courthub.ui.screen.schedule

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDialog
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zaknis.courthub.R
import com.zaknis.courthub.data.model.Schedule
import com.zaknis.courthub.ui.component.LabelBadge
import com.zaknis.courthub.ui.component.LinkButton
import com.zaknis.courthub.util.formatJam
import com.zaknis.courthub.util.formatLengkap
import com.zaknis.courthub.util.formatRentang
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

@Composable
fun TanggalHeader(tanggal: LocalDate, modifier: Modifier = Modifier) {
    Text(
        tanggal.formatLengkap(),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.secondary,
        modifier = modifier.padding(top = 4.dp).semantics { heading() },
    )
}

@Composable
fun ScheduleCard(jadwal: Schedule, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val coretan = if (jadwal.isDibatalkan) TextDecoration.LineThrough else null
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            KotakJam(jadwal, coretan)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    jadwal.lokasi,
                    style = MaterialTheme.typography.titleMedium,
                    textDecoration = coretan,
                )
                jadwal.materi?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textDecoration = coretan,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                ScheduleBadges(jadwal, Modifier.padding(top = 4.dp))
            }
            if (jadwal.berulang) {
                Icon(
                    painterResource(R.drawable.ic_repeat),
                    contentDescription = stringResource(R.string.jadwal_berulang_setiap_minggu),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.Top).padding(4.dp).size(18.dp),
                )
            }
        }
    }
}

/** Jam mulai di atas jam selesai. */
@Composable
private fun KotakJam(jadwal: Schedule, coretan: TextDecoration?) {
    val warna = MaterialTheme.colorScheme
    val keterangan = formatJam(jadwal.jamMulai, jadwal.jamSelesai)
    Surface(
        color = if (jadwal.isDibatalkan) warna.surfaceVariant else warna.primaryContainer,
        contentColor =
            if (jadwal.isDibatalkan) warna.onSurfaceVariant else warna.onPrimaryContainer,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.clearAndSetSemantics { contentDescription = keterangan },
    ) {
        Column(
            Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                jadwal.jamMulai.formatJam(),
                style = MaterialTheme.typography.titleLarge,
                textDecoration = coretan,
            )
            Text(
                jadwal.jamSelesai.formatJam(),
                style = MaterialTheme.typography.bodyMedium,
                textDecoration = coretan,
            )
        }
    }
}

/** Tidak menampilkan apa pun kalau jadwal aktif dan belum punya sesi presensi. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScheduleBadges(jadwal: Schedule, modifier: Modifier = Modifier) {
    if (!jadwal.isDibatalkan && !jadwal.punyaSesiPresensi) return
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (jadwal.isDibatalkan) {
            LabelBadge(
                stringResource(R.string.jadwal_dibatalkan_2),
                MaterialTheme.colorScheme.errorContainer,
                MaterialTheme.colorScheme.onErrorContainer,
            )
        }
        if (jadwal.punyaSesiPresensi) {
            LabelBadge(
                stringResource(R.string.jadwal_ada_presensi),
                MaterialTheme.colorScheme.primaryContainer,
                MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

// Pemilih tanggal Material memakai milidetik UTC, bukan zona waktu perangkat.
private fun LocalDate.toUtcMillis() = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

private fun Long.toUtcDate() = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RentangTanggalDialog(
    dari: LocalDate?,
    sampai: LocalDate?,
    onDismiss: () -> Unit,
    onPilih: (dari: LocalDate, sampai: LocalDate) -> Unit,
) {
    val state = rememberDateRangePickerState(
        initialSelectedStartDateMillis = dari?.toUtcMillis(),
        initialSelectedEndDateMillis = sampai?.toUtcMillis(),
    )
    val awal = state.selectedStartDateMillis
    val akhir = state.selectedEndDateMillis
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            LinkButton(
                stringResource(R.string.jadwal_terapkan),
                enabled = awal != null && akhir != null,
                onClick = {
                    if (awal != null && akhir != null) onPilih(awal.toUtcDate(), akhir.toUtcDate())
                },
            )
        },
        dismissButton = { LinkButton(stringResource(R.string.umum_batal), onClick = onDismiss) },
    ) {
        // weight supaya kalender yang panjang tidak mendorong tombol keluar dari dialog.
        DateRangePicker(
            state = state,
            modifier = Modifier.weight(1f),
            title = {
                Text(
                    stringResource(R.string.jadwal_rentang_tanggal),
                    Modifier.padding(start = 24.dp, top = 16.dp, end = 12.dp),
                )
            },
            // Judul bawaan terpotong di layar HP karena teks bahasa Indonesianya panjang.
            headline = {
                Text(
                    when {
                        awal == null -> stringResource(R.string.jadwal_pilih_tanggal_mulai)
                        akhir == null -> stringResource(R.string.jadwal_pilih_tanggal_akhir)
                        else -> formatRentang(awal.toUtcDate(), akhir.toUtcDate())
                    },
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(start = 24.dp, end = 12.dp, bottom = 12.dp),
                )
            },
        )
    }
}

/** @param minimal tanggal sebelumnya tidak bisa dipilih, null = bebas. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TanggalDialog(
    tanggal: LocalDate?,
    minimal: LocalDate?,
    onDismiss: () -> Unit,
    onPilih: (LocalDate) -> Unit,
) {
    val bisaDipilih = remember(minimal) {
        object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) =
                minimal == null || utcTimeMillis >= minimal.toUtcMillis()

            override fun isSelectableYear(year: Int) =
                minimal == null || year >= minimal.year
        }
    }
    val state = rememberDatePickerState(
        initialSelectedDateMillis = tanggal?.toUtcMillis(),
        selectableDates = bisaDipilih,
    )
    val dipilih = state.selectedDateMillis?.toUtcDate()
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            LinkButton(
                stringResource(R.string.jadwal_pilih),
                enabled = dipilih != null,
                onClick = { dipilih?.let(onPilih) },
            )
        },
        dismissButton = { LinkButton(stringResource(R.string.umum_batal), onClick = onDismiss) },
    ) {
        DatePicker(
            state = state,
            // Judul bawaan "Tanggal yang dipilih" terpotong selama belum ada tanggal terpilih.
            headline = {
                Text(
                    dipilih?.formatLengkap() ?: stringResource(R.string.jadwal_belum_dipilih),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(start = 24.dp, end = 12.dp, bottom = 12.dp),
                )
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JamDialog(
    judul: String,
    awal: LocalTime,
    onDismiss: () -> Unit,
    onPilih: (LocalTime) -> Unit,
) {
    val state = rememberTimePickerState(awal.hour, awal.minute, is24Hour = true)
    TimePickerDialog(
        title = { Text(judul, Modifier.padding(bottom = 16.dp)) },
        onDismissRequest = onDismiss,
        confirmButton = {
            LinkButton(
                stringResource(R.string.jadwal_pilih),
                onClick = { onPilih(LocalTime.of(state.hour, state.minute)) },
            )
        },
        dismissButton = { LinkButton(stringResource(R.string.umum_batal), onClick = onDismiss) },
    ) { TimePicker(state) }
}
