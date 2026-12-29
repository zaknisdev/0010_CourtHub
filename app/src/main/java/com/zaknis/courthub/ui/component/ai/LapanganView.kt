package com.zaknis.courthub.ui.component.ai

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zaknis.courthub.data.model.Starter
import com.zaknis.courthub.ui.component.AvatarImage

/** Letak tiap posisi di setengah lapangan, ring di atas. Nilai -1..1 dari tepi ke tepi. */
private val LETAK = linkedMapOf(
    "PG" to BiasAlignment(0f, 0.92f),
    "SG" to BiasAlignment(0.92f, 0.45f),
    "SF" to BiasAlignment(-0.92f, 0.45f),
    "PF" to BiasAlignment(0.6f, -0.35f),
    "C" to BiasAlignment(-0.45f, -0.6f),
)

/** AI bisa menyarankan posisi yang sama dua kali; yang kedua menempati tempat yang kosong. */
internal fun susunLapangan(lineup: List<Starter>): Map<String, Starter> {
    val tempat = mutableMapOf<String, Starter>()
    val (cocok, sisa) = lineup.partition {
        it.posisi in LETAK && tempat.putIfAbsent(it.posisi, it) == null
    }
    check(cocok.size == tempat.size)
    LETAK.keys.filter { it !in tempat }.zip(sisa).forEach { (posisi, starter) ->
        tempat[posisi] = starter
    }
    return tempat
}

/** Diabaikan pembaca layar karena isinya sama dengan kartu pemain di bawahnya. */
@Composable
internal fun LapanganView(lineup: List<Starter>) {
    val garis = MaterialTheme.colorScheme.outline
    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(1.15f)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clearAndSetSemantics {},
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val tebal = Stroke(2.dp.toPx())
            val lebarKunci = size.width * 0.32f
            val tinggiKunci = size.height * 0.42f
            drawRect(
                garis,
                Offset((size.width - lebarKunci) / 2, 0f),
                Size(lebarKunci, tinggiKunci),
                style = tebal,
            )
            val lingkaran = lebarKunci / 2
            drawCircle(garis, lingkaran, Offset(center.x, tinggiKunci), style = tebal)
            // Garis tiga angka
            val busur = Size(size.width * 0.9f, size.height * 1.4f)
            drawArc(
                garis,
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset((size.width - busur.width) / 2, -busur.height / 2),
                size = busur,
                style = tebal,
            )
            // Ring
            drawCircle(garis, 8.dp.toPx(), Offset(center.x, 20.dp.toPx()), style = tebal)
        }
        susunLapangan(lineup).forEach { (tempat, starter) ->
            Column(
                Modifier.align(LETAK.getValue(tempat)).widthIn(max = 88.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                AvatarImage(starter.namaTampil, starter.pemain?.fotoUrl, size = 40.dp)
                Text(
                    "${starter.posisi} · ${starter.namaTampil.substringBefore(' ')}",
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
