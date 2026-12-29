package com.zaknis.courthub.data.remote.dto

import com.google.gson.annotations.SerializedName

data class PengurusDashboardDto(
    @SerializedName("anggota_aktif") val anggotaAktif: Int?,
    @SerializedName("pendaftar_menunggu") val pendaftarMenunggu: Int?,
    /** null = belum ada latihan mendatang. */
    @SerializedName("latihan_berikutnya") val latihan: JadwalSesiDto?,
    /** null = tidak ada sesi yang terbuka hari ini. */
    @SerializedName("sesi_presensi_terbuka") val sesiTerbuka: OpenSessionSummaryDto?,
    @SerializedName("rata_kehadiran_bulan_ini") val rataKehadiran: Double?,
    @SerializedName("pertandingan_berikutnya") val pertandingan: NextMatchDto?,
    @SerializedName("rekor") val rekor: DashboardRecordDto?,
    @SerializedName("iuran") val iuran: DashboardFeeDto?,
    @SerializedName("notifikasi_belum_dibaca") val belumDibaca: Int?,
)

data class AnggotaDashboardDto(
    @SerializedName("latihan_berikutnya") val latihan: JadwalSesiDto?,
    @SerializedName("sesi_presensi_terbuka") val sesiTerbuka: OpenSessionSummaryDto?,
    @SerializedName("kehadiran_saya") val kehadiran: MyAttendanceSummaryDto?,
    /** null = belum punya statistik. */
    @SerializedName("statistik_saya") val statistik: MyStatSummaryDto?,
    @SerializedName("pertandingan_berikutnya") val pertandingan: NextMatchDto?,
    @SerializedName("iuran_saya") val iuran: MyFeeDashboardDto?,
    @SerializedName("notifikasi_belum_dibaca") val belumDibaca: Int?,
)

data class OpenSessionSummaryDto(
    @SerializedName("id") val id: Int,
    @SerializedName("jadwal") val jadwal: JadwalSesiDto,
    /** Hanya di dashboard anggota, null = belum presensi. */
    @SerializedName("status_presensi_saya") val statusSaya: String?,
)

data class NextMatchDto(
    @SerializedName("id") val id: Int,
    @SerializedName("lawan") val lawan: String,
    @SerializedName("tanggal") val tanggal: String,
    @SerializedName("jam") val jam: String,
    @SerializedName("lokasi") val lokasi: String,
    @SerializedName("jenis") val jenis: String,
    @SerializedName("jumlah_roster") val jumlahRoster: Int,
    /** Hanya di dashboard anggota. */
    @SerializedName("saya_di_roster") val sayaDiRoster: Boolean?,
)

data class DashboardRecordDto(
    @SerializedName("menang") val menang: Int,
    @SerializedName("kalah") val kalah: Int,
)

data class DashboardFeeDto(
    @SerializedName("total_tunggakan") val totalTunggakan: Long?,
    @SerializedName("jumlah_penunggak") val jumlahPenunggak: Int,
    @SerializedName("menunggu_verifikasi") val menungguVerifikasi: Int,
)

/** Persentasenya dihitung dari [hadir] + [terlambat]. */
data class MyAttendanceSummaryDto(
    @SerializedName("persentase") val persentase: Double?,
    @SerializedName("hadir") val hadir: Int,
    @SerializedName("terlambat") val terlambat: Int,
    @SerializedName("total_sesi") val totalSesi: Int,
)

data class MyStatSummaryDto(
    @SerializedName("games") val games: Int,
    @SerializedName("ppg") val ppg: Double,
    @SerializedName("rpg") val rpg: Double,
    @SerializedName("apg") val apg: Double,
    @SerializedName("eff") val eff: Double,
)

data class MyFeeDashboardDto(
    @SerializedName("belum_lunas") val belumLunas: Int,
    @SerializedName("total_belum_lunas") val totalBelumLunas: Long?,
    @SerializedName("menunggu_verifikasi") val menungguVerifikasi: Int,
    /** null = semua sudah lunas. */
    @SerializedName("tagihan_terdekat") val tagihanTerdekat: NearestFeeDto?,
)

data class NearestFeeDto(
    @SerializedName("periode") val periode: String,
    @SerializedName("nominal") val nominal: Long,
    @SerializedName("jatuh_tempo") val jatuhTempo: String,
    @SerializedName("status") val status: String,
)
