package com.zaknis.courthub.data.remote.dto

import com.google.gson.annotations.SerializedName

object SessionStatus {
    const val TERBUKA = "terbuka"
    const val DITUTUP = "ditutup"
}

/** Jadwal ringkas di dalam sesi atau hasil scan. */
data class JadwalSesiDto(
    @SerializedName("id") val id: Int,
    @SerializedName("tanggal") val tanggal: String,
    @SerializedName("jam_mulai") val jamMulai: String,
    @SerializedName("jam_selesai") val jamSelesai: String,
    @SerializedName("lokasi") val lokasi: String,
    @SerializedName("materi") val materi: String?,
)

data class SessionDto(
    @SerializedName("id") val id: Int,
    /** Hanya dikirim untuk Pengurus. */
    @SerializedName("kode") val kode: String?,
    /** null = masih terbuka. */
    @SerializedName("ditutup_pada") val ditutupPada: String?,
    @SerializedName("jadwal") val jadwal: JadwalSesiDto,
)

data class SessionPageDto(
    @SerializedName("items") val items: List<SessionDto>,
    @SerializedName("pagination") val pagination: PaginationDto,
)

data class SessionDetailDto(
    @SerializedName("session") val session: SessionDto,
    @SerializedName("qrText") val qrText: String,
    @SerializedName("ringkasan") val ringkasan: RingkasanDto,
    @SerializedName("attendances") val attendances: List<AttendanceDto>,
    /** Kosong kalau sesi sudah ditutup. */
    @SerializedName("belum_presensi") val belumPresensi: List<OrangDto>,
)

data class AttendanceDto(
    @SerializedName("id") val id: Int,
    @SerializedName("status") val status: String,
    @SerializedName("waktu") val waktu: String,
    @SerializedName("alasan") val alasan: String?,
    @SerializedName("user") val user: OrangDto,
)

data class OrangDto(
    @SerializedName("id") val id: Int,
    @SerializedName("nama") val nama: String,
    @SerializedName("nim") val nim: String,
    @SerializedName("foto_url") val fotoUrl: String?,
)

data class ActiveSessionDto(
    @SerializedName("session") val session: SessionDto,
    /** null = belum presensi. */
    @SerializedName("presensi") val presensi: PresensiSayaDto?,
)

data class PresensiSayaDto(@SerializedName("status") val status: String)

data class OpenSessionRequest(@SerializedName("schedule_id") val scheduleId: Int)

/** Isi lainnya diabaikan karena layar sesi selalu mengambil detailnya sendiri. */
data class OpenedSessionDto(@SerializedName("session") val session: SessionDto)

/** Jumlah presensi per status. */
data class RingkasanDto(
    @SerializedName("hadir") val hadir: Int,
    @SerializedName("terlambat") val terlambat: Int,
    @SerializedName("izin") val izin: Int,
    @SerializedName("sakit") val sakit: Int,
    @SerializedName("alpa") val alpa: Int,
)

/**
 * Koreksi (PATCH, tanpa [userId]) atau catat manual (POST, dengan [userId]).
 * [alasan] null tidak ikut dikirim, dan alasan lama dihapus backend.
 */
data class RecordRequest(
    @SerializedName("user_id") val userId: Int?,
    @SerializedName("status") val status: String,
    @SerializedName("alasan") val alasan: String?,
)

data class RecapDto(@SerializedName("items") val items: List<RecapItemDto>)

data class RecapItemDto(
    @SerializedName("id") val id: Int,
    @SerializedName("nama") val nama: String,
    @SerializedName("nim") val nim: String,
    @SerializedName("foto_url") val fotoUrl: String?,
    @SerializedName("total_sesi") val totalSesi: Int,
    @SerializedName("hadir") val hadir: Int,
    @SerializedName("terlambat") val terlambat: Int,
    @SerializedName("izin") val izin: Int,
    @SerializedName("sakit") val sakit: Int,
    @SerializedName("alpa") val alpa: Int,
    @SerializedName("persentase_kehadiran") val persentase: Double,
)

data class ScanRequest(@SerializedName("kode") val kode: String)

data class ScanResultDto(
    @SerializedName("status") val status: String,
    @SerializedName("waktu") val waktu: String,
    @SerializedName("jadwal") val jadwal: JadwalSesiDto,
)

data class PermissionRequest(
    @SerializedName("session_id") val sessionId: Int,
    @SerializedName("status") val status: String,
    @SerializedName("alasan") val alasan: String,
)

/** Tanpa rentang tanggal, backend mengirim 30 hari terakhir. */
data class MyAttendanceDto(
    @SerializedName("periode") val periode: PeriodeDto,
    @SerializedName("ringkasan") val ringkasan: KehadiranDto,
    @SerializedName("items") val items: List<MyAttendanceItemDto>,
    @SerializedName("pagination") val pagination: PaginationDto,
)

data class PeriodeDto(
    @SerializedName("dari") val dari: String,
    @SerializedName("sampai") val sampai: String,
)

data class KehadiranDto(
    @SerializedName("total_sesi") val totalSesi: Int,
    @SerializedName("hadir") val hadir: Int,
    @SerializedName("terlambat") val terlambat: Int,
    @SerializedName("izin") val izin: Int,
    @SerializedName("sakit") val sakit: Int,
    @SerializedName("alpa") val alpa: Int,
    @SerializedName("persentase_kehadiran") val persentase: Double,
)

data class MyAttendanceItemDto(
    @SerializedName("id") val id: Int,
    @SerializedName("status") val status: String,
    @SerializedName("waktu") val waktu: String,
    @SerializedName("alasan") val alasan: String?,
    @SerializedName("tanggal") val tanggal: String,
    @SerializedName("jam_mulai") val jamMulai: String,
    @SerializedName("jam_selesai") val jamSelesai: String,
    @SerializedName("lokasi") val lokasi: String,
)
