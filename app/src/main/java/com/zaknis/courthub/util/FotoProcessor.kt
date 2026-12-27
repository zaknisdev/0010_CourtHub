package com.zaknis.courthub.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import androidx.core.graphics.createBitmap
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import kotlin.math.max
import kotlin.math.roundToInt

/** Menyiapkan foto dari galeri sebelum dikirim, supaya tidak melewati batas 2 MB di backend. */
class FotoProcessor(context: Context) {

    private val resolver = context.applicationContext.contentResolver

    /**
     * @param sisiMaks sisi terpanjang hasilnya, dalam piksel.
     * @return JPEG yang sudah tegak, dikecilkan, dan di bawah 2 MB, atau null kalau gambarnya
     * tidak bisa dibaca.
     */
    suspend fun siapkan(uri: Uri, sisiMaks: Int = SISI_FOTO): ByteArray? =
        withContext(Dispatchers.IO) {
            try {
                val bitmap = decode(uri, sisiMaks) ?: return@withContext null
                val hasil = rapikan(bitmap, orientasi(uri), sisiMaks)
                bitmap.recycle()
                try {
                    kompres(hasil)
                } finally {
                    hasil.recycle()
                }
            } catch (_: IOException) {
                null
            } catch (_: SecurityException) {
                null // izin baca Uri sudah dicabut
            }
        }

    /** Kualitasnya diturunkan bertahap sampai ukurannya di bawah batas backend. */
    private fun kompres(bitmap: Bitmap): ByteArray? {
        for (kualitas in KUALITAS_JPEG downTo KUALITAS_MIN step 10) {
            val output = ByteArrayOutputStream()
            if (!bitmap.compress(Bitmap.CompressFormat.JPEG, kualitas, output)) return null
            if (output.size() < UKURAN_MAKS) return output.toByteArray()
        }
        return null
    }

    private fun decode(uri: Uri, sisiMaks: Int): Bitmap? {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        buka(uri) { BitmapFactory.decodeStream(it, null, options) }
        if (options.outWidth <= 0 || options.outHeight <= 0) return null

        options.inJustDecodeBounds = false
        options.inSampleSize = sampleSize(max(options.outWidth, options.outHeight), sisiMaks)
        return buka(uri) { BitmapFactory.decodeStream(it, null, options) }
    }

    private fun orientasi(uri: Uri): Int = buka(uri) {
        ExifInterface(it)
            .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
    } ?: ExifInterface.ORIENTATION_NORMAL

    private fun <T> buka(uri: Uri, block: (InputStream) -> T): T? =
        resolver.openInputStream(uri)?.use(block)

    /** Mengecilkan dan menegakkan gambar dalam satu kali gambar ulang. */
    private fun rapikan(source: Bitmap, orientasi: Int, sisiMaks: Int): Bitmap {
        val matrix = Matrix().apply {
            when (orientasi) {
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> postScale(-1f, 1f)
                ExifInterface.ORIENTATION_ROTATE_180 -> postRotate(180f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> postScale(1f, -1f)
                ExifInterface.ORIENTATION_TRANSPOSE -> {
                    postRotate(90f)
                    postScale(-1f, 1f)
                }
                ExifInterface.ORIENTATION_ROTATE_90 -> postRotate(90f)
                ExifInterface.ORIENTATION_TRANSVERSE -> {
                    postRotate(-90f)
                    postScale(-1f, 1f)
                }
                ExifInterface.ORIENTATION_ROTATE_270 -> postRotate(-90f)
            }
        }
        val skala = (sisiMaks.toFloat() / max(source.width, source.height)).coerceAtMost(1f)
        matrix.postScale(skala, skala)

        // Rotasi memindahkan gambar ke koordinat negatif, jadi digeser kembali ke (0, 0).
        val batas = RectF(0f, 0f, source.width.toFloat(), source.height.toFloat())
        matrix.mapRect(batas)
        matrix.postTranslate(-batas.left, -batas.top)

        val hasil = createBitmap(
            batas.width().roundToInt().coerceAtLeast(1),
            batas.height().roundToInt().coerceAtLeast(1),
        )
        Canvas(hasil).apply {
            drawColor(Color.WHITE) // JPEG tidak punya transparansi, tanpa ini latar PNG jadi hitam
            drawBitmap(source, matrix, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
        }
        return hasil
    }

    companion object {
        const val MSG_GAGAL_DIBACA = "Foto tidak bisa dibaca. Pilih foto lain"

        /** Lebih besar dari foto profil supaya tulisan di tangkapan layar bukti tetap terbaca. */
        const val SISI_BUKTI = 1920

        private const val SISI_FOTO = 1080
        private const val KUALITAS_JPEG = 85
        private const val KUALITAS_MIN = 45
        private const val UKURAN_MAKS = 2 * 1024 * 1024
    }
}

/** Pangkat dua terbesar yang hasilnya masih minimal [maks], untuk menghemat memori saat decode. */
internal fun sampleSize(sisiTerpanjang: Int, maks: Int): Int {
    var sample = 1
    while (sisiTerpanjang / (sample * 2) >= maks) sample *= 2
    return sample
}
