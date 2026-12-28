package com.zaknis.courthub.data.remote

import okhttp3.Interceptor
import okhttp3.Response
import java.util.concurrent.TimeUnit

/**
 * Memperpanjang waktu tunggu jawaban khusus endpoint /ai, karena backend menunggu layanan AI dulu.
 * Endpoint lain dan waktu tunggu koneksi tidak berubah, jadi server mati tetap cepat ketahuan.
 */
class AiTimeoutInterceptor(private val batasDetik: Int = BATAS_DETIK) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (SEGMEN_AI !in request.url.pathSegments) return chain.proceed(request)
        return chain.withReadTimeout(batasDetik, TimeUnit.SECONDS).proceed(request)
    }

    companion object {
        /** Backend bisa mencoba layanan AI dua kali, masing-masing sampai 30 detik. */
        const val BATAS_DETIK = 70
        private const val SEGMEN_AI = "ai"
    }
}
