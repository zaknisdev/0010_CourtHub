package com.zaknis.courthub.data.model

import com.zaknis.courthub.data.remote.dto.AnggotaDashboardDto
import com.zaknis.courthub.data.remote.dto.JadwalSesiDto
import com.zaknis.courthub.data.remote.dto.MyFeeDashboardDto
import com.zaknis.courthub.data.remote.dto.NextMatchDto
import com.zaknis.courthub.data.remote.dto.OpenSessionSummaryDto
import com.zaknis.courthub.data.remote.dto.PengurusDashboardDto
import java.time.LocalDate
import java.time.LocalTime

data class Latihan(val id: Int, val jadwal: JadwalSesi)

data class SesiTerbuka(
    val id: Int,
    val latihan: Latihan,
    /** Hanya diisi di dashboard anggota, null = belum presensi. */
    val statusSaya: StatusPresensi?,
)

data class PertandinganBerikutnya(
    val id: Int,
    val lawan: String,
    val tanggal: LocalDate,
    val jam: LocalTime,
    val lokasi: String,
    val jenis: JenisMatch,
    val jumlahRoster: Int,
    val sayaDiRoster: Boolean,
)

data class DashboardPengurus(
    val anggotaAktif: Int,
    val pendaftarMenunggu: Int,
    /** Latihan terdekat yang belum mulai. */
    val latihan: Latihan?,
    val sesiTerbuka: SesiTerbuka?,
    val rataKehadiran: Double,
    val pertandingan: PertandinganBerikutnya?,
    val menang: Int,
    val kalah: Int,
    val totalTunggakan: Long,
    val jumlahPenunggak: Int,
    val menungguVerifikasi: Int,
) {
    /** Sesi hanya bisa dibuka pada hari latihannya. */
    fun bisaBukaSesi(hariIni: LocalDate): Boolean =
        latihan != null && latihan.jadwal.tanggal == hariIni && sesiTerbuka?.latihan?.id != latihan.id
}

data class DashboardAnggota(
    val latihan: Latihan?,
    val sesiTerbuka: SesiTerbuka?,
    val kehadiran: KehadiranSaya,
    val statistik: StatistikSaya?,
    val pertandingan: PertandinganBerikutnya?,
    val iuran: IuranBelumLunas,
)

data class KehadiranSaya(
    /** null = belum ada sesi yang selesai. */
    val persentase: Double?,
    val hadir: Int,
    val terlambat: Int,
    val totalSesi: Int,
)

data class StatistikSaya(
    val games: Int,
    val ppg: Double,
    val rpg: Double,
    val apg: Double,
    val eff: Double,
)

data class IuranBelumLunas(
    val jumlah: Int,
    val total: Long,
    val menungguVerifikasi: Int,
    val terdekat: TagihanTerdekat?,
)

data class TagihanTerdekat(
    val periode: String,
    val nominal: Long,
    val jatuhTempo: LocalDate,
    val status: StatusBayar,
)

/**
 * Sesi yang terbuka untuk latihan yang sedang berjalan. Latihan itu bukan lagi "berikutnya", jadi
 * sesinya butuh kartu sendiri.
 */
fun SesiTerbuka?.selain(latihan: Latihan?): SesiTerbuka? = this?.takeIf { it.latihan.id != latihan?.id }

// Fungsi di bawah melempar exception kalau isi respons tidak dikenali. Semuanya dipanggil di dalam
// safeApiCall, jadi hasilnya Resource.Error.

private fun JadwalSesiDto.toLatihan() = Latihan(id, toJadwalSesi())

private fun OpenSessionSummaryDto.toSesiTerbuka() =
    SesiTerbuka(id, jadwal.toLatihan(), statusSaya?.let(StatusPresensi::valueOf))

private fun NextMatchDto.toPertandingan() = PertandinganBerikutnya(
    id = id,
    lawan = lawan,
    tanggal = LocalDate.parse(tanggal),
    jam = LocalTime.parse(jam),
    lokasi = lokasi,
    jenis = JenisMatch.valueOf(jenis),
    jumlahRoster = jumlahRoster,
    sayaDiRoster = sayaDiRoster ?: false,
)

fun PengurusDashboardDto.toDashboard(): DashboardPengurus {
    val rekor = rekor.wajib("rekor")
    val iuran = iuran.wajib("iuran")
    return DashboardPengurus(
        anggotaAktif = anggotaAktif.wajib("anggota_aktif"),
        pendaftarMenunggu = pendaftarMenunggu.wajib("pendaftar_menunggu"),
        latihan = latihan?.toLatihan(),
        sesiTerbuka = sesiTerbuka?.toSesiTerbuka(),
        rataKehadiran = rataKehadiran.wajib("rata_kehadiran_bulan_ini"),
        pertandingan = pertandingan?.toPertandingan(),
        menang = rekor.menang,
        kalah = rekor.kalah,
        totalTunggakan = iuran.totalTunggakan.wajib("total_tunggakan"),
        jumlahPenunggak = iuran.jumlahPenunggak,
        menungguVerifikasi = iuran.menungguVerifikasi,
    )
}

fun AnggotaDashboardDto.toDashboard(): DashboardAnggota {
    val kehadiran = kehadiran.wajib("kehadiran_saya")
    return DashboardAnggota(
        latihan = latihan?.toLatihan(),
        sesiTerbuka = sesiTerbuka?.toSesiTerbuka(),
        kehadiran = KehadiranSaya(
            persentase = kehadiran.persentase.takeIf { kehadiran.totalSesi > 0 },
            hadir = kehadiran.hadir,
            terlambat = kehadiran.terlambat,
            totalSesi = kehadiran.totalSesi,
        ),
        statistik = statistik?.let { StatistikSaya(it.games, it.ppg, it.rpg, it.apg, it.eff) },
        pertandingan = pertandingan?.toPertandingan(),
        iuran = iuran.wajib("iuran_saya").toIuran(),
    )
}

private fun MyFeeDashboardDto.toIuran() = IuranBelumLunas(
    jumlah = belumLunas,
    total = totalBelumLunas.wajib("total_belum_lunas"),
    menungguVerifikasi = menungguVerifikasi,
    terdekat = tagihanTerdekat?.let {
        TagihanTerdekat(
            periode = it.periode,
            nominal = it.nominal,
            jatuhTempo = LocalDate.parse(it.jatuhTempo),
            status = StatusBayar.valueOf(it.status),
        )
    },
)
