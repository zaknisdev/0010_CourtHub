package com.zaknis.courthub.data.model

import com.google.gson.JsonElement
import com.zaknis.courthub.data.remote.dto.ReportDto
import com.zaknis.courthub.util.CsvRusakException
import com.zaknis.courthub.util.formatPersen
import com.zaknis.courthub.util.formatRentangRingkas
import com.zaknis.courthub.util.formatRupiah
import com.zaknis.courthub.util.parseWaktuWib
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Batas backend, kedua ujungnya ikut dihitung. */
const val MAKS_HARI_LAPORAN = 366

/** @property namaFile awalan nama file CSV (REQ-EXP-2). */
enum class JenisLaporan(val label: String, val namaFile: String) {
    PRESENSI("Rekap Presensi", "rekap-presensi"),
    IURAN("Rekap Kas", "rekap-kas"),
    STATISTIK("Statistik Pemain", "statistik-pemain"),
}

data class Laporan(
    val jenis: JenisLaporan,
    val dari: LocalDate,
    val sampai: LocalDate,
    val diambilPada: LocalDateTime,
    val tabel: TabelLaporan,
)

/** Isi laporan, sama persis dengan yang ditulis ke dan dibaca dari file CSV. */
data class TabelLaporan(
    val kolom: List<String>,
    val baris: List<List<String>>,
    val ringkasan: List<ItemRingkasan>,
)

data class ItemRingkasan(val nama: String, val nilai: String) {
    /** Nilai di file tetap angka polos supaya bisa dihitung di Excel. */
    val nilaiTampil: String
        get() = when {
            nama.endsWith("(Rp)") -> nilai.toLongOrNull()?.let(::formatRupiah)
            nama.endsWith("(%)") -> nilai.toDoubleOrNull()?.let(::formatPersen)
            else -> null
        } ?: nilai

    val namaTampil: String get() = nama.removeSuffix(" (Rp)").removeSuffix(" (%)")
}

/** File laporan di perangkat. Yang namanya tidak dikenali tetap tampil dengan nama aslinya. */
data class FileLaporan(
    val file: File,
    val keterangan: NamaLaporan?,
    val dibuat: LocalDateTime,
    val ukuran: Long,
) {
    val nama: String get() = file.name
    val judul: String get() = keterangan?.judul ?: nama
}

/** Isi nama file: "<jenis>_<dari>_sd_<sampai>_<yyyyMMdd-HHmmss>.csv". */
data class NamaLaporan(val jenis: JenisLaporan, val dari: LocalDate, val sampai: LocalDate) {

    /** "Rekap Presensi • 1–31 Des 2026" */
    val judul: String get() = "${jenis.label} • ${formatRentangRingkas(dari, sampai)}"

    fun namaFile(diekspor: LocalDateTime): String =
        "${jenis.namaFile}_${dari}_sd_${sampai}_${diekspor.format(WAKTU_EKSPOR)}.csv"

    companion object {
        private val WAKTU_EKSPOR = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss", Locale.ROOT)
        private val POLA = Regex(
            """([a-z-]+)_(\d{4}-\d{2}-\d{2})_sd_(\d{4}-\d{2}-\d{2})_\d{8}-\d{6}\.csv"""
        )

        /** null kalau [nama] tidak mengikuti format di atas. */
        fun baca(nama: String): NamaLaporan? {
            val (awalan, dari, sampai) = POLA.matchEntire(nama)?.destructured ?: return null
            val jenis = JenisLaporan.entries.find { it.namaFile == awalan } ?: return null
            return runCatching {
                NamaLaporan(jenis, LocalDate.parse(dari), LocalDate.parse(sampai))
            }.getOrNull()
        }
    }
}

// --- CSV ---

private const val PENANDA_RINGKASAN = "Ringkasan"

/** Header, baris data, satu baris kosong, lalu "Ringkasan,<nama>,<nilai>". */
fun TabelLaporan.toCsv(): List<List<String>> =
    listOf(kolom) + baris + listOf(emptyList()) +
        ringkasan.map { listOf(PENANDA_RINGKASAN, it.nama, it.nilai) }

/** Kebalikan [toCsv]. Baris kosong boleh berupa ",,,", seperti hasil simpan ulang dari Excel. */
fun List<List<String>>.toTabelLaporan(): TabelLaporan {
    val kolom = firstOrNull()?.takeIf { baris -> baris.any { it.isNotBlank() } }
        ?: throw CsvRusakException("Header kolom tidak ada")
    val isi = drop(1)
    val baris = isi.takeWhile { sel -> sel.any { it.isNotBlank() } }
    val ringkasan = isi.drop(baris.size)
        .filter { it.size >= 3 && it[0] == PENANDA_RINGKASAN }
        .map { ItemRingkasan(it[1], it[2]) }
    return TabelLaporan(kolom, baris, ringkasan)
}

// --- Respons backend ---

private val LABEL_RINGKASAN = mapOf(
    "jumlah_sesi" to "Jumlah Sesi",
    "rata_kehadiran" to "Rata-rata Kehadiran (%)",
    "total_tagihan" to "Total Tagihan (Rp)",
    "total_terbayar" to "Total Terbayar (Rp)",
    "total_tunggakan" to "Total Tunggakan (Rp)",
    "persentase_terbayar" to "Persentase Terbayar (%)",
    "jumlah_pertandingan" to "Jumlah Pertandingan",
    "menang" to "Menang",
    "kalah" to "Kalah",
)

private fun JsonElement.teks(): String = when {
    isJsonNull -> ""
    isJsonPrimitive -> asString // angka ditulis sama dengan yang dikirim server
    else -> toString()
}

/** @param tambahan ringkasan yang tidak dikirim server, ditaruh paling atas. */
fun ReportDto.toLaporan(
    jenis: JenisLaporan,
    tambahan: List<ItemRingkasan> = emptyList(),
): Laporan {
    val periode = periode.wajib("periode")
    return Laporan(
        jenis = jenis,
        dari = LocalDate.parse(periode.dari),
        sampai = LocalDate.parse(periode.sampai),
        diambilPada = parseWaktuWib(dibuatPada.wajib("dibuat_pada")),
        tabel = TabelLaporan(
            kolom = kolom.wajib("kolom"),
            baris = baris.wajib("baris").map { baris -> baris.map { it.teks() } },
            ringkasan = tambahan + ringkasan.wajib("ringkasan").entrySet().map { (kunci, nilai) ->
                ItemRingkasan(LABEL_RINGKASAN[kunci] ?: kunci.replace('_', ' '), nilai.teks())
            },
        ),
    )
}
