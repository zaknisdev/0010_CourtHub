package com.zaknis.courthub.ui.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.zaknis.courthub.ui.theme.BlueDeep
import com.zaknis.courthub.ui.theme.BluePale
import com.zaknis.courthub.ui.theme.GreenDeep
import com.zaknis.courthub.ui.theme.GreenPale
import com.zaknis.courthub.ui.theme.Neutral900
import com.zaknis.courthub.ui.theme.Orange
import com.zaknis.courthub.ui.theme.OrangeNight
import com.zaknis.courthub.ui.theme.OrangePale
import com.zaknis.courthub.ui.theme.OrangeShade
import com.zaknis.courthub.ui.theme.PurpleDeep
import com.zaknis.courthub.ui.theme.PurplePale
import com.zaknis.courthub.ui.theme.TemaGelap
import com.zaknis.courthub.ui.theme.YellowDeep
import com.zaknis.courthub.ui.theme.YellowPale

/** Warna tetap tiap modul, dipakai sama di menu, kartu Beranda, dan notifikasi. */
enum class Nada(internal val pucat: Color, internal val gelap: Color) {
    ORANYE(OrangePale, OrangeShade),
    BIRU(BluePale, BlueDeep),
    HIJAU(GreenPale, GreenDeep),
    KUNING(YellowPale, YellowDeep),
    UNGU(PurplePale, PurpleDeep),
}

/** Ikon di atas kotak berwarna lembut. @param keterangan null = hanya hiasan. */
@Composable
fun IkonKotak(
    @DrawableRes icon: Int,
    nada: Nada,
    modifier: Modifier = Modifier,
    ukuran: Dp = 44.dp,
    keterangan: String? = null,
) {
    val dark = isSystemInDarkTheme()
    Surface(
        color = if (dark) nada.gelap else nada.pucat,
        contentColor = if (dark) nada.pucat else nada.gelap,
        shape = RoundedCornerShape(ukuran * 0.32f),
        modifier = modifier.size(ukuran),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(painterResource(icon), keterangan, Modifier.size(ukuran * 0.5f))
        }
    }
}

/**
 * Kartu gelap untuk satu hal terpenting di layar. Isinya selalu memakai skema warna gelap, jadi
 * tombol dan teks redup di dalamnya tetap kontras.
 */
@Composable
fun KartuUtama(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    isi: @Composable ColumnScope.() -> Unit,
) {
    val latar = if (isSystemInDarkTheme()) OrangeNight else Neutral900
    TemaGelap {
        val warna = CardDefaults.cardColors(latar, MaterialTheme.colorScheme.onSurface)
        val bentuk = MaterialTheme.shapes.large
        val kolom: @Composable ColumnScope.() -> Unit = {
            Column(
                Modifier.fillMaxWidth().garisLapangan().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                content = isi,
            )
        }
        if (onClick == null) {
            Card(modifier.fillMaxWidth(), bentuk, warna, content = kolom)
        } else {
            Card(onClick, modifier.fillMaxWidth(), shape = bentuk, colors = warna, content = kolom)
        }
    }
}

/** Kartu biasa. Jarak dalamnya diatur [isi]. */
@Composable
fun KartuPutih(modifier: Modifier = Modifier, isi: @Composable ColumnScope.() -> Unit) = Card(
    colors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    ),
    modifier = modifier.fillMaxWidth(),
    content = isi,
)

/** Area ring, garis lemparan bebas, dan garis tiga angka di sisi kanan. */
fun Modifier.garisLapangan(): Modifier = drawBehind {
    val garis = Stroke(1.5.dp.toPx())
    val warna = Orange.copy(alpha = 0.28f)
    val tengah = size.height / 2
    val panjang = 88.dp.toPx()
    val lebar = 72.dp.toPx()
    fun lingkaran(x: Float, radius: Float) =
        drawCircle(warna, radius, Offset(x, tengah), style = garis)

    drawRect(
        warna,
        Offset(size.width - panjang, tengah - lebar / 2),
        Size(panjang, lebar),
        style = garis,
    )
    lingkaran(size.width - panjang, lebar / 2)
    lingkaran(size.width - 14.dp.toPx(), 7.dp.toPx())
    lingkaran(size.width, 148.dp.toPx())
}
