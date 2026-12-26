package com.zaknis.courthub.data.remote.dto

import com.google.gson.annotations.SerializedName

data class StatPlayerDto(
    @SerializedName("id") val id: Int,
    @SerializedName("nama") val nama: String,
    @SerializedName("posisi") val posisi: String?,
    @SerializedName("nomor_punggung") val nomorPunggung: Int?,
    @SerializedName("foto_url") val fotoUrl: String?,
)

/** Statistik satu pemain di satu pertandingan. */
data class StatDto(
    /** Bernama `stat_id` di game log. */
    @SerializedName("id", alternate = ["stat_id"]) val id: Int,
    @SerializedName("menit") val menit: Int,
    @SerializedName("fgm") val fgm: Int,
    @SerializedName("fga") val fga: Int,
    @SerializedName("tpm") val tpm: Int,
    @SerializedName("tpa") val tpa: Int,
    @SerializedName("ftm") val ftm: Int,
    @SerializedName("fta") val fta: Int,
    @SerializedName("oreb") val oreb: Int,
    @SerializedName("dreb") val dreb: Int,
    @SerializedName("ast") val ast: Int,
    @SerializedName("stl") val stl: Int,
    @SerializedName("blk") val blk: Int,
    @SerializedName("tov") val tov: Int,
    @SerializedName("pf") val pf: Int,
    // Tiga field ini hanya ada di game log.
    @SerializedName("tanggal") val tanggal: String?,
    @SerializedName("lawan") val lawan: String?,
    @SerializedName("eff") val eff: Int?,
)

data class MatchStatsDto(
    @SerializedName("match") val match: StatMatchDto,
    @SerializedName("rows") val rows: List<MatchStatRowDto>,
    @SerializedName("skor_tim") val skorTim: Int?,
)

data class StatMatchDto(@SerializedName("lawan") val lawan: String)

/** @property stat null = statistik pemain ini belum diisi. */
data class MatchStatRowDto(
    @SerializedName("user") val user: StatPlayerDto,
    @SerializedName("stat") val stat: StatDto?,
)

/** Poin tidak dikirim karena dihitung server. */
data class StatRequest(
    /** null (tidak dikirim) saat mengubah satu statistik lewat id-nya. */
    @SerializedName("user_id") val userId: Int?,
    @SerializedName("menit") val menit: Int,
    @SerializedName("fgm") val fgm: Int,
    @SerializedName("fga") val fga: Int,
    @SerializedName("tpm") val tpm: Int,
    @SerializedName("tpa") val tpa: Int,
    @SerializedName("ftm") val ftm: Int,
    @SerializedName("fta") val fta: Int,
    @SerializedName("oreb") val oreb: Int,
    @SerializedName("dreb") val dreb: Int,
    @SerializedName("ast") val ast: Int,
    @SerializedName("stl") val stl: Int,
    @SerializedName("blk") val blk: Int,
    @SerializedName("tov") val tov: Int,
    @SerializedName("pf") val pf: Int,
)

data class MatchStatsRequest(@SerializedName("stats") val stats: List<StatRequest>)

/** @property peringatan terisi kalau total poin pemain berbeda dengan skor tim. */
data class SavedStatsDto(@SerializedName("peringatan") val peringatan: String?)

/** Rata-rata bernilai 0 kalau belum ada pertandingan; persentase null kalau belum menembak. */
data class StatSummaryDto(
    @SerializedName("games") val games: Int,
    @SerializedName("ppg") val ppg: Double,
    @SerializedName("rpg") val rpg: Double,
    @SerializedName("apg") val apg: Double,
    @SerializedName("spg") val spg: Double,
    @SerializedName("bpg") val bpg: Double,
    @SerializedName("fg_pct") val fgPct: Double?,
    @SerializedName("tp_pct") val tpPct: Double?,
    @SerializedName("ft_pct") val ftPct: Double?,
    @SerializedName("eff") val eff: Double,
)

data class TrendDto(
    @SerializedName("tanggal") val tanggal: String,
    @SerializedName("lawan") val lawan: String,
    @SerializedName("poin") val poin: Int,
    @SerializedName("reb") val reb: Int,
    @SerializedName("ast") val ast: Int,
    @SerializedName("eff") val eff: Int,
)

data class PlayerStatsDto(
    @SerializedName("player") val player: StatPlayerDto,
    @SerializedName("ringkasan") val ringkasan: StatSummaryDto,
    @SerializedName("tren") val tren: List<TrendDto>,
    @SerializedName("game_log") val gameLog: List<StatDto>,
)

data class PlayerSummaryDto(
    @SerializedName("id") val id: Int,
    @SerializedName("nama") val nama: String,
    @SerializedName("posisi") val posisi: String?,
    @SerializedName("nomor_punggung") val nomorPunggung: Int?,
    @SerializedName("foto_url") val fotoUrl: String?,
    @SerializedName("games") val games: Int,
    @SerializedName("ppg") val ppg: Double,
    @SerializedName("rpg") val rpg: Double,
    @SerializedName("apg") val apg: Double,
)

data class PlayerSummaryPageDto(
    @SerializedName("items") val items: List<PlayerSummaryDto>,
    @SerializedName("pagination") val pagination: PaginationDto,
)

data class LeaderboardItemDto(
    @SerializedName("rank") val rank: Int,
    @SerializedName("user") val user: StatPlayerDto,
    @SerializedName("nilai") val nilai: Double,
    @SerializedName("games") val games: Int,
)

data class LeaderboardDto(@SerializedName("items") val items: List<LeaderboardItemDto>)

data class StatSearchItemDto(
    @SerializedName("stat_id") val statId: Int,
    @SerializedName("tanggal") val tanggal: String,
    @SerializedName("lawan") val lawan: String,
    @SerializedName("pemain") val pemain: StatSearchPlayerDto,
    @SerializedName("poin") val poin: Int,
    @SerializedName("reb") val reb: Int,
    @SerializedName("ast") val ast: Int,
    @SerializedName("eff") val eff: Int,
)

data class StatSearchPlayerDto(
    @SerializedName("id") val id: Int,
    @SerializedName("nama") val nama: String,
)

data class StatSearchPageDto(
    @SerializedName("items") val items: List<StatSearchItemDto>,
    @SerializedName("pagination") val pagination: PaginationDto,
)
