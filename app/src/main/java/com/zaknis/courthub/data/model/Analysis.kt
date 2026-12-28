package com.zaknis.courthub.data.model

import com.google.gson.Gson
import com.zaknis.courthub.data.remote.dto.AiAnalysisDto
import com.zaknis.courthub.data.remote.dto.AiEvaluationDto
import com.zaknis.courthub.data.remote.dto.AiMatchDto
import com.zaknis.courthub.data.remote.dto.AiQuotaDto
import com.zaknis.courthub.data.remote.dto.AiStartingFiveDto
import com.zaknis.courthub.data.remote.dto.AiTrainingDto
import com.zaknis.courthub.data.remote.dto.AiUsageDto
import com.zaknis.courthub.util.parseWaktuWib
import java.time.LocalDate
import java.time.LocalDateTime

// Nama enum sama dengan nilai di backend.
enum class TipeAnalisis(val label: String) {
    EVALUASI("Evaluasi"),
    LATIHAN("Latihan"),
    STARTING5("Starting Five"),
}

/** @property kode nilai `scope` di backend. */
enum class ScopeAnalisis(val label: String, val kode: String) {
    PEMAIN("Pemain", "pemain"),
    TIM("Tim", "tim"),
}

/** @property kode nilai `tren.arah` di backend. */
enum class ArahTren(val label: String, val kode: String) {
    NAIK("Naik", "naik"),
    TURUN("Turun", "turun"),
    STABIL("Stabil", "stabil"),
}

data class Analysis(
    val id: Int,
    val scope: ScopeAnalisis,
    /** null untuk analisis tim. */
    val target: Pemain?,
    /** Hanya untuk starting five. */
    val match: MatchAnalisis?,
    val hasil: HasilAnalisis,
    /** WIB */
    val dibuatPada: LocalDateTime,
    /** Keterangan bahwa ini rekomendasi AI. Wajib ditampilkan bersama hasilnya. */
    val label: String,
    /** true = hasil tersimpan karena datanya belum berubah, kuota tidak terpakai. */
    val dariCache: Boolean,
    /** null di riwayat dan detail. */
    val kuota: PemakaianKuota?,
) {
    val tipe: TipeAnalisis get() = hasil.tipe
}

data class MatchAnalisis(
    val id: Int,
    val lawan: String,
    val tanggal: LocalDate,
    val jenis: JenisMatch,
    val status: StatusMatch,
)

sealed class HasilAnalisis(val tipe: TipeAnalisis) {

    data class Evaluasi(
        val ringkasan: String,
        val kekuatan: List<String>,
        val kelemahan: List<String>,
        val arahTren: ArahTren,
        val penjelasanTren: String,
        val perbandinganTim: String,
    ) : HasilAnalisis(TipeAnalisis.EVALUASI)

    data class Latihan(
        val fokus: List<String>,
        val frekuensiPerMinggu: Int,
        val program: List<HariLatihan>,
        val catatan: String,
    ) : HasilAnalisis(TipeAnalisis.LATIHAN)

    data class StartingFive(
        val lineup: List<Starter>,
        val catatan: String,
    ) : HasilAnalisis(TipeAnalisis.STARTING5)
}

data class HariLatihan(val hari: String, val fokus: String, val latihan: List<ItemLatihan>)

data class ItemLatihan(
    val nama: String,
    val durasiMenit: Int,
    val setRepetisi: String,
    val deskripsi: String,
)

/**
 * @property pemain null kalau akunnya sudah tidak ada; tampilkan [kode] sebagai gantinya.
 * @property posisi posisi yang disarankan, bisa berbeda dari [Pemain.posisi].
 */
data class Starter(
    val kode: String,
    val pemain: Pemain?,
    val posisi: String,
    val alasan: String,
)

data class PemakaianKuota(val terpakai: Int, val batas: Int)

/** @property resetPada WIB */
data class KuotaAi(
    val terpakai: Int,
    val batas: Int,
    val sisa: Int,
    val resetPada: LocalDateTime,
)

private val gson = Gson()

fun AiAnalysisDto.toAnalysis() = Analysis(
    id = id,
    scope = ScopeAnalisis.entries.first { it.kode == scope },
    target = target?.toPemain(),
    match = match?.toMatchAnalisis(),
    hasil = when (TipeAnalisis.valueOf(tipe)) {
        TipeAnalisis.EVALUASI -> gson.fromJson(hasil, AiEvaluationDto::class.java).toEvaluasi()
        TipeAnalisis.LATIHAN -> gson.fromJson(hasil, AiTrainingDto::class.java).toLatihan()
        TipeAnalisis.STARTING5 ->
            gson.fromJson(hasil, AiStartingFiveDto::class.java).toStartingFive()
    },
    dibuatPada = parseWaktuWib(dibuatPada),
    label = label,
    dariCache = dariCache ?: false,
    kuota = kuota?.toPemakaian(),
)

private fun AiMatchDto.toMatchAnalisis() = MatchAnalisis(
    id = id,
    lawan = lawan,
    tanggal = LocalDate.parse(tanggal),
    jenis = JenisMatch.valueOf(jenis),
    status = StatusMatch.valueOf(status),
)

private fun AiEvaluationDto.toEvaluasi() = HasilAnalisis.Evaluasi(
    ringkasan = ringkasan,
    kekuatan = kekuatan,
    kelemahan = kelemahan,
    arahTren = ArahTren.entries.first { it.kode == tren.arah },
    penjelasanTren = tren.penjelasan,
    perbandinganTim = perbandinganTim,
)

private fun AiTrainingDto.toLatihan() = HasilAnalisis.Latihan(
    fokus = fokus,
    frekuensiPerMinggu = frekuensiPerMinggu.wajib("frekuensi_per_minggu"),
    program = program.map { hari ->
        HariLatihan(
            hari = hari.hari,
            fokus = hari.fokus,
            latihan = hari.latihan.map {
                ItemLatihan(
                    nama = it.nama,
                    durasiMenit = it.durasiMenit.wajib("durasi_menit"),
                    setRepetisi = it.setRepetisi,
                    deskripsi = it.deskripsi,
                )
            },
        )
    },
    catatan = catatan,
)

private fun AiStartingFiveDto.toStartingFive() = HasilAnalisis.StartingFive(
    lineup = lineup.map { Starter(it.kode, it.pemain?.toPemain(), it.posisi, it.alasan) },
    catatan = catatan,
)

private fun AiUsageDto.toPemakaian() =
    PemakaianKuota(terpakai.wajib("terpakai"), batas.wajib("batas"))

fun AiQuotaDto.toKuota() = KuotaAi(
    terpakai = terpakai.wajib("terpakai"),
    batas = batas.wajib("batas"),
    sisa = sisa.wajib("sisa"),
    resetPada = parseWaktuWib(resetPada.wajib("reset_pada")),
)
