package com.zaknis.courthub.data.repository

import com.zaknis.courthub.data.model.ItemRingkasan
import com.zaknis.courthub.data.model.JenisLaporan
import com.zaknis.courthub.data.model.JenisMatch
import com.zaknis.courthub.data.model.Laporan
import com.zaknis.courthub.data.model.toLaporan
import com.zaknis.courthub.data.remote.ApiService
import com.zaknis.courthub.util.Resource
import java.time.LocalDate

/** Data laporan dari server, khusus Pengurus. File CSV-nya diurus LocalReportStore. */
class ReportRepository(
    private val api: ApiService,
    private val authRepository: AuthRepository,
) {
    /** @param jenisMatch hanya untuk laporan statistik, null = semua jenis pertandingan. */
    suspend fun ambil(
        jenis: JenisLaporan,
        dari: LocalDate,
        sampai: LocalDate,
        jenisMatch: JenisMatch?,
    ): Resource<Laporan> = authRepository.ambil(
        {
            when (jenis) {
                JenisLaporan.PRESENSI -> api.attendanceReport("$dari", "$sampai")
                JenisLaporan.IURAN -> api.feeReport("$dari", "$sampai")
                JenisLaporan.STATISTIK -> api.statReport("$dari", "$sampai", jenisMatch?.name)
            }
        },
    ) { data ->
        // Nama file tidak memuat filter ini, jadi dicatat di ringkasannya.
        val filter = ItemRingkasan("Jenis Pertandingan", jenisMatch?.label ?: "Semua")
        data.toLaporan(jenis, if (jenis == JenisLaporan.STATISTIK) listOf(filter) else emptyList())
    }
}
