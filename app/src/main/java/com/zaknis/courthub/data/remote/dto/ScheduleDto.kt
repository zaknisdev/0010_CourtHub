package com.zaknis.courthub.data.remote.dto

import com.google.gson.annotations.SerializedName

object ScheduleStatus {
    const val AKTIF = "AKTIF"
    const val DIBATALKAN = "DIBATALKAN"
}

data class ScheduleDto(
    @SerializedName("id") val id: Int,
    /** "YYYY-MM-DD" */
    @SerializedName("tanggal") val tanggal: String,
    /** "HH:mm" */
    @SerializedName("jam_mulai") val jamMulai: String,
    @SerializedName("jam_selesai") val jamSelesai: String,
    @SerializedName("lokasi") val lokasi: String,
    @SerializedName("materi") val materi: String?,
    @SerializedName("catatan") val catatan: String?,
    @SerializedName("berulang") val berulang: Boolean,
    @SerializedName("status") val status: String,
    // Backend memakai camelCase untuk punyaSesiPresensi.
    @SerializedName("punyaSesiPresensi") val punyaSesiPresensi: Boolean,
)

/** @property pagination null kalau diminta per bulan. */
data class SchedulePageDto(
    @SerializedName("items") val items: List<ScheduleDto>,
    @SerializedName("pagination") val pagination: PaginationDto?,
)

/**
 * Body tambah dan ubah jadwal. Field null tidak ikut dikirim. Saat mengubah, field opsional yang
 * dikosongkan harus berupa "", karena field yang tidak dikirim dianggap "tidak diubah".
 */
data class ScheduleRequest(
    @SerializedName("tanggal") val tanggal: String?,
    @SerializedName("jam_mulai") val jamMulai: String?,
    @SerializedName("jam_selesai") val jamSelesai: String?,
    @SerializedName("lokasi") val lokasi: String,
    @SerializedName("materi") val materi: String?,
    @SerializedName("catatan") val catatan: String?,
    @SerializedName("ulang_mingguan") val ulangMingguan: Int? = null,
)

data class CancelScheduleRequest(@SerializedName("alasan") val alasan: String?)
