package com.zaknis.courthub.data.remote

import com.zaknis.courthub.data.local.SettingsStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.Response

/** Alamat khusus untuk satu request, dipakai saat mengetes alamat yang belum disimpan. */
data class ServerOverride(val url: String)

/**
 * URL file di folder uploads backend. Host-nya sementara, diganti [HostInterceptor] saat dikirim.
 */
fun uploadUrl(path: String): String {
    val relative = path.replace('\\', '/').trimStart('/').removePrefix("uploads/")
    return SettingsStore.DEFAULT_SERVER_URL.removeSuffix("api/") + "uploads/" + relative
}

/**
 * Mengganti scheme/host/port setiap request sesuai alamat server terkini,
 * jadi Retrofit tidak perlu dibuat ulang saat alamat diganti.
 */
class HostInterceptor(private val settingsStore: SettingsStore) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        // Aman memakai runBlocking: interceptor berjalan di thread OkHttp, bukan main thread.
        val serverUrl = request.tag(ServerOverride::class.java)?.url
            ?: runBlocking { settingsStore.serverUrl.first() }
        val server = serverUrl.toHttpUrlOrNull()
            ?: return chain.proceed(request)

        val url = request.url.newBuilder()
            .scheme(server.scheme)
            .host(server.host)
            .port(server.port)
            .build()
        return chain.proceed(request.newBuilder().url(url).build())
    }
}
