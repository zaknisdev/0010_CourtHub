package com.zaknis.courthub.data.model

import com.zaknis.courthub.data.remote.dto.ActiveSessionDto
import com.zaknis.courthub.data.remote.dto.AttendanceDto
import com.zaknis.courthub.data.remote.dto.JadwalSesiDto
import com.zaknis.courthub.data.remote.dto.KehadiranDto
import com.zaknis.courthub.data.remote.dto.MyAttendanceItemDto
import com.zaknis.courthub.data.remote.dto.OrangDto
import com.zaknis.courthub.data.remote.dto.RecapItemDto
import com.zaknis.courthub.data.remote.dto.RingkasanDto
import com.zaknis.courthub.data.remote.dto.ScanResultDto
import com.zaknis.courthub.data.remote.dto.SessionDetailDto
import com.zaknis.courthub.data.remote.dto.SessionDto
import com.zaknis.courthub.util.parseWaktuWib
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** Isi QR adalah awalan ini diikuti kode sesi. */
const val AWALAN_QR = "COURTHUB:"

const val PANJANG_KODE = 6

/** Nama konstanta sama dengan nilai di backend. */
enum class StatusPresensi(val label: String) {
    HADIR("Hadir"),
    TERLAMBAT("Terlambat"),
    IZIN("Izin"),
    SAKIT("Sakit"),
    ALPA("Alpa");

    val isDatang: Boolean get() = this == HADIR || this == TERLAMBAT
    val butuhAlasan: Boolean get() = this == IZIN || this == SAKIT
}

data class JadwalSesi(
    val tanggal: LocalDate,
    val jamMulai: LocalTime,
    val jamSelesai: LocalTime,
    val lokasi: String,
    val materi: String?,
)

data class SesiPresensi(
    val id: Int,
    val scheduleId: Int,
    val isTerbuka: Boolean,
    val jadwal: JadwalSesi,
)

data class DetailSesi(
    val sesi: SesiPresensi,
    /** null kalau sesi sudah ditutup. */
    val kode: KodeSesi?,
    val ringkasan: RingkasanPresensi,
    val presensi: List<Presensi>,
    val belumPresensi: List<OrangPresensi>,
)

data class KodeSesi(val kode: String, val qrText: String)

data class OrangPresensi(
    val userId: Int,
    val nama: String,
    val nim: String,
    val fotoUrl: String?,
)

data class Presensi(
    val id: Int,
    val orang: OrangPresensi,
    val status: StatusPresensi,
    val waktu: LocalDateTime,
    val alasan: String?,
)

/** Sesi yang terbuka hari ini, dilihat dari user yang login. */
data class SesiAktif(
    val sesi: SesiPresensi,
    /** null = belum presensi. */
    val statusSaya: StatusPresensi?,
)

/** Jumlah presensi per status. */
data class RingkasanPresensi(private val jumlah: Map<StatusPresensi, Int>) {
    val total: Int get() = jumlah.values.sum()

    operator fun get(status: StatusPresensi): Int = jumlah[status] ?: 0
}

data class Kehadiran(
    val ringkasan: RingkasanPresensi,
    /** Dihitung backend dari sesi yang sudah ditutup, null kalau belum ada sesi seperti itu. */
    val persentase: Double?,
)

data class RekapAnggota(val orang: OrangPresensi, val kehadiran: Kehadiran)

data class RiwayatPresensi(
    val id: Int,
    val status: StatusPresensi,
    val waktu: LocalDateTime,
    val alasan: String?,
    val jadwal: JadwalSesi,
)

data class HasilScan(
    val status: StatusPresensi,
    val waktu: LocalDateTime,
    val jadwal: JadwalSesi,
)

/**
 * Membersihkan kode yang diketik atau ditempel: huruf besar, tanpa spasi atau tanda baca, dan
 * tanpa awalan QR.
 */
fun normalkanKode(teks: String): String =
    teks.trim().uppercase().removePrefix(AWALAN_QR)
        .filter { it in 'A'..'Z' || it in '0'..'9' }
        .take(PANJANG_KODE)

// Fungsi di bawah melempar exception kalau tanggal, jam, atau status dari server tidak dikenali.
// Semuanya dipanggil di dalam safeApiCall, jadi hasilnya Resource.Error.

private fun jadwalSesi(
    tanggal: String,
    jamMulai: String,
    jamSelesai: String,
    lokasi: String,
    materi: String?,
) = JadwalSesi(
    tanggal = LocalDate.parse(tanggal),
    jamMulai = LocalTime.parse(jamMulai),
    jamSelesai = LocalTime.parse(jamSelesai),
    lokasi = lokasi,
    materi = materi?.ifBlank { null },
)

internal fun JadwalSesiDto.toJadwalSesi() =
    jadwalSesi(tanggal, jamMulai, jamSelesai, lokasi, materi)

fun SessionDto.toSesi() = SesiPresensi(
    id = id,
    scheduleId = jadwal.id,
    isTerbuka = ditutupPada == null,
    jadwal = jadwal.toJadwalSesi(),
)

fun SessionDetailDto.toDetail(): DetailSesi {
    val sesi = session.toSesi()
    return DetailSesi(
        sesi = sesi,
        kode = session.kode?.takeIf { sesi.isTerbuka }?.let { KodeSesi(it, qrText) },
        ringkasan = ringkasan.toRingkasan(),
        presensi = attendances.map { it.toPresensi() },
        belumPresensi = belumPresensi.map { it.toOrang() },
    )
}

fun ActiveSessionDto.toSesiAktif() =
    SesiAktif(session.toSesi(), presensi?.let { StatusPresensi.valueOf(it.status) })

private fun OrangDto.toOrang() = OrangPresensi(id, nama, nim, fotoUrl)

private fun AttendanceDto.toPresensi() = Presensi(
    id = id,
    orang = user.toOrang(),
    status = StatusPresensi.valueOf(status),
    waktu = parseWaktuWib(waktu),
    alasan = alasan?.ifBlank { null },
)

private fun ringkasan(hadir: Int, terlambat: Int, izin: Int, sakit: Int, alpa: Int) =
    RingkasanPresensi(
        mapOf(
            StatusPresensi.HADIR to hadir,
            StatusPresensi.TERLAMBAT to terlambat,
            StatusPresensi.IZIN to izin,
            StatusPresensi.SAKIT to sakit,
            StatusPresensi.ALPA to alpa,
        )
    )

fun RingkasanDto.toRingkasan() = ringkasan(hadir, terlambat, izin, sakit, alpa)

fun KehadiranDto.toKehadiran() = Kehadiran(
    ringkasan(hadir, terlambat, izin, sakit, alpa),
    persentase.takeIf { totalSesi > 0 },
)

fun RecapItemDto.toRekap() = RekapAnggota(
    orang = OrangPresensi(id, nama, nim, fotoUrl),
    kehadiran = Kehadiran(
        ringkasan(hadir, terlambat, izin, sakit, alpa),
        persentase.takeIf { totalSesi > 0 },
    ),
)

fun MyAttendanceItemDto.toRiwayat() = RiwayatPresensi(
    id = id,
    status = StatusPresensi.valueOf(status),
    waktu = parseWaktuWib(waktu),
    alasan = alasan?.ifBlank { null },
    jadwal = jadwalSesi(tanggal, jamMulai, jamSelesai, lokasi, materi = null),
)

fun ScanResultDto.toHasil() = HasilScan(
    status = StatusPresensi.valueOf(status),
    waktu = parseWaktuWib(waktu),
    jadwal = jadwal.toJadwalSesi(),
)
