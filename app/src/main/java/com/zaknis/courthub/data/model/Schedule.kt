package com.zaknis.courthub.data.model

import com.zaknis.courthub.data.remote.dto.ScheduleDto
import com.zaknis.courthub.data.remote.dto.ScheduleStatus
import java.time.LocalDate
import java.time.LocalTime

/** Jadwal latihan dengan tanggal dan jam yang sudah berupa java.time. */
data class Schedule(
    val id: Int,
    val tanggal: LocalDate,
    val jamMulai: LocalTime,
    val jamSelesai: LocalTime,
    val lokasi: String,
    val materi: String?,
    val catatan: String?,
    val berulang: Boolean,
    val isDibatalkan: Boolean,
    val punyaSesiPresensi: Boolean,
)

data class SchedulePage(val items: List<Schedule>, val totalPages: Int)

/** Melempar DateTimeParseException kalau format tanggal atau jam dari server salah. */
fun ScheduleDto.toSchedule() = Schedule(
    id = id,
    tanggal = LocalDate.parse(tanggal),
    jamMulai = LocalTime.parse(jamMulai),
    jamSelesai = LocalTime.parse(jamSelesai),
    lokasi = lokasi,
    materi = materi?.ifBlank { null },
    catatan = catatan?.ifBlank { null },
    berulang = berulang,
    isDibatalkan = status == ScheduleStatus.DIBATALKAN,
    punyaSesiPresensi = punyaSesiPresensi,
)
