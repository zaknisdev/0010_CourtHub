package com.zaknis.courthub.data.remote.dto

import com.google.gson.annotations.SerializedName

data class RegisterRequest(
    @SerializedName("nama") val nama: String,
    @SerializedName("nim") val nim: String,
    @SerializedName("email") val email: String,
    @SerializedName("password") val password: String,
    @SerializedName("konfirmasi_password") val konfirmasiPassword: String,
    @SerializedName("no_hp") val noHp: String,
    @SerializedName("angkatan") val angkatan: String,
)

data class LoginRequest(
    @SerializedName("email") val email: String,
    @SerializedName("password") val password: String,
)

// Backend memakai camelCase khusus untuk field token.
data class RefreshRequest(
    @SerializedName("refreshToken") val refreshToken: String,
)

data class ChangePasswordRequest(
    @SerializedName("password_lama") val passwordLama: String,
    @SerializedName("password_baru") val passwordBaru: String,
    @SerializedName("konfirmasi_password") val konfirmasiPassword: String,
)

// Field nullable: Gson mengisi null kalau field tidak dikirim, walaupun tipe Kotlin-nya non-null.
data class LoginDto(
    @SerializedName("accessToken") val accessToken: String?,
    @SerializedName("refreshToken") val refreshToken: String?,
    @SerializedName("user") val user: UserDto?,
)

data class TokenPairDto(
    @SerializedName("accessToken") val accessToken: String?,
    @SerializedName("refreshToken") val refreshToken: String?,
)

/** Field nullable di bagian bawah hanya dikirim oleh /auth/me dan /auth/register, tidak oleh login. */
data class UserDto(
    @SerializedName("id") val id: Int,
    @SerializedName("nama") val nama: String,
    @SerializedName("email") val email: String,
    @SerializedName("role") val role: String,
    @SerializedName("status") val status: String,
    @SerializedName("harus_ganti_password") val harusGantiPassword: Boolean,
    @SerializedName("foto_path") val fotoPath: String?,
    @SerializedName("nim") val nim: String?,
    @SerializedName("no_hp") val noHp: String?,
    @SerializedName("angkatan") val angkatan: Int?,
    @SerializedName("posisi") val posisi: String?,
    @SerializedName("nomor_punggung") val nomorPunggung: Int?,
    @SerializedName("tinggi_cm") val tinggiCm: Int?,
)
