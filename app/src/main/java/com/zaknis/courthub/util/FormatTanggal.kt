package com.zaknis.courthub.util

import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

val LOCALE_INDONESIA: Locale = Locale.forLanguageTag("id-ID")

private val TANGGAL_LENGKAP = DateTimeFormatter.ofPattern("EEEE, d MMM yyyy", LOCALE_INDONESIA)
private val TANGGAL = DateTimeFormatter.ofPattern("d MMM yyyy", LOCALE_INDONESIA)
private val BULAN = DateTimeFormatter.ofPattern("MMMM yyyy", LOCALE_INDONESIA)
private val JAM = DateTimeFormatter.ofPattern("HH.mm", LOCALE_INDONESIA)
private val JAM_API = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)

/** "Sabtu, 26 Des 2026" */
fun LocalDate.formatLengkap(): String = format(TANGGAL_LENGKAP)

/** "26 Des 2026–2 Jan 2027", atau satu tanggal saja kalau keduanya sama. */
fun formatRentang(dari: LocalDate, sampai: LocalDate): String =
    if (dari == sampai) dari.format(TANGGAL) else "${dari.format(TANGGAL)}–${sampai.format(TANGGAL)}"

/** "Desember 2026" */
fun YearMonth.formatBulan(): String = format(BULAN)

/** "16.00" */
fun LocalTime.formatJam(): String = format(JAM)

/** "16.00–18.00" */
fun formatJam(mulai: LocalTime, selesai: LocalTime): String =
    "${mulai.formatJam()}–${selesai.formatJam()}"

/** "16:00", format yang dipakai backend. */
fun LocalTime.toApi(): String = format(JAM_API)
