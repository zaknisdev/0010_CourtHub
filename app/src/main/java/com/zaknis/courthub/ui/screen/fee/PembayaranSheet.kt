package com.zaknis.courthub.ui.screen.fee

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zaknis.courthub.data.model.AksiBayar
import com.zaknis.courthub.data.model.Pembayaran
import com.zaknis.courthub.data.model.Tagihan
import com.zaknis.courthub.data.model.aksiTersedia
import com.zaknis.courthub.ui.component.AlasanDialog
import com.zaknis.courthub.ui.component.AvatarImage
import com.zaknis.courthub.ui.component.BuktiDialog
import com.zaknis.courthub.ui.component.BuktiImage
import com.zaknis.courthub.ui.component.InfoRow
import com.zaknis.courthub.ui.component.LinkButton
import com.zaknis.courthub.util.formatRupiah
import com.zaknis.courthub.util.formatTanggal

/** Batas dari backend. */
private const val MIN_ALASAN_TOLAK = 5

/** Info satu pembayaran, gambar buktinya, dan aksi yang boleh dilakukan sesuai statusnya. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PembayaranSheet(
    pembayaran: Pembayaran,
    tagihan: Tagihan,
    enabled: Boolean,
    onDismiss: () -> Unit,
    onAksi: (aksi: AksiBayar, alasan: String) -> Unit,
) {
    var dikonfirmasi by rememberSaveable { mutableStateOf<AksiBayar?>(null) }
    var isLayarPenuh by rememberSaveable { mutableStateOf(false) }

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
            Judul(pembayaran)
            Info(pembayaran, tagihan)
            if (pembayaran.adaBukti) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth().height(260.dp),
                ) {
                    BuktiImage(
                        pembayaran.id,
                        Modifier.clickable(onClickLabel = "Perbesar") { isLayarPenuh = true },
                    )
                }
                Text(
                    "Ketuk gambar untuk memperbesar",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            pembayaran.status.aksiTersedia.forEach { aksi ->
                TombolAksi(aksi, enabled, onClick = { dikonfirmasi = aksi })
            }
        }
    }

    dikonfirmasi?.let { aksi ->
        KonfirmasiAksi(
            aksi = aksi,
            nama = pembayaran.anggota.nama,
            tagihan = tagihan,
            onDismiss = { dikonfirmasi = null },
            onAksi = { alasan ->
                dikonfirmasi = null
                onAksi(aksi, alasan)
            },
        )
    }
    if (isLayarPenuh) BuktiDialog(pembayaran.id, onDismiss = { isLayarPenuh = false })
}

@Composable
private fun Judul(pembayaran: Pembayaran) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AvatarImage(pembayaran.anggota.nama, pembayaran.anggota.fotoUrl, size = 48.dp)
        Column(Modifier.weight(1f)) {
            Text(pembayaran.anggota.nama, style = MaterialTheme.typography.titleLarge)
            pembayaran.anggota.nim?.let {
                Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        StatusBayarBadge(pembayaran.status)
    }
}

@Composable
private fun Info(pembayaran: Pembayaran, tagihan: Tagihan) {
    Column {
        InfoRow("Periode", tagihan.periode)
        InfoRow("Nominal", formatRupiah(tagihan.nominal))
        pembayaran.metode?.let { InfoRow("Metode", it.label) }
        pembayaran.tanggal?.let { InfoRow("Tanggal", it.formatTanggal()) }
        pembayaran.verifier?.let { InfoRow("Diproses oleh", it) }
        pembayaran.alasanTolak?.let { InfoRow("Alasan", it) }
    }
}

@Composable
private fun TombolAksi(aksi: AksiBayar, enabled: Boolean, onClick: () -> Unit) {
    val ukuran = Modifier.fillMaxWidth().heightIn(min = 48.dp)
    val merah = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
    when (aksi) {
        AksiBayar.VERIFIKASI -> Button(onClick, ukuran, enabled) { Text("Verifikasi") }
        AksiBayar.CATAT_TUNAI -> OutlinedButton(onClick, ukuran, enabled) { Text("Catat Tunai") }
        AksiBayar.TOLAK ->
            OutlinedButton(onClick, ukuran, enabled, colors = merah) { Text("Tolak") }
        AksiBayar.BATALKAN_PELUNASAN ->
            OutlinedButton(onClick, ukuran, enabled, colors = merah) { Text("Batalkan Pelunasan") }
    }
}

@Composable
private fun KonfirmasiAksi(
    aksi: AksiBayar,
    nama: String,
    tagihan: Tagihan,
    onDismiss: () -> Unit,
    onAksi: (alasan: String) -> Unit,
) {
    val iuran = "iuran ${tagihan.periode} sebesar ${formatRupiah(tagihan.nominal)}"
    when (aksi) {
        AksiBayar.VERIFIKASI -> KonfirmasiDialog(
            judul = "Verifikasi pembayaran?",
            isi = "Pembayaran $iuran dari $nama ditandai Lunas.",
            aksi = "Verifikasi",
            onDismiss = onDismiss,
            onAksi = { onAksi("") },
        )
        AksiBayar.CATAT_TUNAI -> KonfirmasiDialog(
            judul = "Catat pembayaran tunai?",
            isi = "Pastikan uang tunai untuk $iuran dari $nama sudah diterima. Statusnya " +
                "langsung menjadi Lunas.",
            aksi = "Catat Tunai",
            onDismiss = onDismiss,
            onAksi = { onAksi("") },
        )
        AksiBayar.TOLAK -> AlasanDialog(
            judul = "Tolak bukti pembayaran?",
            penjelasan = "Status $nama kembali menjadi Belum Bayar. Alasannya terlihat oleh " +
                "anggota supaya bisa mengunggah ulang.",
            aksi = "Tolak",
            onDismiss = onDismiss,
            onAksi = onAksi,
            minKarakter = MIN_ALASAN_TOLAK,
        )
        AksiBayar.BATALKAN_PELUNASAN -> AlasanDialog(
            judul = "Batalkan pelunasan?",
            penjelasan = "Pembayaran $iuran dari $nama tidak lagi dihitung lunas.",
            aksi = "Batalkan Pelunasan",
            onDismiss = onDismiss,
            onAksi = onAksi,
            minKarakter = 1,
        )
    }
}

@Composable
internal fun KonfirmasiDialog(
    judul: String,
    isi: String,
    aksi: String,
    onDismiss: () -> Unit,
    onAksi: () -> Unit,
) = AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(judul) },
    text = { Text(isi) },
    confirmButton = { LinkButton(aksi, onClick = onAksi) },
    dismissButton = { LinkButton("Kembali", onClick = onDismiss) },
)
