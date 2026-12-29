package com.zaknis.courthub.ui.screen.attendance

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.zaknis.courthub.R
import com.zaknis.courthub.data.model.JadwalSesi
import com.zaknis.courthub.data.model.OrangPresensi
import com.zaknis.courthub.data.model.RingkasanPresensi
import com.zaknis.courthub.data.model.StatusPresensi
import com.zaknis.courthub.ui.component.AvatarImage
import com.zaknis.courthub.ui.component.ErrorBanner
import com.zaknis.courthub.ui.component.LabelBadge
import com.zaknis.courthub.ui.component.LoadingButton
import com.zaknis.courthub.ui.theme.BlueDeep
import com.zaknis.courthub.ui.theme.BluePale
import com.zaknis.courthub.ui.theme.GreenBar
import com.zaknis.courthub.ui.theme.GreenBarLight
import com.zaknis.courthub.ui.theme.GreenDeep
import com.zaknis.courthub.ui.theme.GreenPale
import com.zaknis.courthub.ui.theme.PurpleDeep
import com.zaknis.courthub.ui.theme.PurplePale
import com.zaknis.courthub.ui.theme.RedBar
import com.zaknis.courthub.ui.theme.RedBarLight
import com.zaknis.courthub.ui.theme.RedDeep
import com.zaknis.courthub.ui.theme.RedPale
import com.zaknis.courthub.ui.theme.YellowBar
import com.zaknis.courthub.ui.theme.YellowBarLight
import com.zaknis.courthub.ui.theme.YellowDeep
import com.zaknis.courthub.ui.theme.YellowPale
import com.zaknis.courthub.util.formatJam
import com.zaknis.courthub.util.formatLengkap
import com.zaknis.courthub.util.formatPersen

/** Mulai dari nilai ini batang persentase berwarna hijau, lalu kuning, di bawahnya merah. */
private const val BATAS_BAIK = 80.0
private const val BATAS_CUKUP = 60.0

@Composable
private fun warnaStatus(status: StatusPresensi): Pair<Color, Color> {
    val (pucat, gelap) = when (status) {
        StatusPresensi.HADIR -> GreenPale to GreenDeep
        StatusPresensi.TERLAMBAT -> YellowPale to YellowDeep
        StatusPresensi.IZIN -> BluePale to BlueDeep
        StatusPresensi.SAKIT -> PurplePale to PurpleDeep
        StatusPresensi.ALPA -> RedPale to RedDeep
    }
    return if (isSystemInDarkTheme()) gelap to pucat else pucat to gelap
}

@Composable
fun StatusPresensiBadge(status: StatusPresensi) {
    val (latar, teks) = warnaStatus(status)
    LabelBadge(status.label, latar, teks)
}

@Composable
fun SesiBadge(isTerbuka: Boolean) {
    if (isTerbuka) {
        val (latar, teks) = warnaStatus(StatusPresensi.HADIR)
        LabelBadge(stringResource(R.string.umum_terbuka), latar, teks)
    } else {
        LabelBadge(
            stringResource(R.string.presensi_ditutup),
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Jumlah per status.
 *
 * @param singkat hanya huruf pertama statusnya, supaya muat satu baris di daftar.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RingkasanChips(ringkasan: RingkasanPresensi, singkat: Boolean = false) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        StatusPresensi.entries.forEach { status ->
            val (latar, teks) = warnaStatus(status)
            val lengkap = "${status.label} ${ringkasan[status]}"
            Box(Modifier.clearAndSetSemantics { contentDescription = lengkap }) {
                LabelBadge(
                    if (singkat) "${status.label.first()} ${ringkasan[status]}" else lengkap,
                    latar,
                    teks,
                )
            }
        }
    }
}

@Composable
fun warnaPersentase(persentase: Double): Color {
    val dark = isSystemInDarkTheme()
    return when {
        persentase >= BATAS_BAIK -> if (dark) GreenBarLight else GreenBar
        persentase >= BATAS_CUKUP -> if (dark) YellowBarLight else YellowBar
        else -> if (dark) RedBarLight else RedBar
    }
}

/** Persentase kehadiran dengan batang berwarna. */
@Composable
fun PersentaseBar(persentase: Double?, modifier: Modifier = Modifier) {
    if (persentase == null) {
        Text(
            stringResource(R.string.umum_belum_ada_sesi_presensi_yang),
            modifier,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    Row(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LinearProgressIndicator(
            progress = { (persentase / 100).toFloat() },
            color = warnaPersentase(persentase),
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            drawStopIndicator = {},
            // Angkanya sudah tertulis di sebelahnya.
            modifier = Modifier.weight(1f).height(8.dp).clearAndSetSemantics {},
        )
        Text(formatPersen(persentase), fontWeight = FontWeight.SemiBold)
    }
}

/** @param isBesar untuk kartu utama. */
@Composable
fun JadwalSesiInfo(jadwal: JadwalSesi, modifier: Modifier = Modifier, isBesar: Boolean = false) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            jadwal.tanggal.formatLengkap(),
            style = if (isBesar) {
                MaterialTheme.typography.headlineSmall
            } else {
                MaterialTheme.typography.titleMedium
            },
        )
        Text(
            "${formatJam(jadwal.jamMulai, jadwal.jamSelesai)} · ${jadwal.lokasi}",
            style = MaterialTheme.typography.bodyMedium,
        )
        jadwal.materi?.let {
            Text(
                it,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Foto, nama, dan NIM satu anggota, dengan isi tambahan di bawah dan di kanan. */
@Composable
fun OrangRow(
    orang: OrangPresensi,
    modifier: Modifier = Modifier,
    bawah: @Composable () -> Unit = {},
    kanan: @Composable () -> Unit = {},
) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AvatarImage(orang.nama, orang.fotoUrl, size = 40.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(orang.nama, style = MaterialTheme.typography.titleSmall)
            Text(
                orang.nim,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            bawah()
        }
        kanan()
    }
}

/**
 * Pilihan status dengan alasan, dipakai untuk koreksi, catat manual, dan pengajuan izin.
 *
 * @param validasiAlasan pesan error untuk alasan yang sudah dirapikan, null = valid. Hanya
 * dipanggil kalau statusnya butuh alasan.
 * @param onKirim alasan null kalau statusnya tidak butuh alasan.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatusSheet(
    judul: String,
    keterangan: String?,
    pilihan: List<StatusPresensi>,
    statusAwal: StatusPresensi?,
    alasanAwal: String?,
    tombol: String,
    isMengirim: Boolean,
    error: String?,
    validasiAlasan: (String) -> String?,
    onDismiss: () -> Unit,
    onKirim: (status: StatusPresensi, alasan: String?) -> Unit,
) {
    var status by rememberSaveable { mutableStateOf(statusAwal) }
    var alasan by rememberSaveable { mutableStateOf(alasanAwal.orEmpty()) }
    var errorAlasan by rememberSaveable { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(judul, style = MaterialTheme.typography.titleLarge)
            keterangan?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            Column(Modifier.selectableGroup()) {
                pilihan.forEach { item ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .selectable(
                                selected = item == status,
                                enabled = !isMengirim,
                                role = Role.RadioButton,
                                onClick = {
                                    status = item
                                    errorAlasan = null
                                },
                            ),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = item == status, onClick = null)
                        Text(item.label)
                    }
                }
            }
            if (status?.butuhAlasan == true) {
                OutlinedTextField(
                    value = alasan,
                    onValueChange = {
                        alasan = it.take(MAKS_ALASAN)
                        errorAlasan = null
                    },
                    label = { Text(stringResource(R.string.umum_alasan)) },
                    isError = errorAlasan != null,
                    supportingText = errorAlasan?.let { { Text(it) } },
                    enabled = !isMengirim,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                    ),
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            error?.let { ErrorBanner(it) }
            LoadingButton(
                text = tombol,
                isLoading = isMengirim,
                enabled = status != null,
                onClick = {
                    status?.let { dipilih ->
                        val rapi = alasan.trim().takeIf { dipilih.butuhAlasan }
                        errorAlasan = rapi?.let(validasiAlasan)
                        if (errorAlasan == null) onKirim(dipilih, rapi)
                    }
                },
            )
        }
    }
}

private const val MAKS_ALASAN = 500
