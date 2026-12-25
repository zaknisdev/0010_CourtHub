package com.zaknis.courthub.data.remote

import com.zaknis.courthub.data.local.TokenStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response

/** Menambahkan header Authorization ke semua request selain endpoint publik. */
class AuthInterceptor(private val tokenStore: TokenStore) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (PUBLIC_PATHS.any { request.url.encodedPath.endsWith(it) }) {
            return chain.proceed(request)
        }

        val token = runBlocking { tokenStore.accessToken.first() }
            ?: return chain.proceed(request)
        return chain.proceed(
            request.newBuilder().header(HEADER_AUTHORIZATION, BEARER_PREFIX + token).build()
        )
    }

    companion object {
        const val HEADER_AUTHORIZATION = "Authorization"
        const val BEARER_PREFIX = "Bearer "
        private val PUBLIC_PATHS = listOf("/auth/login", "/auth/register", "/auth/refresh", "/health")
    }
}
