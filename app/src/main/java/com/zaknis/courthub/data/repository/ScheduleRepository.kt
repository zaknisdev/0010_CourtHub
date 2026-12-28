package com.zaknis.courthub.data.repository

import com.zaknis.courthub.data.model.Schedule
import com.zaknis.courthub.data.model.SchedulePage
import com.zaknis.courthub.data.model.toSchedule
import com.zaknis.courthub.data.remote.ApiService
import com.zaknis.courthub.data.remote.dto.CancelScheduleRequest
import com.zaknis.courthub.data.remote.dto.ScheduleRequest
import com.zaknis.courthub.util.Resource
import java.time.LocalDate
import java.time.YearMonth

/**
 * Jadwal latihan. Semua peran bisa membaca, perubahan hanya untuk Pengurus.
 *
 * @param onDimuat dipanggil dengan setiap jadwal yang berhasil dimuat layar, untuk pengingat latihan.
 */
class ScheduleRepository(
    private val api: ApiService,
    private val authRepository: AuthRepository,
    private val onDimuat: (List<Schedule>) -> Unit = {},
    private val onDihapus: (id: Int) -> Unit = {},
) {
    /** Parameter null atau kosong berarti tanpa filter tersebut. */
    suspend fun list(
        page: Int,
        q: String = "",
        status: String? = null,
        dari: LocalDate? = null,
        sampai: LocalDate? = null,
    ): Resource<SchedulePage> = authRepository.ambil(
        {
            api.schedules(
                q = q.trim().ifEmpty { null },
                dari = dari?.toString(),
                sampai = sampai?.toString(),
                status = status,
                page = page,
                limit = PAGE_SIZE,
            )
        },
    ) { data ->
        SchedulePage(data.items.map { it.toSchedule() }, data.pagination?.totalPages ?: 1)
    }.juga { onDimuat(it.items) }

    /** Semua jadwal dalam rentang tanggal, dari semua halaman. */
    suspend fun semua(dari: LocalDate, sampai: LocalDate): Resource<List<Schedule>> {
        val semua = mutableListOf<Schedule>()
        var page = 1
        while (true) {
            val result = authRepository.ambil(
                {
                    api.schedules(
                        dari = dari.toString(),
                        sampai = sampai.toString(),
                        page = page,
                        limit = LIMIT_MAKS,
                    )
                },
            ) { data -> data.items.map { it.toSchedule() } to (data.pagination?.totalPages ?: 1) }
            when (result) {
                is Resource.Error -> return result
                is Resource.Success -> {
                    semua += result.data.first
                    if (page >= result.data.second) return Resource.Success(semua, result.message)
                    page++
                }
            }
        }
    }

    /** Semua jadwal dalam satu bulan, tanpa pagination. */
    suspend fun bulan(bulan: YearMonth): Resource<List<Schedule>> =
        authRepository.ambil({ api.schedules(bulan = bulan.toString()) }) { data ->
            data.items.map { it.toSchedule() }
        }.juga(onDimuat)

    suspend fun detail(id: Int): Resource<Schedule> =
        authRepository.ambil({ api.schedule(id) }) { it.toSchedule() }
            .juga { onDimuat(listOf(it)) }

    suspend fun create(request: ScheduleRequest): Resource<Unit> =
        authRepository.aksi { api.createSchedule(request) }

    suspend fun update(id: Int, request: ScheduleRequest): Resource<Unit> =
        authRepository.aksi { api.updateSchedule(id, request) }

    suspend fun cancel(id: Int, alasan: String): Resource<Unit> =
        authRepository.aksi {
            api.cancelSchedule(id, CancelScheduleRequest(alasan.trim().ifEmpty { null }))
        }

    suspend fun delete(id: Int): Resource<Unit> =
        authRepository.aksi { api.deleteSchedule(id) }.juga { onDihapus(id) }

    private inline fun <T> Resource<T>.juga(aksi: (T) -> Unit): Resource<T> {
        if (this is Resource.Success) aksi(data)
        return this
    }

    companion object {
        const val PAGE_SIZE = 20
        private const val LIMIT_MAKS = 100
    }
}
