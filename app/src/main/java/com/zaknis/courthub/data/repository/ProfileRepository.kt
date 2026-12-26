package com.zaknis.courthub.data.repository

import com.zaknis.courthub.data.local.SettingsStore
import com.zaknis.courthub.data.local.TokenStore
import com.zaknis.courthub.data.remote.ApiService
import com.zaknis.courthub.data.remote.dto.FotoDto
import com.zaknis.courthub.data.remote.dto.ProfileRequest
import com.zaknis.courthub.data.remote.dto.UserDto
import com.zaknis.courthub.util.Resource
import com.zaknis.courthub.util.safeApiCall
import kotlinx.coroutines.flow.first
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody

/** Profil milik user yang sedang login. Ringkasan di TokenStore ikut diperbarui. */
class ProfileRepository(
    private val api: ApiService,
    private val tokenStore: TokenStore,
    private val settingsStore: SettingsStore,
) {
    suspend fun profil(): Resource<UserDto> = simpanRingkasan(safeApiCall { api.profile() })

    /** Parameter null berarti tidak diubah. */
    suspend fun ubah(noHp: String?, tinggiCm: String?): Resource<UserDto> =
        simpanRingkasan(safeApiCall { api.updateProfile(ProfileRequest(noHp, tinggiCm)) })

    suspend fun gantiFoto(jpeg: ByteArray): Resource<FotoDto> =
        simpanFotoSendiri(safeApiCall { api.uploadProfilePhoto(fotoPart(jpeg)) })

    suspend fun hapusFoto(): Resource<FotoDto> =
        simpanFotoSendiri(safeApiCall { api.deleteProfilePhoto() })

    /** Dipanggil setelah foto [userId] berubah di server, juga untuk foto anggota lain. */
    suspend fun onFotoBerubah(userId: Int, fotoUrl: String?) {
        // Saat dihapus versinya tetap, supaya foto lama tidak diminta lagi dari server.
        if (fotoUrl != null) settingsStore.tandaiFotoDiubah()
        tokenStore.updateFoto(userId, fotoUrl)
    }

    private suspend fun simpanRingkasan(result: Resource<UserDto>): Resource<UserDto> {
        if (result is Resource.Success) tokenStore.updateUser(result.data.toSummary())
        return result
    }

    private suspend fun simpanFotoSendiri(result: Resource<FotoDto>): Resource<FotoDto> {
        val userId = tokenStore.user.first()?.id
        if (result is Resource.Success && userId != null) {
            onFotoBerubah(userId, result.data.fotoUrl)
        }
        return result
    }
}

/** Ekstensi nama file wajib ada: backend mencocokkannya dengan tipe file. */
internal fun fotoPart(jpeg: ByteArray): MultipartBody.Part = MultipartBody.Part.createFormData(
    "foto",
    "foto.jpg",
    jpeg.toRequestBody("image/jpeg".toMediaType()),
)
