package com.zaknis.courthub.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.ImageLoader
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.zaknis.courthub.R
import com.zaknis.courthub.util.buildBuktiUrl

/** Diisi MainActivity. Hanya loader ini yang mengirim token untuk mengambil gambar bukti. */
val LocalBuktiImageLoader = staticCompositionLocalOf<ImageLoader> {
    error("LocalBuktiImageLoader belum diisi")
}

/** Cukup tajam saat diperbesar, tetapi foto raksasa tidak menghabiskan memori. */
private const val SISI_DECODE = 2048

private enum class Muat { PROSES, BERHASIL, GAGAL }

/** Gambar bukti bayar dari server, dengan indikator memuat dan tombol coba lagi. */
@Composable
fun BuktiImage(paymentId: Int, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var percobaan by remember(paymentId) { mutableIntStateOf(0) }
    var muat by remember(paymentId, percobaan) { mutableStateOf(Muat.PROSES) }

    Box(modifier, contentAlignment = Alignment.Center) {
        // Kunci baru membuat AsyncImage meminta ulang gambarnya.
        key(paymentId, percobaan) {
            AsyncImage(
                model = remember {
                    ImageRequest.Builder(context)
                        .data(buildBuktiUrl(paymentId))
                        .size(SISI_DECODE)
                        .build()
                },
                contentDescription = stringResource(R.string.umum_bukti_pembayaran),
                imageLoader = LocalBuktiImageLoader.current,
                contentScale = ContentScale.Fit,
                onSuccess = { muat = Muat.BERHASIL },
                onError = { muat = Muat.GAGAL },
                modifier = Modifier.fillMaxSize(),
            )
        }
        when (muat) {
            Muat.PROSES -> CircularProgressIndicator()
            Muat.GAGAL -> Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(16.dp),
            ) {
                Text(
                    stringResource(R.string.umum_gambar_bukti_gagal_dimuat),
                    textAlign = TextAlign.Center,
                )
                OutlinedButton(onClick = { percobaan++ }) {
                    Text(stringResource(R.string.umum_coba_lagi), color = LocalContentColor.current)
                }
            }
            Muat.BERHASIL -> Unit
        }
    }
}

/** Bukti bayar layar penuh: cubit atau ketuk dua kali untuk memperbesar, geser untuk melihat. */
@Composable
fun BuktiDialog(paymentId: Int, onDismiss: () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        var zoom by remember { mutableStateOf(Zoom()) }
        CompositionLocalProvider(LocalContentColor provides Color.White) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .pointerInput(Unit) {
                        detectTransformGestures { titik, geser, kali, _ ->
                            zoom = zoom.ubah(titik, geser, kali, size.toSize())
                        }
                    }
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onDoubleTap = { titik ->
                                zoom = zoom.ketukDuaKali(titik, size.toSize())
                            },
                        )
                    },
            ) {
                BuktiImage(
                    paymentId,
                    Modifier.fillMaxSize().graphicsLayer {
                        scaleX = zoom.skala
                        scaleY = zoom.skala
                        translationX = zoom.geser.x
                        translationY = zoom.geser.y
                    },
                )
                FilledIconButton(
                    onClick = onDismiss,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = Color.Black.copy(alpha = 0.6f),
                        contentColor = Color.White,
                    ),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .safeDrawingPadding()
                        .padding(8.dp),
                ) {
                    Icon(
                        painterResource(R.drawable.ic_close),
                        contentDescription = stringResource(R.string.umum_tutup),
                    )
                }
            }
        }
    }
}

/** @property geser pergeseran gambar dari tengah layar, dalam piksel. */
internal data class Zoom(val skala: Float = 1f, val geser: Offset = Offset.Zero) {

    /** Memperbesar [kali] lipat dengan [titik] tetap di bawah jari, tanpa melewati tepi gambar. */
    fun ubah(titik: Offset, geserJari: Offset, kali: Float, layar: Size): Zoom {
        val skalaBaru = (skala * kali).coerceIn(1f, SKALA_MAKS)
        val dariTengah = titik - Offset(layar.width / 2, layar.height / 2)
        val baru = dariTengah - (dariTengah - geser) * (skalaBaru / skala) + geserJari
        val batasX = layar.width * (skalaBaru - 1) / 2
        val batasY = layar.height * (skalaBaru - 1) / 2
        return Zoom(
            skalaBaru,
            Offset(baru.x.coerceIn(-batasX, batasX), baru.y.coerceIn(-batasY, batasY)),
        )
    }

    fun ketukDuaKali(titik: Offset, layar: Size): Zoom =
        if (skala > 1f) Zoom() else ubah(titik, Offset.Zero, SKALA_KETUK, layar)

    private companion object {
        const val SKALA_MAKS = 5f
        const val SKALA_KETUK = 2.5f
    }
}
