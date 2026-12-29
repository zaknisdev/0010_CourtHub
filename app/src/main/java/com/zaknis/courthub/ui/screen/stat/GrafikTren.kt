package com.zaknis.courthub.ui.screen.stat

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.zaknis.courthub.R
import com.zaknis.courthub.data.model.TitikTren
import kotlin.math.abs

private val TINGGI_GRAFIK = 220.dp

enum class MetrikTren(@StringRes val label: Int, val nilai: (TitikTren) -> Int) {
    POIN(R.string.statistik_poin, { it.poin }),
    REBOUND(R.string.statistik_rebound, { it.rebound }),
    ASSIST(R.string.statistik_assist, { it.assist }),
    EFF(R.string.umum_eff, { it.eff }),
}

/**
 * Posisi garis bantu sumbu Y: 3 atau 4 garis dengan jarak bulat yang mencakup semua [nilai].
 * Selalu memuat 0 supaya naik turunnya tidak terlihat berlebihan; EFF bisa negatif.
 */
fun garisBantu(nilai: List<Int>): List<Int> {
    val bawah = minOf(0, nilai.minOrNull() ?: 0)
    val atas = maxOf(bawah + 2, nilai.maxOrNull() ?: 0, 0)
    val jarak = generateSequence(1) { it * 10 }
        .flatMap { puluhan -> (1..5).map { it * puluhan } }
        .first { kelipatanAtas(atas, it) - bawah.floorDiv(it) <= 3 }
    return (bawah.floorDiv(jarak)..kelipatanAtas(atas, jarak)).map { it * jarak }
}

private fun kelipatanAtas(nilai: Int, jarak: Int): Int = -(-nilai).floorDiv(jarak)

/**
 * Nama lawan yang cukup pendek untuk sumbu X. Nama dari beberapa kata disingkat supaya
 * "Universitas A" dan "Universitas B" tetap bisa dibedakan, mis. "Universitas Gadjah Mada" → "UGM".
 */
fun labelLawan(lawan: String, maks: Int): String {
    val kata = lawan.trim().split(Regex("\\s+"))
    val pendek = when {
        lawan.trim().length <= maks || kata.size == 1 -> lawan.trim()
        else -> kata.joinToString("") { if (it.first().isDigit()) it else it.take(1).uppercase() }
    }
    return if (pendek.length <= maks) pendek else pendek.take(maks - 1) + "…"
}

/** Grafik garis satu metrik. Ketuk di dekat titik untuk melihat nilainya. */
@Composable
fun GrafikTren(tren: List<TitikTren>, metrik: MetrikTren) {
    val nilai = tren.map(metrik.nilai)
    val garis = garisBantu(nilai)
    var dipilih by remember(tren) { mutableStateOf<Int?>(null) }

    val pengukur = rememberTextMeasurer()
    val warnaGaris = MaterialTheme.colorScheme.primary
    val warnaBantu = MaterialTheme.colorScheme.outlineVariant
    val warnaLatar = MaterialTheme.colorScheme.surfaceContainerHigh
    val gayaLabel = MaterialTheme.typography.labelSmall
        .copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    val warnaTooltip = MaterialTheme.colorScheme.inverseSurface
    val gayaTooltip = MaterialTheme.typography.labelMedium
        .copy(color = MaterialTheme.colorScheme.inverseOnSurface)
    val namaMetrik = stringResource(metrik.label)
    val deskripsi = stringResource(
        R.string.statistik_grafik_pertandingan_terakhir,
        namaMetrik,
        tren.size,
    ) +
        tren.zip(nilai).joinToString { (titik, n) -> "${titik.lawan} $n" }

    val isiTooltip = dipilih?.let {
        stringResource(R.string.statistik_vs, tren[it].lawan, namaMetrik, nilai[it])
    }.orEmpty()

    Canvas(
        Modifier
            .fillMaxWidth()
            .height(TINGGI_GRAFIK)
            .semantics { contentDescription = deskripsi }
            .pointerInput(tren) {
                detectTapGestures { posisi ->
                    val x = posisiX(size.width.toFloat(), tren.size)
                    val terdekat = tren.indices.minBy { abs(x(it) - posisi.x) }
                    dipilih = terdekat.takeIf { it != dipilih }
                }
            },
    ) {
        val x = posisiX(size.width, tren.size)
        val atas = 12.dp.toPx()
        val bawah = size.height - 24.dp.toPx()
        fun y(n: Int) =
            bawah - (n - garis.first()).toFloat() / (garis.last() - garis.first()) * (bawah - atas)

        garis.forEach { n ->
            val garisY = y(n)
            drawLine(
                warnaBantu,
                Offset(BATAS_KIRI.toPx(), garisY),
                Offset(size.width, garisY),
                strokeWidth = 1.dp.toPx(),
            )
            val teks = pengukur.measure(n.toString(), gayaLabel)
            drawText(
                teks,
                topLeft = Offset(
                    BATAS_KIRI.toPx() - teks.size.width - 6.dp.toPx(),
                    garisY - teks.size.height / 2,
                ),
            )
        }

        val lebarLabel = (if (tren.size > 1) x(1) - x(0) else size.width) - 6.dp.toPx()
        val maksHuruf = (lebarLabel / pengukur.measure("n", gayaLabel).size.width).toInt()
        tren.forEachIndexed { index, titik ->
            val teks = pengukur.measure(
                labelLawan(titik.lawan, maksHuruf.coerceIn(2, 12)),
                gayaLabel,
                softWrap = false,
                maxLines = 1,
            )
            val kiri = (x(index) - teks.size.width / 2)
                .coerceAtMost(size.width - teks.size.width)
            drawText(teks, topLeft = Offset(kiri, size.height - teks.size.height))
        }

        dipilih?.let {
            drawLine(warnaBantu, Offset(x(it), atas), Offset(x(it), bawah), 1.dp.toPx())
        }
        val titik = nilai.mapIndexed { index, n -> Offset(x(index), y(n)) }
        if (titik.size > 1) {
            val bidang = Path().apply {
                moveTo(titik.first().x, bawah)
                titik.forEach { lineTo(it.x, it.y) }
                lineTo(titik.last().x, bawah)
                close()
            }
            drawPath(
                bidang,
                Brush.verticalGradient(
                    listOf(warnaGaris.copy(alpha = 0.22f), Color.Transparent),
                    startY = atas,
                    endY = bawah,
                ),
            )
        }
        titik.zipWithNext { awal, akhir ->
            drawLine(warnaGaris, awal, akhir, 3.dp.toPx(), StrokeCap.Round)
        }
        titik.forEachIndexed { index, posisi ->
            val radius = (if (index == dipilih) 6.dp else 4.dp).toPx()
            // Cincin warna latar memisahkan titik dari garisnya.
            drawCircle(warnaLatar, radius + 2.dp.toPx(), posisi)
            drawCircle(warnaGaris, radius, posisi)
        }

        dipilih?.let { index ->
            val teks = pengukur.measure(
                isiTooltip,
                gayaTooltip,
                constraints = Constraints(maxWidth = 200.dp.roundToPx()),
            )
            tooltip(teks, titik[index], warnaTooltip)
        }
    }
}

private val BATAS_KIRI = 32.dp

/** Posisi horizontal tiap titik. Satu titik diletakkan di tengah. */
private fun Density.posisiX(lebar: Float, jumlah: Int): (Int) -> Float {
    val awal = (BATAS_KIRI + 16.dp).toPx()
    val akhir = lebar - 16.dp.toPx()
    return { index ->
        if (jumlah == 1) (awal + akhir) / 2 else awal + index * (akhir - awal) / (jumlah - 1)
    }
}

private fun DrawScope.tooltip(teks: TextLayoutResult, titik: Offset, latar: Color) {
    val jarak = 8.dp.toPx()
    val ukuran = Size(teks.size.width + 2 * jarak, teks.size.height + 2 * jarak)
    val kiri = (titik.x - ukuran.width / 2).coerceIn(0f, size.width - ukuran.width)
    // Di bawah titik kalau di atasnya tidak cukup tempat.
    val atas = (titik.y - ukuran.height - 1.5f * jarak)
        .let { if (it < 0) titik.y + 1.5f * jarak else it }
    drawRoundRect(latar, Offset(kiri, atas), ukuran, CornerRadius(jarak))
    drawText(teks, topLeft = Offset(kiri + jarak, atas + jarak))
}
