package com.zaknis.courthub.data.model

import com.google.gson.JsonParseException
import com.zaknis.courthub.data.remote.dto.FeeDebtorDto
import com.zaknis.courthub.data.remote.dto.FeeDetailDto
import com.zaknis.courthub.data.remote.dto.FeeDto
import com.zaknis.courthub.data.remote.dto.FeeMemberDto
import com.zaknis.courthub.data.remote.dto.FeePaymentDto
import com.zaknis.courthub.data.remote.dto.FeeRecapDto
import com.zaknis.courthub.data.remote.dto.FeeSummaryDto
import com.zaknis.courthub.data.remote.dto.MyFeeDto
import com.zaknis.courthub.data.remote.dto.MyFeeSummaryDto
import java.time.LocalDate

// Nama enum sama dengan nilai di backend.
enum class StatusBayar(val label: String) {
    BELUM_BAYAR("Belum Bayar"),
    MENUNGGU_VERIFIKASI("Menunggu"),
    LUNAS("Lunas"),
}

enum class MetodeBayar(val label: String) {
    TRANSFER("Transfer"),
    TUNAI("Tunai"),
}

/** Tindakan Pengurus pada satu pembayaran. */
enum class AksiBayar { VERIFIKASI, TOLAK, CATAT_TUNAI, BATALKAN_PELUNASAN }

val StatusBayar.aksiTersedia: List<AksiBayar>
    get() = when (this) {
        StatusBayar.BELUM_BAYAR -> listOf(AksiBayar.CATAT_TUNAI)
        StatusBayar.MENUNGGU_VERIFIKASI ->
            listOf(AksiBayar.VERIFIKASI, AksiBayar.TOLAK, AksiBayar.CATAT_TUNAI)
        StatusBayar.LUNAS -> listOf(AksiBayar.BATALKAN_PELUNASAN)
    }

/** Nominal dalam Rupiah. */
data class Tagihan(
    val id: Int,
    val periode: String,
    val nominal: Long,
    val jatuhTempo: LocalDate,
    val ringkasan: RingkasanTagihan,
) {
    /** Nominal tidak bisa diubah dan tagihan tidak bisa dihapus lagi. */
    val adaLunas: Boolean get() = ringkasan.lunas > 0
}

data class RingkasanTagihan(
    val jumlahTagihan: Int,
    val lunas: Int,
    val menunggu: Int,
    val belumBayar: Int,
    val totalTagihan: Long,
    val totalTerbayar: Long,
)

data class AnggotaIuran(val id: Int, val nama: String, val nim: String?, val fotoUrl: String?)

data class Pembayaran(
    val id: Int,
    val anggota: AnggotaIuran,
    val status: StatusBayar,
    val metode: MetodeBayar?,
    val tanggal: LocalDate?,
    val alasanTolak: String?,
    val adaBukti: Boolean,
    val verifier: String?,
)

data class DetailTagihan(val tagihan: Tagihan, val pembayaran: List<Pembayaran>)

/** Tagihan milik user yang login. */
data class TagihanSaya(
    val paymentId: Int,
    val periode: String,
    val nominal: Long,
    val jatuhTempo: LocalDate,
    val status: StatusBayar,
    val metode: MetodeBayar?,
    val tanggal: LocalDate?,
    val alasanTolak: String?,
    val adaBukti: Boolean,
    val terlambat: Boolean,
)

data class RingkasanSaya(val totalTagihan: Long, val totalTerbayar: Long) {
    val belumLunas: Long get() = totalTagihan - totalTerbayar
}

data class IuranSaya(val tagihan: List<TagihanSaya>, val ringkasan: RingkasanSaya)

data class RekapKas(
    val totalTagihan: Long,
    val totalTerbayar: Long,
    /** Hanya tagihan yang sudah lewat jatuh tempo, jadi bukan selisih dua angka di atas. */
    val totalTunggakan: Long,
    val persentaseTerbayar: Double,
    val menungguVerifikasi: Int,
    val perPeriode: List<Tagihan>,
    val penunggak: List<Penunggak>,
)

data class Penunggak(
    val anggota: AnggotaIuran,
    val jumlah: Int,
    val total: Long,
    val periode: List<String>,
)

/** Lebih baik gagal memuat daripada menampilkan angka 0 yang keliru. */
internal fun <T : Any> T?.wajib(field: String): T =
    this ?: throw JsonParseException("Field $field tidak ada di respons server")

private fun FeeSummaryDto.toRingkasan() = RingkasanTagihan(
    jumlahTagihan = jumlahTagihan,
    lunas = lunas,
    menunggu = menunggu,
    belumBayar = belumBayar,
    totalTagihan = totalTagihan.wajib("total_tagihan"),
    totalTerbayar = totalTerbayar.wajib("total_terbayar"),
)

fun FeeDto.toTagihan() = Tagihan(
    id = id,
    periode = periode,
    nominal = nominal,
    jatuhTempo = LocalDate.parse(jatuhTempo),
    ringkasan = ringkasan.wajib("ringkasan").toRingkasan(),
)

fun FeeDetailDto.toDetail() = DetailTagihan(
    tagihan = FeeDto(id, periode, nominal, jatuhTempo, ringkasan).toTagihan(),
    pembayaran = pembayaran.map { it.toPembayaran() },
)

private fun FeeMemberDto.toAnggota() = AnggotaIuran(id, nama, nim, fotoUrl)

private fun FeePaymentDto.toPembayaran() = Pembayaran(
    id = id,
    anggota = anggota.toAnggota(),
    status = StatusBayar.valueOf(status),
    metode = metode?.let(MetodeBayar::valueOf),
    tanggal = tanggal?.let(LocalDate::parse),
    alasanTolak = alasanTolak?.ifBlank { null },
    adaBukti = adaBukti,
    verifier = verifier?.nama,
)

fun MyFeeDto.toTagihanSaya() = TagihanSaya(
    paymentId = paymentId,
    periode = periode,
    nominal = nominal,
    jatuhTempo = LocalDate.parse(jatuhTempo),
    status = StatusBayar.valueOf(status),
    metode = metode?.let(MetodeBayar::valueOf),
    tanggal = tanggal?.let(LocalDate::parse),
    alasanTolak = alasanTolak?.ifBlank { null },
    adaBukti = adaBukti,
    terlambat = terlambat,
)

fun MyFeeSummaryDto.toRingkasanSaya() = RingkasanSaya(
    totalTagihan = totalTagihan.wajib("total_tagihan"),
    totalTerbayar = totalTerbayar.wajib("total_terbayar"),
)

fun FeeRecapDto.toRekap() = RekapKas(
    totalTagihan = totalTagihan.wajib("total_tagihan"),
    totalTerbayar = totalTerbayar.wajib("total_terbayar"),
    totalTunggakan = totalTunggakan.wajib("total_tunggakan"),
    persentaseTerbayar = persentaseTerbayar ?: 0.0,
    menungguVerifikasi = menungguVerifikasi,
    perPeriode = perPeriode.map { it.toTagihan() },
    penunggak = penunggak.map { it.toPenunggak() },
)

private fun FeeDebtorDto.toPenunggak() = Penunggak(
    anggota = anggota.toAnggota(),
    jumlah = jumlah.wajib("jumlah_tagihan_tertunggak"),
    total = total.wajib("total_rupiah"),
    periode = periode,
)
