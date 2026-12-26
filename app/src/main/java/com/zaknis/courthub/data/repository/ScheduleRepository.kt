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
    }

    /** Semua jadwal dalam satu bulan, tanpa pagination. */
    suspend fun bulan(bulan: YearMonth): Resource<List<Schedule>> =
        authRepository.ambil({ api.schedules(bulan = bulan.toString()) }) { data ->
            data.items.map { it.toSchedule() }
        }

    suspend fun detail(id: Int): Resource<Schedule> =
        authRepository.ambil({ api.schedule(id) }) { it.toSchedule() }

    suspend fun create(request: ScheduleRequest): Resource<Unit> =
        authRepository.aksi { api.createSchedule(request) }

    suspend fun update(id: Int, request: ScheduleRequest): Resource<Unit> =
        authRepository.aksi { api.updateSchedule(id, request) }

    suspend fun cancel(id: Int, alasan: String): Resource<Unit> =
        authRepository.aksi {
            api.cancelSchedule(id, CancelScheduleRequest(alasan.trim().ifEmpty { null }))
        }

    suspend fun delete(id: Int): Resource<Unit> =
        authRepository.aksi { api.deleteSchedule(id) }

    companion object {
        const val PAGE_SIZE = 20
    }
}
