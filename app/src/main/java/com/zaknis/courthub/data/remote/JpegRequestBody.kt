package com.zaknis.courthub.data.remote

import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody
import okio.BufferedSink
import kotlin.math.min

/**
 * Isi file JPEG yang melaporkan kemajuan pengirimannya.
 *
 * @param onProgres 0–1. Kembali dari awal kalau request diulang setelah token diperbarui.
 */
class JpegRequestBody(
    private val jpeg: ByteArray,
    private val onProgres: (Float) -> Unit,
) : RequestBody() {

    override fun contentType(): MediaType = "image/jpeg".toMediaType()

    override fun contentLength(): Long = jpeg.size.toLong()

    override fun writeTo(sink: BufferedSink) {
        var terkirim = 0
        while (terkirim < jpeg.size) {
            val jumlah = min(UKURAN_POTONGAN, jpeg.size - terkirim)
            sink.write(jpeg, terkirim, jumlah)
            terkirim += jumlah
            onProgres(terkirim.toFloat() / jpeg.size)
        }
    }

    private companion object {
        const val UKURAN_POTONGAN = 16 * 1024
    }
}
