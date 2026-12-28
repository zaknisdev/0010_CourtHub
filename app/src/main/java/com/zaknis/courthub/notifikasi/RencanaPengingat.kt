package com.zaknis.courthub.notifikasi

import com.zaknis.courthub.data.model.Schedule
import com.zaknis.courthub.util.ZONA_WIB
import java.time.Duration
import java.time.Instant

/** Pengingat muncul sekian lama sebelum latihan dimulai. */
val JARAK_PENGINGAT: Duration = Duration.ofHours(2)

/** Hanya jadwal sampai sekian hari ke depan yang dipasangi pengingat. */
const val HARI_PENGINGAT = 7L

val Schedule.waktuMulai: Instant
    get() = tanggal.atTime(jamMulai).atZone(ZONA_WIB).toInstant()

sealed interface RencanaPengingat {
    data class Pasang(val jeda: Duration) : RencanaPengingat
    data object Batalkan : RencanaPengingat

    /**
     * Waktu pengingatnya sudah lewat tetapi latihan belum mulai. Pengingat yang sudah terpasang
     * untuk jam mulai yang sama dibiarkan, karena bisa jadi hanya tertunda oleh sistem.
     */
    data object Biarkan : RencanaPengingat
}

fun rencanaPengingat(jadwal: Schedule, sekarang: Instant): RencanaPengingat {
    val mulai = jadwal.waktuMulai
    val batas = sekarang.atZone(ZONA_WIB).toLocalDate().plusDays(HARI_PENGINGAT)
    val jeda = Duration.between(sekarang, mulai - JARAK_PENGINGAT)
    return when {
        jadwal.isDibatalkan || jadwal.tanggal > batas || mulai <= sekarang ->
            RencanaPengingat.Batalkan
        jeda > Duration.ZERO -> RencanaPengingat.Pasang(jeda)
        else -> RencanaPengingat.Biarkan
    }
}

/** null = latihan sudah mulai, pengingatnya tidak berguna lagi. */
fun judulPengingat(mulai: Instant, sekarang: Instant): String? {
    val sisa = Duration.between(sekarang, mulai)
    return when {
        sisa <= Duration.ZERO -> null
        // Android bisa menunda pengingat saat perangkat lama tidak dipakai.
        sisa < Duration.ofMinutes(105) -> "Latihan sebentar lagi"
        else -> "Latihan 2 jam lagi"
    }
}
