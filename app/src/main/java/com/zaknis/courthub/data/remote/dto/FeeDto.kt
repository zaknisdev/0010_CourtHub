package com.zaknis.courthub.data.remote.dto

import com.google.gson.annotations.SerializedName

data class FeeDto(
    @SerializedName("id") val id: Int,
    @SerializedName("periode") val periode: String,
    @SerializedName("nominal") val nominal: Long,
    /** "YYYY-MM-DD" */
    @SerializedName("jatuh_tempo") val jatuhTempo: String,
    @SerializedName("ringkasan") val ringkasan: FeeSummaryDto?,
)

data class FeeSummaryDto(
    @SerializedName("jumlah_tagihan") val jumlahTagihan: Int,
    @SerializedName("lunas") val lunas: Int,
    @SerializedName("menunggu") val menunggu: Int,
    @SerializedName("belum_bayar") val belumBayar: Int,
    @SerializedName("total_tagihan") val totalTagihan: Long?,
    @SerializedName("total_terbayar") val totalTerbayar: Long?,
)

data class FeePageDto(
    @SerializedName("items") val items: List<FeeDto>,
    @SerializedName("pagination") val pagination: PaginationDto,
)

data class FeeDetailDto(
    @SerializedName("id") val id: Int,
    @SerializedName("periode") val periode: String,
    @SerializedName("nominal") val nominal: Long,
    @SerializedName("jatuh_tempo") val jatuhTempo: String,
    /** Selalu untuk seluruh tagihan, tidak mengikuti pencarian dan filter. */
    @SerializedName("ringkasan") val ringkasan: FeeSummaryDto?,
    @SerializedName("pembayaran") val pembayaran: List<FeePaymentDto>,
)

data class FeeMemberDto(
    @SerializedName("id") val id: Int,
    @SerializedName("nama") val nama: String,
    @SerializedName("nim") val nim: String?,
    @SerializedName("foto_url") val fotoUrl: String?,
)

data class FeePaymentDto(
    @SerializedName("id") val id: Int,
    @SerializedName("anggota") val anggota: FeeMemberDto,
    @SerializedName("status") val status: String,
    @SerializedName("metode") val metode: String?,
    /** "YYYY-MM-DD" (WIB) saat diverifikasi atau dicatat tunai. */
    @SerializedName("tanggal") val tanggal: String?,
    @SerializedName("alasan_tolak") val alasanTolak: String?,
    // Backend memakai camelCase untuk adaBukti.
    @SerializedName("adaBukti") val adaBukti: Boolean,
    @SerializedName("verifier") val verifier: FeeVerifierDto?,
)

data class FeeVerifierDto(@SerializedName("nama") val nama: String)

/** Field null tidak ikut dikirim, artinya tidak diubah. */
data class FeeRequest(
    @SerializedName("periode") val periode: String?,
    @SerializedName("nominal") val nominal: Long?,
    @SerializedName("jatuh_tempo") val jatuhTempo: String?,
)

data class FeeReasonRequest(@SerializedName("alasan") val alasan: String)

data class MyFeeDto(
    /** Id pembayaran, bukan id tagihan (`fee_id`). */
    @SerializedName("id") val paymentId: Int,
    @SerializedName("periode") val periode: String,
    @SerializedName("nominal") val nominal: Long,
    @SerializedName("jatuh_tempo") val jatuhTempo: String,
    @SerializedName("status") val status: String,
    @SerializedName("metode") val metode: String?,
    @SerializedName("tanggal") val tanggal: String?,
    @SerializedName("alasan_tolak") val alasanTolak: String?,
    @SerializedName("adaBukti") val adaBukti: Boolean,
    @SerializedName("terlambat") val terlambat: Boolean,
)

data class MyFeeSummaryDto(
    @SerializedName("total_tagihan") val totalTagihan: Long?,
    @SerializedName("total_terbayar") val totalTerbayar: Long?,
)

data class MyFeesDto(
    @SerializedName("items") val items: List<MyFeeDto>,
    @SerializedName("ringkasan") val ringkasan: MyFeeSummaryDto,
)

data class FeeRecapDto(
    @SerializedName("total_tagihan") val totalTagihan: Long?,
    @SerializedName("total_terbayar") val totalTerbayar: Long?,
    /** Hanya yang sudah lewat jatuh tempo. */
    @SerializedName("total_tunggakan") val totalTunggakan: Long?,
    /** 0–100, null kalau belum ada tagihan. */
    @SerializedName("persentase_terbayar") val persentaseTerbayar: Double?,
    @SerializedName("menunggu_verifikasi") val menungguVerifikasi: Int,
    @SerializedName("per_periode") val perPeriode: List<FeeDto>,
    @SerializedName("penunggak") val penunggak: List<FeeDebtorDto>,
)

/** Anggota dengan tagihan yang belum lunas dan sudah lewat jatuh tempo. */
data class FeeDebtorDto(
    @SerializedName("anggota") val anggota: FeeMemberDto,
    @SerializedName("jumlah_tagihan_tertunggak") val jumlah: Int?,
    @SerializedName("total_rupiah") val total: Long?,
    @SerializedName("periode") val periode: List<String>,
)
