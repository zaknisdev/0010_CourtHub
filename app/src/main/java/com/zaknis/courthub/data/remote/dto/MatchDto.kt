package com.zaknis.courthub.data.remote.dto

import com.google.gson.annotations.SerializedName

data class MatchDto(
    @SerializedName("id") val id: Int,
    @SerializedName("lawan") val lawan: String,
    /** "YYYY-MM-DD" */
    @SerializedName("tanggal") val tanggal: String,
    /** "HH:mm" */
    @SerializedName("jam") val jam: String,
    @SerializedName("lokasi") val lokasi: String,
    @SerializedName("jenis") val jenis: String,
    @SerializedName("status") val status: String,
    // Skor dan hasil null selama pertandingan belum selesai.
    @SerializedName("skor_tim") val skorTim: Int?,
    @SerializedName("skor_lawan") val skorLawan: Int?,
    @SerializedName("hasil") val hasil: String?,
    @SerializedName("skor_kuarter") val skorKuarter: List<QuarterScoreDto>?,
    // Backend memakai camelCase untuk punyaStatistik.
    @SerializedName("punyaStatistik") val punyaStatistik: Boolean,
    /** Hanya ada di detail pertandingan. */
    @SerializedName("roster") val roster: List<RosterPlayerDto>?,
)

/** @property babak "Q1".."Q4", lalu "OT1" dan seterusnya. */
data class QuarterScoreDto(
    @SerializedName("babak") val babak: String,
    @SerializedName("tim") val tim: Int,
    @SerializedName("lawan") val lawan: Int,
)

data class RosterPlayerDto(
    @SerializedName("id") val id: Int,
    @SerializedName("nama") val nama: String,
    @SerializedName("nim") val nim: String,
    @SerializedName("posisi") val posisi: String?,
    @SerializedName("nomor_punggung") val nomorPunggung: Int?,
    @SerializedName("foto_url") val fotoUrl: String?,
    @SerializedName("punyaStatistik") val punyaStatistik: Boolean,
)

data class RecordDto(
    @SerializedName("menang") val menang: Int,
    @SerializedName("kalah") val kalah: Int,
    @SerializedName("total_selesai") val totalSelesai: Int,
)

data class MatchPageDto(
    @SerializedName("items") val items: List<MatchDto>,
    @SerializedName("pagination") val pagination: PaginationDto,
    @SerializedName("rekor") val rekor: RecordDto,
)

data class MatchRequest(
    @SerializedName("lawan") val lawan: String,
    @SerializedName("tanggal") val tanggal: String,
    @SerializedName("jam") val jam: String,
    @SerializedName("lokasi") val lokasi: String,
    @SerializedName("jenis") val jenis: String,
)

data class RosterRequest(@SerializedName("user_ids") val userIds: List<Int>)

data class ScoreRequest(@SerializedName("skor_kuarter") val skorKuarter: List<QuarterScoreDto>)

data class CancelMatchRequest(@SerializedName("alasan") val alasan: String?)
