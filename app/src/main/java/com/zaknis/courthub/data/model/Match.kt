package com.zaknis.courthub.data.model

import com.zaknis.courthub.data.remote.dto.MatchDto
import com.zaknis.courthub.data.remote.dto.QuarterScoreDto
import com.zaknis.courthub.data.remote.dto.RecordDto
import com.zaknis.courthub.data.remote.dto.RosterPlayerDto
import java.time.LocalDate
import java.time.LocalTime

const val MAKS_ROSTER = 12

/** Skor baru bisa disimpan kalau roster minimal sekian pemain. */
const val MIN_ROSTER_SKOR = 5

// Nama enum sama dengan nilai di backend.
enum class JenisMatch(val label: String) {
    SPARRING("Sparring"),
    LIGA("Liga"),
    TURNAMEN("Turnamen"),
}

enum class StatusMatch(val label: String) {
    TERJADWAL("Terjadwal"),
    SELESAI("Selesai"),
    DIBATALKAN("Dibatalkan"),
}

enum class HasilMatch(val label: String) {
    MENANG("Menang"),
    KALAH("Kalah"),
}

data class Match(
    val id: Int,
    val lawan: String,
    val tanggal: LocalDate,
    val jam: LocalTime,
    val lokasi: String,
    val jenis: JenisMatch,
    val status: StatusMatch,
    val skor: Skor?,
    val hasil: HasilMatch?,
    val skorBabak: List<SkorBabak>,
    val punyaStatistik: Boolean,
) {
    val isDibatalkan: Boolean get() = status == StatusMatch.DIBATALKAN
}

data class Skor(val tim: Int, val lawan: Int)

data class SkorBabak(val babak: String, val tim: Int, val lawan: Int)

data class RosterPlayer(
    val id: Int,
    val nama: String,
    val nim: String,
    val posisi: String?,
    val nomorPunggung: Int?,
    val fotoUrl: String?,
    val punyaStatistik: Boolean,
)

data class MatchDetail(val match: Match, val roster: List<RosterPlayer>)

data class Rekor(val menang: Int, val kalah: Int, val totalSelesai: Int) {
    /** null = belum ada pertandingan yang selesai. */
    val persentaseMenang: Double?
        get() = if (totalSelesai == 0) null else menang * 100.0 / totalSelesai
}

/** Melempar exception kalau tanggal, jam, atau enum dari server tidak dikenal. */
fun MatchDto.toMatch() = Match(
    id = id,
    lawan = lawan,
    tanggal = LocalDate.parse(tanggal),
    jam = LocalTime.parse(jam),
    lokasi = lokasi,
    jenis = JenisMatch.valueOf(jenis),
    status = StatusMatch.valueOf(status),
    skor = if (skorTim != null && skorLawan != null) Skor(skorTim, skorLawan) else null,
    hasil = hasil?.let(HasilMatch::valueOf),
    skorBabak = skorKuarter.orEmpty().map { SkorBabak(it.babak, it.tim, it.lawan) },
    punyaStatistik = punyaStatistik,
)

fun MatchDto.toDetail() = MatchDetail(toMatch(), roster.orEmpty().map { it.toPlayer() })

private fun RosterPlayerDto.toPlayer() =
    RosterPlayer(id, nama, nim, posisi, nomorPunggung, fotoUrl, punyaStatistik)

fun RecordDto.toRekor() = Rekor(menang, kalah, totalSelesai)

fun SkorBabak.toDto() = QuarterScoreDto(babak, tim, lawan)
