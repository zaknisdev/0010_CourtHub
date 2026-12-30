package com.zaknis.courthub.ui.screen.fee

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.zaknis.courthub.R
import com.zaknis.courthub.data.model.StatusBayar
import com.zaknis.courthub.ui.component.ChipRow
import com.zaknis.courthub.ui.component.LabelBadge
import com.zaknis.courthub.ui.component.SelectChip
import com.zaknis.courthub.ui.theme.GreenBar
import com.zaknis.courthub.ui.theme.GreenBarLight
import com.zaknis.courthub.ui.theme.GreenDeep
import com.zaknis.courthub.ui.theme.GreenPale
import com.zaknis.courthub.ui.theme.RedDeep
import com.zaknis.courthub.ui.theme.RedPale
import com.zaknis.courthub.ui.theme.YellowDeep
import com.zaknis.courthub.ui.theme.YellowPale

internal const val DEBOUNCE_CARI_MS = 400L
internal const val MAKS_KATA_KUNCI = 100

@Composable
fun StatusBayarBadge(status: StatusBayar) = WarnaBadge(status.label, status)

/** Badge dengan warna milik [warna], tetapi teksnya bebas. */
@Composable
fun WarnaBadge(teks: String, warna: StatusBayar) {
    val (pucat, gelap) = when (warna) {
        StatusBayar.BELUM_BAYAR -> RedPale to RedDeep
        StatusBayar.MENUNGGU_VERIFIKASI -> YellowPale to YellowDeep
        StatusBayar.LUNAS -> GreenPale to GreenDeep
    }
    if (isSystemInDarkTheme()) LabelBadge(teks, gelap, pucat) else LabelBadge(teks, pucat, gelap)
}

/** @param selected null = semua status. */
@Composable
fun StatusBayarChips(selected: StatusBayar?, onSelect: (StatusBayar?) -> Unit) = ChipRow {
    SelectChip(stringResource(R.string.umum_semua), selected == null) { onSelect(null) }
    StatusBayar.entries.forEach { SelectChip(it.label, it == selected) { onSelect(it) } }
}

@Composable
fun hijauProgres(): Color = if (isSystemInDarkTheme()) GreenBarLight else GreenBar

/** Hiasan untuk angka yang sudah tertulis di dekatnya, jadi diabaikan pembaca layar. */
@Composable
fun ProgresBar(
    bagian: Long,
    total: Long,
    modifier: Modifier = Modifier,
    warna: Color = hijauProgres(),
) {
    LinearProgressIndicator(
        progress = { if (total > 0) bagian.toFloat() / total else 0f },
        color = warna,
        trackColor = MaterialTheme.colorScheme.surfaceVariant,
        drawStopIndicator = {},
        modifier = modifier.fillMaxWidth().height(8.dp).clearAndSetSemantics {},
    )
}

/** Satu baris "Total tagihan … Rp50.000" di kartu ringkasan. */
@Composable
fun BarisNominal(label: String, nilai: String, isTebal: Boolean = false) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Text(
            nilai,
            style = if (isTebal) {
                MaterialTheme.typography.titleLarge
            } else {
                MaterialTheme.typography.titleMedium
            },
            fontWeight = if (isTebal) FontWeight.Bold else FontWeight.SemiBold,
        )
    }
}

/** Menampilkan titik ribuan saat mengetik; nilai aslinya tetap angka saja. */
internal object RibuanTransformation : VisualTransformation {

    override fun filter(text: AnnotatedString): TransformedText {
        val angka = text.text
        val hasil = kelompokkanRibuan(angka)
        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int =
                offset + (1 until offset).count { (angka.length - it) % 3 == 0 }

            override fun transformedToOriginal(offset: Int): Int =
                offset - hasil.take(offset).count { it == '.' }
        }
        return TransformedText(AnnotatedString(hasil), mapping)
    }
}

/** "1500000" → "1.500.000" */
internal fun kelompokkanRibuan(angka: String): String =
    angka.reversed().chunked(3).joinToString(".").reversed()
