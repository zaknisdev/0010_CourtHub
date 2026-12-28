package com.zaknis.courthub.data.model

import com.zaknis.courthub.data.remote.dto.LeaderboardItemDto
import com.zaknis.courthub.data.remote.dto.MatchStatsDto
import com.zaknis.courthub.data.remote.dto.MemberDto
import com.zaknis.courthub.data.remote.dto.PlayerStatsDto
import com.zaknis.courthub.data.remote.dto.PlayerSummaryDto
import com.zaknis.courthub.data.remote.dto.StatDto
import com.zaknis.courthub.data.remote.dto.StatPlayerDto
import com.zaknis.courthub.data.remote.dto.StatRequest
import com.zaknis.courthub.data.remote.dto.StatSearchItemDto
import com.zaknis.courthub.data.remote.dto.StatSummaryDto
import com.zaknis.courthub.data.remote.dto.TrendDto
import java.time.LocalDate

/** @property kode nilai parameter `kategori` di backend. */
enum class KategoriStat(val label: String, val kode: String, val isPersen: Boolean = false) {
    PPG("PPG", "ppg"),
    RPG("RPG", "rpg"),
    APG("APG", "apg"),
    SPG("SPG", "spg"),
    BPG("BPG", "bpg"),
    FG("FG%", "fg_pct", isPersen = true),
    TP("3PT%", "tp_pct", isPersen = true),
    FT("FT%", "ft_pct", isPersen = true),
    EFF("EFF", "eff"),
}

data class Pemain(
    val id: Int,
    val nama: String,
    val posisi: String?,
    val nomorPunggung: Int?,
    val fotoUrl: String?,
)

/** @property nilai null per kategori kalau belum ada datanya. */
data class RingkasanStat(val games: Int, val nilai: Map<KategoriStat, Double?>)

data class TitikTren(
    val tanggal: LocalDate,
    val lawan: String,
    val poin: Int,
    val rebound: Int,
    val assist: Int,
    val eff: Int,
)

/** Statistik satu pemain di satu pertandingan. */
data class BarisStat(
    val id: Int,
    val tanggal: LocalDate,
    val lawan: String,
    val angka: BoxScore,
    val eff: Int,
)

data class StatPemain(
    val pemain: Pemain,
    val ringkasan: RingkasanStat,
    /** Urut dari pertandingan terlama. */
    val tren: List<TitikTren>,
    val gameLog: List<BarisStat>,
)

data class PemainRingkas(
    val pemain: Pemain,
    val games: Int,
    val ppg: Double,
    val rpg: Double,
    val apg: Double,
)

data class HasilCari(
    val statId: Int,
    val pemainId: Int,
    val nama: String,
    val tanggal: LocalDate,
    val lawan: String,
    val poin: Int,
    val rebound: Int,
    val assist: Int,
    val eff: Int,
)

data class PeringkatPemain(
    val rank: Int,
    val pemain: Pemain,
    val nilai: Double,
    val games: Int,
)

/** @property angka null = belum diisi. */
data class StatRoster(val pemain: Pemain, val statId: Int?, val angka: BoxScore?)

data class StatMatch(val lawan: String, val skorTim: Int, val roster: List<StatRoster>)

fun StatPlayerDto.toPemain() = Pemain(id, nama, posisi, nomorPunggung, fotoUrl)

fun MemberDto.toPemain() = Pemain(id, nama, posisi, nomorPunggung, fotoUrl)

fun StatDto.toBoxScore(): BoxScore = mapOf(
    StatField.MENIT to menit,
    StatField.PF to pf,
    StatField.FGM to fgm,
    StatField.FGA to fga,
    StatField.TPM to tpm,
    StatField.TPA to tpa,
    StatField.FTM to ftm,
    StatField.FTA to fta,
    StatField.OREB to oreb,
    StatField.DREB to dreb,
    StatField.AST to ast,
    StatField.STL to stl,
    StatField.BLK to blk,
    StatField.TOV to tov,
)

fun BoxScore.toRequest(userId: Int? = null) = StatRequest(
    userId = userId,
    menit = getValue(StatField.MENIT),
    fgm = getValue(StatField.FGM),
    fga = getValue(StatField.FGA),
    tpm = getValue(StatField.TPM),
    tpa = getValue(StatField.TPA),
    ftm = getValue(StatField.FTM),
    fta = getValue(StatField.FTA),
    oreb = getValue(StatField.OREB),
    dreb = getValue(StatField.DREB),
    ast = getValue(StatField.AST),
    stl = getValue(StatField.STL),
    blk = getValue(StatField.BLK),
    tov = getValue(StatField.TOV),
    pf = getValue(StatField.PF),
)

fun MatchStatsDto.toStatMatch() = StatMatch(
    lawan = match.lawan,
    skorTim = skorTim ?: 0,
    roster = rows.map { StatRoster(it.user.toPemain(), it.stat?.id, it.stat?.toBoxScore()) },
)

private fun StatDto.toBaris() = BarisStat(
    id = id,
    tanggal = LocalDate.parse(requireNotNull(tanggal)),
    lawan = requireNotNull(lawan),
    angka = toBoxScore(),
    eff = requireNotNull(eff),
)

fun StatSearchItemDto.toHasilCari() = HasilCari(
    statId = statId,
    pemainId = pemain.id,
    nama = pemain.nama,
    tanggal = LocalDate.parse(tanggal),
    lawan = lawan,
    poin = poin,
    rebound = reb,
    assist = ast,
    eff = eff,
)

private fun StatSummaryDto.toRingkasan() = RingkasanStat(
    games = games,
    nilai = mapOf(
        KategoriStat.PPG to ppg,
        KategoriStat.RPG to rpg,
        KategoriStat.APG to apg,
        KategoriStat.SPG to spg,
        KategoriStat.BPG to bpg,
        KategoriStat.FG to fgPct,
        KategoriStat.TP to tpPct,
        KategoriStat.FT to ftPct,
        KategoriStat.EFF to eff,
        // Rata-rata 0 dari nol pertandingan bukan nilai yang sebenarnya.
    ).mapValues { (_, nilai) -> nilai.takeIf { games > 0 } },
)

private fun TrendDto.toTitik() =
    TitikTren(LocalDate.parse(tanggal), lawan, poin, reb, ast, eff)

fun PlayerStatsDto.toStatPemain() = StatPemain(
    pemain = player.toPemain(),
    ringkasan = ringkasan.toRingkasan(),
    tren = tren.map { it.toTitik() },
    gameLog = gameLog.map { it.toBaris() },
)

fun PlayerSummaryDto.toPemainRingkas() = PemainRingkas(
    pemain = Pemain(id, nama, posisi, nomorPunggung, fotoUrl),
    games = games,
    ppg = ppg,
    rpg = rpg,
    apg = apg,
)

fun LeaderboardItemDto.toPeringkat() = PeringkatPemain(rank, user.toPemain(), nilai, games)
