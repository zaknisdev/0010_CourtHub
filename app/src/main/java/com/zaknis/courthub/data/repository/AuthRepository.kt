package com.zaknis.courthub.data.repository

import com.zaknis.courthub.data.local.TokenStore
import com.zaknis.courthub.data.local.UserSummary
import com.zaknis.courthub.data.remote.ApiService
import com.zaknis.courthub.data.remote.dto.ApiResponse
import com.zaknis.courthub.data.remote.dto.ChangePasswordRequest
import com.zaknis.courthub.data.remote.dto.LoginDto
import com.zaknis.courthub.data.remote.dto.LoginRequest
import com.zaknis.courthub.data.remote.dto.RegisterRequest
import com.zaknis.courthub.data.remote.dto.UserDto
import com.zaknis.courthub.util.Resource
import com.zaknis.courthub.util.safeApiCall
import com.zaknis.courthub.util.safeApiCallNoData
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class AuthRepository(
    private val api: ApiService,
    private val tokenStore: TokenStore,
) {
    val isLoggedIn: Flow<Boolean> = tokenStore.refreshToken.map { it != null }

    val currentUser: Flow<UserSummary?> = tokenStore.user

    suspend fun login(email: String, password: String): Resource<UserDto> {
        val result = safeApiCall {
            val response = api.login(LoginRequest(email.trim(), password))
            // Diubah di dalam safeApiCall supaya respons yang tidak lengkap menjadi Resource.Error.
            ApiResponse(response.success, response.message, response.data?.toSession())
        }
        return when (result) {
            is Resource.Success -> {
                val session = result.data
                tokenStore.save(session.accessToken, session.refreshToken, session.summary)
                Resource.Success(session.user, result.message)
            }
            is Resource.Error -> result
        }
    }

    suspend fun register(request: RegisterRequest): Resource<UserDto> =
        safeApiCall { api.register(request) }

    /** Mengambil data user terbaru sekaligus memperbarui ringkasan yang tersimpan. */
    suspend fun me(): Resource<UserDto> {
        val result = safeApiCall { api.me() }
        if (result is Resource.Success) tokenStore.updateUser(result.data.toSummary())
        return result
    }

    /**
     * Untuk endpoint yang dibatasi per peran. 403 berarti role yang tersimpan sudah usang (mis.
     * baru diturunkan Pengurus lain), jadi data user diambil ulang supaya tampilan dan
     * SessionGuard mengikuti peran yang baru.
     */
    suspend fun <T> cekPeran(result: Resource<T>): Resource<T> {
        if (result is Resource.Error && result.code == 403) me()
        return result
    }

    /** Token lokal SELALU dihapus, walaupun API gagal atau coroutine dibatalkan. */
    suspend fun logout(): Resource<Unit> =
        try {
            safeApiCallNoData { api.logout() }
        } finally {
            clearSession()
        }

    /** Menghapus sesi di perangkat ini saja, tanpa memanggil API. */
    suspend fun clearSession() = withContext(NonCancellable) { tokenStore.clear() }

    /** Kalau berhasil, sesi lokal ikut dihapus karena backend mencabut refresh token. */
    suspend fun changePassword(
        passwordLama: String,
        passwordBaru: String,
        konfirmasiPassword: String,
    ): Resource<Unit> {
        val request = ChangePasswordRequest(passwordLama, passwordBaru, konfirmasiPassword)
        val result = safeApiCallNoData { api.changePassword(request) }
        if (result is Resource.Success) clearSession()
        return result
    }

    private class Session(
        val accessToken: String,
        val refreshToken: String,
        val user: UserDto,
        val summary: UserSummary,
    )

    /** null kalau respons login tidak lengkap. */
    private fun LoginDto.toSession(): Session? {
        return Session(
            accessToken = accessToken ?: return null,
            refreshToken = refreshToken ?: return null,
            user = user ?: return null,
            summary = user.toSummary(),
        )
    }
}

/**
 * Mengambil data dari endpoint yang dibatasi per peran, lalu mengubahnya ke model.
 * Diubah di dalam safeApiCall supaya tanggal yang formatnya salah menjadi Resource.Error.
 */
internal suspend fun <D, T : Any> AuthRepository.ambil(
    call: suspend () -> ApiResponse<D>,
    ubah: (D & Any) -> T,
): Resource<T> = cekPeran(
    safeApiCall {
        val response = call()
        ApiResponse(response.success, response.message, response.data?.let(ubah))
    }
)

/** Aksi pada endpoint yang dibatasi per peran, isi `data`-nya diabaikan. */
internal suspend fun AuthRepository.aksi(call: suspend () -> ApiResponse<*>): Resource<Unit> =
    cekPeran(safeApiCallNoData(call))

internal fun UserDto.toSummary() =
    UserSummary(id, nama, role, status, harusGantiPassword, fotoUrl)
