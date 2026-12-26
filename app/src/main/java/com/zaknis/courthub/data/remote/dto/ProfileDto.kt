package com.zaknis.courthub.data.remote.dto

import com.google.gson.annotations.SerializedName

/**
 * Field null tidak dikirim (dibuang Gson), artinya tidak diubah. Backend menolak nilai kosong,
 * jadi tinggi yang sudah terisi tidak bisa dikosongkan lagi lewat profil.
 */
data class ProfileRequest(
    @SerializedName("no_hp") val noHp: String?,
    @SerializedName("tinggi_cm") val tinggiCm: String?,
)

/** Hasil ganti atau hapus foto, null kalau fotonya dihapus. */
data class FotoDto(@SerializedName("foto_url") val fotoUrl: String?)
