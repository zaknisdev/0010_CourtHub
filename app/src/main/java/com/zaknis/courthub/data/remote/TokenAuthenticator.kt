package com.zaknis.courthub.data.remote

import com.zaknis.courthub.data.local.TokenStore
import com.zaknis.courthub.data.remote.AuthInterceptor.Companion.BEARER_PREFIX
import com.zaknis.courthub.data.remote.AuthInterceptor.Companion.HEADER_AUTHORIZATION
import com.zaknis.courthub.data.remote.dto.RefreshRequest
import com.zaknis.courthub.data.remote.dto.TokenPairDto
import com.google.gson.stream.MalformedJsonException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import java.io.IOException

/**
 * Dipanggil OkHttp saat respons 401: memperbarui token lalu mengulang request.
 *
 * @param refreshApi HARUS memakai OkHttpClient terpisah tanpa authenticator ini. Selain mencegah
 *   loop, dispatcher-nya juga terpisah: kalau sama, request yang sedang menunggu di sini bisa
 *   menghabiskan kuota request per host sehingga /auth/refresh tidak pernah jalan (deadlock).
 */
class TokenAuthenticator(
    private val tokenStore: TokenStore,
    private val refreshApi: ApiService,
    private val onSessionExpired: () -> Unit,
) : Authenticator {

    private val mutex = Mutex()

    override fun authenticate(route: Route?, response: Response): Request? {
        // Tanpa header Authorization = endpoint publik (mis. password login salah) atau belum login.
        val failedToken = response.request.header(HEADER_AUTHORIZATION)?.removePrefix(BEARER_PREFIX)
            ?: return null
        // Request ini sudah pernah diulang dengan token baru; jangan refresh lagi.
        if (response.priorResponse?.code == 401) return null

        val newToken = runBlocking { mutex.withLock { obtainNewToken(failedToken) } } ?: return null
        return response.request.newBuilder()
            .header(HEADER_AUTHORIZATION, BEARER_PREFIX + newToken)
            .build()
    }

    private suspend fun obtainNewToken(failedToken: String): String? {
        // Sesi sudah dihapus request lain (refresh gagal) atau oleh logout.
        val currentToken = tokenStore.accessToken.first() ?: return null
        // Token sudah diperbarui request lain selagi menunggu mutex.
        if (currentToken != failedToken) return currentToken

        val oldRefreshToken = tokenStore.refreshToken.first() ?: return null
        val tokens = requestRefresh(oldRefreshToken)
        val accessToken = tokens?.accessToken
        val refreshToken = tokens?.refreshToken
        if (accessToken == null || refreshToken == null) {
            tokenStore.clear()
            onSessionExpired()
            return null
        }

        val replaced = tokenStore.replaceTokens(
            oldRefreshToken = oldRefreshToken,
            accessToken = accessToken,
            refreshToken = refreshToken,
        )
        return if (replaced) accessToken else null
    }

    /**
     * null = refresh ditolak, sesi berakhir.
     *
     * Error jaringan sengaja dilempar: belum tentu sesinya tidak valid, jadi token dipertahankan
     * dan request asal gagal sebagai error jaringan biasa.
     */
    private suspend fun requestRefresh(refreshToken: String): TokenPairDto? =
        try {
            refreshApi.refresh(RefreshRequest(refreshToken)).data
        } catch (_: MalformedJsonException) {
            null // turunan IOException, tapi server sebenarnya menjawab
        } catch (e: IOException) {
            throw e
        } catch (_: Exception) {
            null
        }
}
