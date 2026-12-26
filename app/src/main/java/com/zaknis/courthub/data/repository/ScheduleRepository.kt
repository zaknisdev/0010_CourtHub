package com.zaknis.courthub.data.repository

import com.zaknis.courthub.data.model.Schedule
import com.zaknis.courthub.data.model.SchedulePage
import com.zaknis.courthub.data.model.toSchedule
import com.zaknis.courthub.data.remote.ApiService
import com.zaknis.courthub.data.remote.dto.ApiResponse
import com.zaknis.courthub.data.remote.dto.CancelScheduleRequest
import com.zaknis.courthub.data.remote.dto.ScheduleRequest
import com.zaknis.courthub.util.Resource
import com.zaknis.courthub.util.safeApiCall
import com.zaknis.courthub.util.safeApiCallNoData
import java.time.LocalDate
import java.time.YearMonth

/** Jadwal latihan. Semua peran bisa membaca, perubahan hanya untuk Pengurus. */
class ScheduleRepository(
    private val api: ApiService,
    private val authRepository: AuthRepository,
) {
    /** Parameter null atau kosong berarti tanpa filter tersebut. */
    suspend fun list(
        page: Int,
        q: String = "",
        status: String? = null,
        dari: LocalDate? = null,
        sampai: LocalDate? = null,
    ): Resource<SchedulePage> = ambil(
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
    }

    /** Semua jadwal dalam satu bulan, tanpa pagination. */
    suspend fun bulan(bulan: YearMonth): Resource<List<Schedule>> =
        ambil({ api.schedules(bulan = bulan.toString()) }) { data ->
            data.items.map { it.toSchedule() }
        }

    suspend fun detail(id: Int): Resource<Schedule> =
        ambil({ api.schedule(id) }) { it.toSchedule() }

    suspend fun create(request: ScheduleRequest): Resource<Unit> =
        aksi { api.createSchedule(request) }

    suspend fun update(id: Int, request: ScheduleRequest): Resource<Unit> =
        aksi { api.updateSchedule(id, request) }

    suspend fun cancel(id: Int, alasan: String): Resource<Unit> =
        aksi { api.cancelSchedule(id, CancelScheduleRequest(alasan.trim().ifEmpty { null })) }

    suspend fun delete(id: Int): Resource<Unit> = aksi { api.deleteSchedule(id) }

    /** Diubah di dalam safeApiCall supaya tanggal yang formatnya salah menjadi Resource.Error. */
    private suspend fun <D, T : Any> ambil(
        call: suspend () -> ApiResponse<D>,
        ubah: (D & Any) -> T,
    ): Resource<T> = authRepository.cekPeran(
        safeApiCall {
            val response = call()
            ApiResponse(response.success, response.message, response.data?.let(ubah))
        }
    )

    private suspend fun aksi(call: suspend () -> ApiResponse<*>): Resource<Unit> =
        authRepository.cekPeran(safeApiCallNoData(call))

    companion object {
        const val PAGE_SIZE = 20
    }
}
