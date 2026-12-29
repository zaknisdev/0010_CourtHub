package com.zaknis.courthub.util

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

val LOCALE_INDONESIA: Locale = Locale.forLanguageTag("id-ID")

private val TANGGAL_LENGKAP = DateTimeFormatter.ofPattern("EEEE, d MMM yyyy", LOCALE_INDONESIA)
private val TANGGAL = DateTimeFormatter.ofPattern("d MMM yyyy", LOCALE_INDONESIA)
private val TANGGAL_TANPA_TAHUN = DateTimeFormatter.ofPattern("d MMM", LOCALE_INDONESIA)
private val BULAN = DateTimeFormatter.ofPattern("MMMM yyyy", LOCALE_INDONESIA)
private val JAM = DateTimeFormatter.ofPattern("HH.mm", LOCALE_INDONESIA)
private val JAM_API = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)

/** "Sabtu, 26 Des 2026" */
fun LocalDate.formatLengkap(): String = format(TANGGAL_LENGKAP)

/** "26 Des 2026" */
fun LocalDate.formatTanggal(): String = format(TANGGAL)

/** "26 Des 2026–2 Jan 2027", atau satu tanggal saja kalau keduanya sama. */
fun formatRentang(dari: LocalDate, sampai: LocalDate): String =
    if (dari == sampai) dari.format(TANGGAL) else "${dari.format(TANGGAL)}–${sampai.format(TANGGAL)}"

/** Bagian yang sama tidak diulang: "1–31 Des 2026", "1 Okt–31 Des 2026", "1 Des 2026–5 Jan 2027". */
fun formatRentangRingkas(dari: LocalDate, sampai: LocalDate): String = when {
    dari == sampai || dari.year != sampai.year -> formatRentang(dari, sampai)
    dari.month == sampai.month -> "${dari.dayOfMonth}–${sampai.format(TANGGAL)}"
    else -> "${dari.format(TANGGAL_TANPA_TAHUN)}–${sampai.format(TANGGAL)}"
}

/** "Desember 2026" */
fun YearMonth.formatBulan(): String = format(BULAN)

/** "16.00" */
fun LocalTime.formatJam(): String = format(JAM)

/** "16.00–18.00" */
fun formatJam(mulai: LocalTime, selesai: LocalTime): String =
    "${mulai.formatJam()}–${selesai.formatJam()}"

/** Jadwal dan presensi selalu berarti waktu Jakarta, apa pun zona waktu perangkatnya. */
val ZONA_WIB = ZoneId.of("Asia/Jakarta")

fun hariIniWib(): LocalDate = LocalDate.now(ZONA_WIB)

/** Mengubah waktu ISO dari backend, mis. "2026-12-26T09:05:00.000Z" menjadi 16.05 WIB. */
fun parseWaktuWib(iso: String): LocalDateTime =
    OffsetDateTime.parse(iso).atZoneSameInstant(ZONA_WIB).toLocalDateTime()

/** "28 Des 2026, 12.51" */
fun LocalDateTime.formatWaktu(): String = "${toLocalDate().formatTanggal()}, ${toLocalTime().formatJam()}"

/** "5 menit lalu"; setelah seminggu menjadi tanggalnya. */
fun waktuRelatif(waktu: Instant, sekarang: Instant): String {
    val jarak = Duration.between(waktu, sekarang)
    return when {
        jarak < Duration.ofMinutes(1) -> "Baru saja"
        jarak < Duration.ofHours(1) -> "${jarak.toMinutes()} menit lalu"
        jarak < Duration.ofDays(1) -> "${jarak.toHours()} jam lalu"
        jarak < Duration.ofDays(7) -> "${jarak.toDays()} hari lalu"
        else -> waktu.atZone(ZONA_WIB).toLocalDate().formatTanggal()
    }
}

/** "16:00", format yang dipakai backend. */
fun LocalTime.toApi(): String = format(JAM_API)

/** Selalu satu desimal: 12.53 → "12,5", 12.0 → "12,0" */
fun formatAngka(nilai: Double): String = "%.1f".format(LOCALE_INDONESIA, nilai)

/** 1234 byte → "1,2 KB" */
fun formatUkuran(byte: Long): String = "${formatAngka(byte / 1024.0)} KB"

/** 85.7 → "85,7%", 80.0 → "80%" */
fun formatPersen(nilai: Double): String =
    if (nilai % 1.0 == 0.0) "${nilai.toInt()}%" else "${formatAngka(nilai)}%"
