package com.zaknis.courthub.data.repository

import com.zaknis.courthub.data.model.DetailSesi
import com.zaknis.courthub.data.model.HasilScan
import com.zaknis.courthub.data.model.Kehadiran
import com.zaknis.courthub.data.model.RekapAnggota
import com.zaknis.courthub.data.model.RingkasanPresensi
import com.zaknis.courthub.data.model.RiwayatPresensi
import com.zaknis.courthub.data.model.Schedule
import com.zaknis.courthub.data.model.SesiAktif
import com.zaknis.courthub.data.model.SesiPresensi
import com.zaknis.courthub.data.model.StatusPresensi
import com.zaknis.courthub.data.model.toDetail
import com.zaknis.courthub.data.model.toHasil
import com.zaknis.courthub.data.model.toKehadiran
import com.zaknis.courthub.data.model.toRekap
import com.zaknis.courthub.data.model.toRingkasan
import com.zaknis.courthub.data.model.toRiwayat
import com.zaknis.courthub.data.model.toSesi
import com.zaknis.courthub.data.model.toSesiAktif
import com.zaknis.courthub.data.remote.ApiService
import com.zaknis.courthub.data.remote.dto.ApiResponse
import com.zaknis.courthub.data.remote.dto.OpenSessionRequest
import com.zaknis.courthub.data.remote.dto.PaginationDto
import com.zaknis.courthub.data.remote.dto.PermissionRequest
import com.zaknis.courthub.data.remote.dto.RecordRequest
import com.zaknis.courthub.data.remote.dto.ScanRequest
import com.zaknis.courthub.util.Halaman
import com.zaknis.courthub.util.Resource
import java.time.LocalDate

/** null = tidak ada sesi yang terbuka hari ini. */
data class HasilSesiAktif(val aktif: SesiAktif?)

data class RiwayatSaya(
    val halaman: Halaman<RiwayatPresensi>,
    val kehadiran: Kehadiran,
    val dari: LocalDate,
    val sampai: LocalDate,
)

/** Presensi latihan. Sesi, koreksi, dan rekap hanya untuk Pengurus. */
class AttendanceRepository(
    private val api: ApiService,
    private val authRepository: AuthRepository,
) {
    // --- Pengurus ---

    /** @return id sesi yang baru dibuka. */
    suspend fun bukaSesi(scheduleId: Int): Resource<Int> =
        authRepository.ambil({ api.openSession(OpenSessionRequest(scheduleId)) }) { it.session.id }

    suspend fun tutupSesi(id: Int): Resource<RingkasanPresensi> =
        authRepository.ambil({ api.closeSession(id) }) { it.toRingkasan() }

    suspend fun daftarSesi(
        page: Int,
        status: String? = null,
        dari: LocalDate? = null,
        sampai: LocalDate? = null,
        limit: Int = PAGE_SIZE,
    ): Resource<Halaman<SesiPresensi>> = authRepository.ambil(
        { api.sessions(status, dari?.toString(), sampai?.toString(), page, limit) },
    ) { data ->
        Halaman(data.items.map { it.toSesi() }, data.pagination.adaBerikutnya)
    }

    /**
     * Data jadwal dari backend hanya menandai ada tidaknya sesi tanpa id-nya, jadi sesinya dicari
     * lewat daftar sesi pada tanggal yang sama.
     */
    suspend fun cariIdSesi(jadwal: Schedule): Resource<Int> =
        when (val result = daftarSesi(1, null, jadwal.tanggal, jadwal.tanggal, LIMIT_MAKS)) {
            is Resource.Error -> result
            is Resource.Success -> result.data.items.find { it.scheduleId == jadwal.id }
                ?.let { Resource.Success(it.id, result.message) }
                ?: Resource.Error("Sesi presensi tidak ditemukan")
        }

    suspend fun detailSesi(id: Int): Resource<DetailSesi> =
        authRepository.ambil({ api.session(id) }) { it.toDetail() }

    suspend fun koreksi(id: Int, status: StatusPresensi, alasan: String?): Resource<Unit> =
        authRepository.aksi { api.updateRecord(id, RecordRequest(null, status.name, alasan)) }

    suspend fun catatManual(
        sessionId: Int,
        userId: Int,
        status: StatusPresensi,
        alasan: String?,
    ): Resource<Unit> = authRepository.aksi {
        api.createRecord(sessionId, RecordRequest(userId, status.name, alasan))
    }

    suspend fun rekap(
        dari: LocalDate,
        sampai: LocalDate,
        q: String,
    ): Resource<List<RekapAnggota>> = authRepository.ambil(
        { api.attendanceRecap(dari.toString(), sampai.toString(), q.trim().ifEmpty { null }) },
    ) { data -> data.items.map { it.toRekap() } }

    // --- Semua peran ---

    suspend fun sesiAktif(): Resource<HasilSesiAktif> = authRepository.ambil(
        {
            // "Tidak ada sesi" bukan error, jadi data null dibungkus dulu.
            val response = api.activeSession()
            ApiResponse(
                response.success,
                response.message,
                HasilSesiAktif(response.data?.toSesiAktif()),
            )
        },
    ) { it }

    /** @param kode kode polos atau isi QR lengkap dengan awalannya. */
    suspend fun scan(kode: String): Resource<HasilScan> =
        authRepository.ambil({ api.scanAttendance(ScanRequest(kode)) }) { it.toHasil() }

    suspend fun ajukanIzin(
        sessionId: Int,
        status: StatusPresensi,
        alasan: String,
    ): Resource<Unit> = authRepository.aksi {
        api.requestPermission(PermissionRequest(sessionId, status.name, alasan))
    }

    /** Presensi 30 hari terakhir. */
    suspend fun riwayatSaya(page: Int): Resource<RiwayatSaya> =
        authRepository.ambil({ api.myAttendance(page, PAGE_SIZE) }) { data ->
            RiwayatSaya(
                halaman = Halaman(
                    data.items.map { it.toRiwayat() },
                    data.pagination.adaBerikutnya,
                ),
                kehadiran = data.ringkasan.toKehadiran(),
                dari = LocalDate.parse(data.periode.dari),
                sampai = LocalDate.parse(data.periode.sampai),
            )
        }

    private val PaginationDto.adaBerikutnya: Boolean get() = page < totalPages

    companion object {
        const val PAGE_SIZE = 20
        private const val LIMIT_MAKS = 100
    }
}
