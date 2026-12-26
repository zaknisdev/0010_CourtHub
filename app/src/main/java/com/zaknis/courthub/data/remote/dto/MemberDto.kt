package com.zaknis.courthub.data.remote.dto

import com.google.gson.annotations.SerializedName

object MemberStatus {
    const val MENUNGGU = "MENUNGGU"
    const val AKTIF = "AKTIF"
    const val NONAKTIF = "NONAKTIF"
}

/** Kode posisi yang diterima backend beserta kepanjangannya. */
val POSISI_BASKET = linkedMapOf(
    "PG" to "Point Guard",
    "SG" to "Shooting Guard",
    "SF" to "Small Forward",
    "PF" to "Power Forward",
    "C" to "Center",
)

data class MemberDto(
    @SerializedName("id") val id: Int,
    @SerializedName("nama") val nama: String,
    @SerializedName("nim") val nim: String,
    @SerializedName("email") val email: String,
    @SerializedName("no_hp") val noHp: String,
    @SerializedName("role") val role: String,
    @SerializedName("status") val status: String,
    @SerializedName("angkatan") val angkatan: Int,
    @SerializedName("posisi") val posisi: String?,
    @SerializedName("nomor_punggung") val nomorPunggung: Int?,
    @SerializedName("tinggi_cm") val tinggiCm: Int?,
    @SerializedName("foto_path") val fotoPath: String?,
    @SerializedName("harus_ganti_password") val harusGantiPassword: Boolean,
    @SerializedName("created_at") val createdAt: String?,
)

data class PaginationDto(
    @SerializedName("page") val page: Int,
    @SerializedName("limit") val limit: Int,
    @SerializedName("total") val total: Int,
    @SerializedName("totalPages") val totalPages: Int,
)

data class MemberPageDto(
    @SerializedName("items") val items: List<MemberDto>,
    @SerializedName("pagination") val pagination: PaginationDto,
)

/**
 * Body tambah dan ubah anggota. Field opsional yang kosong dikirim sebagai "" (bukan null):
 * Gson membuang null dari JSON, dan backend menganggap field yang tidak dikirim "tidak diubah",
 * sehingga posisi atau nomor punggung lama tidak akan pernah bisa dikosongkan.
 */
data class MemberRequest(
    @SerializedName("nama") val nama: String,
    @SerializedName("nim") val nim: String,
    @SerializedName("email") val email: String,
    @SerializedName("no_hp") val noHp: String,
    @SerializedName("angkatan") val angkatan: String,
    @SerializedName("posisi") val posisi: String,
    @SerializedName("nomor_punggung") val nomorPunggung: String,
    @SerializedName("tinggi_cm") val tinggiCm: String,
)

data class RejectRequest(@SerializedName("alasan") val alasan: String?)

data class ChangeRoleRequest(@SerializedName("role") val role: String)

// Backend memakai camelCase untuk passwordSementara.
data class CreatedMemberDto(
    @SerializedName("member") val member: MemberDto,
    @SerializedName("passwordSementara") val passwordSementara: String,
)

data class TempPasswordDto(@SerializedName("passwordSementara") val passwordSementara: String)
