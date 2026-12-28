package com.zaknis.courthub.data.model

import com.zaknis.courthub.data.remote.dto.NewNotificationsDto
import com.zaknis.courthub.data.remote.dto.NotificationDto
import java.time.Instant

// Nama enum sama dengan nilai di backend.
enum class TipeNotifikasi(val label: String) {
    JADWAL("Jadwal"),
    PENGINGAT("Pengingat"),
    PERTANDINGAN("Pertandingan"),
    IURAN("Iuran"),
}

data class Notifikasi(
    val id: Int,
    val judul: String,
    val isi: String,
    val tipe: TipeNotifikasi,
    val dibaca: Boolean,
    val dibuatPada: Instant,
)

/** @property latestId dipakai sebagai titik awal sinkronisasi berikutnya. */
data class NotifikasiBaru(val items: List<Notifikasi>, val latestId: Int)

fun NotificationDto.toNotifikasi() = Notifikasi(
    id = id,
    judul = judul,
    isi = isi,
    // Satu tipe baru di backend tidak boleh membuat sinkronisasi berhenti selamanya.
    tipe = TipeNotifikasi.entries.find { it.name == tipe } ?: TipeNotifikasi.PENGINGAT,
    dibaca = dibaca,
    dibuatPada = Instant.parse(createdAt),
)

fun NewNotificationsDto.toNotifikasiBaru() = NotifikasiBaru(
    items = items.orEmpty().map { it.toNotifikasi() },
    latestId = latestId.wajib("latest_id"),
)
