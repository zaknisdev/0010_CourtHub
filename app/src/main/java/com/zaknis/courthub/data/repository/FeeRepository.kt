package com.zaknis.courthub.data.repository

import com.zaknis.courthub.data.model.DetailTagihan
import com.zaknis.courthub.data.model.IuranSaya
import com.zaknis.courthub.data.model.RekapKas
import com.zaknis.courthub.data.model.StatusBayar
import com.zaknis.courthub.data.model.Tagihan
import com.zaknis.courthub.data.model.toDetail
import com.zaknis.courthub.data.model.toRekap
import com.zaknis.courthub.data.model.toRingkasanSaya
import com.zaknis.courthub.data.model.toTagihan
import com.zaknis.courthub.data.model.toTagihanSaya
import com.zaknis.courthub.data.remote.ApiService
import com.zaknis.courthub.data.remote.JpegRequestBody
import com.zaknis.courthub.data.remote.dto.FeeReasonRequest
import com.zaknis.courthub.data.remote.dto.FeeRequest
import com.zaknis.courthub.util.Halaman
import com.zaknis.courthub.util.Resource
import okhttp3.MultipartBody
import java.time.LocalDate

/** Iuran. Tagihan, verifikasi, dan rekap hanya untuk Pengurus. */
class FeeRepository(
    private val api: ApiService,
    private val authRepository: AuthRepository,
) {
    // --- Pengurus ---

    suspend fun daftar(page: Int, q: String): Resource<Halaman<Tagihan>> =
        authRepository.ambil({ api.fees(q.kataKunci(), page, PAGE_SIZE) }) { data ->
            Halaman(
                items = data.items.map { it.toTagihan() },
                adaBerikutnya = data.pagination.page < data.pagination.totalPages,
            )
        }

    /** [q] dan [status] menyaring daftar pembayarannya. */
    suspend fun detail(
        id: Int,
        q: String = "",
        status: StatusBayar? = null,
    ): Resource<DetailTagihan> =
        authRepository.ambil({ api.fee(id, q.kataKunci(), status?.name) }) { it.toDetail() }

    suspend fun buat(request: FeeRequest): Resource<Unit> =
        authRepository.aksi { api.createFee(request) }

    suspend fun ubah(id: Int, request: FeeRequest): Resource<Unit> =
        authRepository.aksi { api.updateFee(id, request) }

    suspend fun hapus(id: Int): Resource<Unit> = authRepository.aksi { api.deleteFee(id) }

    /** Membuat tagihan untuk anggota aktif yang belum punya, mis. yang baru bergabung. */
    suspend fun sinkronkan(id: Int): Resource<Unit> = authRepository.aksi { api.syncFee(id) }

    suspend fun verifikasi(paymentId: Int): Resource<Unit> =
        authRepository.aksi { api.verifyPayment(paymentId) }

    suspend fun catatTunai(paymentId: Int): Resource<Unit> =
        authRepository.aksi { api.cashPayment(paymentId) }

    suspend fun tolak(paymentId: Int, alasan: String): Resource<Unit> =
        authRepository.aksi { api.rejectPayment(paymentId, FeeReasonRequest(alasan.trim())) }

    suspend fun batalkanPelunasan(paymentId: Int, alasan: String): Resource<Unit> =
        authRepository.aksi { api.revertPayment(paymentId, FeeReasonRequest(alasan.trim())) }

    /** Tanpa tanggal = semua tagihan. */
    suspend fun rekap(dari: LocalDate?, sampai: LocalDate?): Resource<RekapKas> =
        authRepository.ambil({ api.feeRecap(dari?.toString(), sampai?.toString()) }) {
            it.toRekap()
        }

    suspend fun kirimPengingat(): Resource<Unit> =
        authRepository.aksi { api.runFeeReminders() }

    // --- Semua peran ---

    suspend fun iuranSaya(q: String, status: StatusBayar?): Resource<IuranSaya> =
        authRepository.ambil({ api.myFees(q.kataKunci(), status?.name) }) { data ->
            IuranSaya(
                tagihan = data.items.map { it.toTagihanSaya() },
                ringkasan = data.ringkasan.toRingkasanSaya(),
            )
        }

    /** @param onProgres bagian yang sudah terkirim (0–1), dipanggil dari thread jaringan. */
    suspend fun unggahBukti(
        paymentId: Int,
        jpeg: ByteArray,
        onProgres: (Float) -> Unit,
    ): Resource<Unit> = authRepository.aksi {
        // Ekstensi nama file wajib ada: backend mencocokkannya dengan tipe file.
        val part = MultipartBody.Part.createFormData(
            "bukti",
            "bukti.jpg",
            JpegRequestBody(jpeg, onProgres),
        )
        api.uploadProof(paymentId, part)
    }

    private fun String.kataKunci() = trim().ifEmpty { null }

    companion object {
        private const val PAGE_SIZE = 20
    }
}
