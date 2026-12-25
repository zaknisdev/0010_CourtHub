package com.zaknis.courthub.data.remote

import com.zaknis.courthub.data.local.SettingsStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Mengganti scheme/host/port setiap request sesuai alamat server terkini,
 * jadi Retrofit tidak perlu dibuat ulang saat alamat diganti.
 */
class HostInterceptor(private val settingsStore: SettingsStore) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        // Aman memakai runBlocking: interceptor berjalan di thread OkHttp, bukan main thread.
        val server = runBlocking { settingsStore.serverUrl.first() }.toHttpUrlOrNull()
            ?: return chain.proceed(request)

        val url = request.url.newBuilder()
            .scheme(server.scheme)
            .host(server.host)
            .port(server.port)
            .build()
        return chain.proceed(request.newBuilder().url(url).build())
    }
}
