package com.zaknis.courthub.ui.screen.attendance

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.core.graphics.createBitmap
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.zaknis.courthub.R

/** Gambar QR hitam putih. Beri latar putih dan jarak di sekelilingnya supaya mudah terbaca. */
@Composable
fun QrImage(teks: String, modifier: Modifier = Modifier) {
    val bitmap = remember(teks) { buatQr(teks) }
    Image(
        bitmap = bitmap,
        contentDescription = stringResource(R.string.presensi_qr_presensi),
        contentScale = ContentScale.Fit,
        // Tanpa penghalusan, supaya tepi kotak tetap tajam saat diperbesar.
        filterQuality = FilterQuality.None,
        modifier = modifier,
    )
}

/** Satu piksel per kotak QR; ukuran sebenarnya diatur saat digambar. */
private fun buatQr(teks: String): ImageBitmap {
    val opsi = mapOf(
        EncodeHintType.MARGIN to 0,
        // Tetap terbaca walaupun sampai sekitar 25% tertutup, mis. karena pantulan cahaya.
        // Untuk isi sependek "COURTHUB:ABC234", jumlah kotaknya sama dengan level terendah.
        EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.Q,
    )
    val matrix = QRCodeWriter().encode(teks, BarcodeFormat.QR_CODE, 0, 0, opsi)
    val piksel = IntArray(matrix.width * matrix.height) { i ->
        if (matrix[i % matrix.width, i / matrix.width]) {
            android.graphics.Color.BLACK
        } else {
            android.graphics.Color.WHITE
        }
    }
    return Bitmap.createBitmap(piksel, matrix.width, matrix.height, Bitmap.Config.ARGB_8888)
        .asImageBitmap()
}
