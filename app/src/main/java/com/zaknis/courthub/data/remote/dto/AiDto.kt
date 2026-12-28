package com.zaknis.courthub.data.remote.dto

import com.google.gson.JsonObject
import com.google.gson.annotations.SerializedName

/** Dipakai semua endpoint analisis, riwayat, dan `data.terakhir` pada error 503. */
data class AiAnalysisDto(
    @SerializedName("id") val id: Int,
    @SerializedName("tipe") val tipe: String,
    /** "pemain" atau "tim". */
    @SerializedName("scope") val scope: String,
    /** null untuk analisis tim. */
    @SerializedName("target") val target: StatPlayerDto?,
    /** Hanya untuk STARTING5. */
    @SerializedName("match") val match: AiMatchDto?,
    /** Bentuknya tergantung [tipe], lihat `toAnalysis()`. */
    @SerializedName("hasil") val hasil: JsonObject,
    /** Waktu ISO. */
    @SerializedName("dibuat_pada") val dibuatPada: String,
    @SerializedName("label") val label: String,
    // Hanya ada di jawaban POST, tidak ada di riwayat dan detail.
    @SerializedName("dariCache") val dariCache: Boolean?,
    @SerializedName("kuota") val kuota: AiUsageDto?,
)

data class AiMatchDto(
    @SerializedName("id") val id: Int,
    @SerializedName("lawan") val lawan: String,
    /** "YYYY-MM-DD" */
    @SerializedName("tanggal") val tanggal: String,
    @SerializedName("jenis") val jenis: String,
    @SerializedName("status") val status: String,
)

data class AiUsageDto(
    @SerializedName("terpakai") val terpakai: Int?,
    @SerializedName("batas") val batas: Int?,
)

// --- Isi `hasil` ---

data class AiEvaluationDto(
    @SerializedName("ringkasan") val ringkasan: String,
    @SerializedName("kekuatan") val kekuatan: List<String>,
    @SerializedName("kelemahan") val kelemahan: List<String>,
    @SerializedName("tren") val tren: AiTrendDto,
    @SerializedName("perbandingan_tim") val perbandinganTim: String,
)

data class AiTrendDto(
    /** "naik", "turun", atau "stabil". */
    @SerializedName("arah") val arah: String,
    @SerializedName("penjelasan") val penjelasan: String,
)

data class AiTrainingDto(
    @SerializedName("fokus") val fokus: List<String>,
    @SerializedName("frekuensi_per_minggu") val frekuensiPerMinggu: Int?,
    @SerializedName("program") val program: List<AiTrainingDayDto>,
    @SerializedName("catatan") val catatan: String,
)

data class AiTrainingDayDto(
    @SerializedName("hari") val hari: String,
    @SerializedName("fokus") val fokus: String,
    @SerializedName("latihan") val latihan: List<AiExerciseDto>,
)

data class AiExerciseDto(
    @SerializedName("nama") val nama: String,
    @SerializedName("durasi_menit") val durasiMenit: Int?,
    @SerializedName("set_repetisi") val setRepetisi: String,
    @SerializedName("deskripsi") val deskripsi: String,
)

data class AiStartingFiveDto(
    @SerializedName("lineup") val lineup: List<AiStarterDto>,
    @SerializedName("catatan") val catatan: String,
)

data class AiStarterDto(
    /** "P<n>", kode pemain yang dipakai saat meminta analisis. */
    @SerializedName("kode") val kode: String,
    /** null kalau akunnya sudah tidak ada. */
    @SerializedName("pemain") val pemain: StatPlayerDto?,
    /** Posisi yang disarankan, bisa berbeda dari posisi di profil pemain. */
    @SerializedName("posisi") val posisi: String,
    @SerializedName("alasan") val alasan: String,
)

// --- Riwayat, kuota, dan error ---

data class AiAnalysisPageDto(
    @SerializedName("items") val items: List<AiAnalysisDto>,
    @SerializedName("pagination") val pagination: PaginationDto,
)

/** Juga isi `data` pada error 429, tetapi tanpa `sisa`. */
data class AiQuotaDto(
    @SerializedName("terpakai") val terpakai: Int?,
    @SerializedName("batas") val batas: Int?,
    @SerializedName("sisa") val sisa: Int?,
    /** Waktu ISO. */
    @SerializedName("reset_pada") val resetPada: String?,
)

/** Isi `data` pada error 503. */
data class AiBusyDto(
    @SerializedName("terakhir") val terakhir: AiAnalysisDto?,
)

// --- Request ---

/** @property userId null = diri sendiri. */
data class AiEvaluationRequest(
    @SerializedName("user_id") val userId: Int?,
    @SerializedName("force") val force: Boolean,
)

data class AiTrainingRequest(
    @SerializedName("scope") val scope: String,
    @SerializedName("user_id") val userId: Int?,
    @SerializedName("force") val force: Boolean,
)

data class AiStartingFiveRequest(
    @SerializedName("match_id") val matchId: Int,
    @SerializedName("force") val force: Boolean,
)
