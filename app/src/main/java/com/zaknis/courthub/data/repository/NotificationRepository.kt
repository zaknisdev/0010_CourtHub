package com.zaknis.courthub.data.repository

import com.zaknis.courthub.data.model.Notifikasi
import com.zaknis.courthub.data.model.NotifikasiBaru
import com.zaknis.courthub.data.model.TipeNotifikasi
import com.zaknis.courthub.data.model.toNotifikasi
import com.zaknis.courthub.data.model.toNotifikasiBaru
import com.zaknis.courthub.data.remote.ApiService
import com.zaknis.courthub.data.remote.dto.ApiResponse
import com.zaknis.courthub.util.Halaman
import com.zaknis.courthub.util.Resource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Notifikasi milik user yang login. */
class NotificationRepository(
    private val api: ApiService,
    private val authRepository: AuthRepository,
) {
    private val _belumDibaca = MutableStateFlow(0)

    /** Untuk badge lonceng. Diperbarui dari dashboard dan [segarkanBelumDibaca]. */
    val belumDibaca: StateFlow<Int> = _belumDibaca.asStateFlow()

    /** Kalau gagal, angka lama dipertahankan. */
    suspend fun segarkanBelumDibaca() {
        val result = authRepository.ambil({ api.unreadNotifications() }) { it.total }
        if (result is Resource.Success) _belumDibaca.value = result.data
    }

    fun perbaruiBelumDibaca(jumlah: Int) {
        _belumDibaca.value = jumlah
    }

    fun kosongkanBelumDibaca() = perbaruiBelumDibaca(0)

    suspend fun daftar(
        page: Int,
        tipe: TipeNotifikasi?,
        hanyaBelumDibaca: Boolean,
    ): Resource<Halaman<Notifikasi>> = authRepository.ambil(
        { api.notifications(tipe?.name, if (hanyaBelumDibaca) true else null, page, PAGE_SIZE) },
    ) { data ->
        Halaman(
            items = data.items.map { it.toNotifikasi() },
            adaBerikutnya = data.pagination.page < data.pagination.totalPages,
        )
    }

    /** @param afterId null = hanya mengambil id terbaru, tanpa isi. */
    suspend fun baru(afterId: Int?): Resource<NotifikasiBaru> =
        authRepository.ambil({ api.notificationsSince(afterId, BATAS_BARU) }) {
            it.toNotifikasiBaru()
        }

    suspend fun tandaiDibaca(id: Int): Resource<Unit> = ubah { api.readNotification(id) }

    /** @param tipe null = semua tipe. */
    suspend fun tandaiSemuaDibaca(tipe: TipeNotifikasi?): Resource<Unit> =
        ubah { api.readAllNotifications(tipe?.name) }

    suspend fun hapus(id: Int): Resource<Unit> = ubah { api.deleteNotification(id) }

    private suspend fun ubah(call: suspend () -> ApiResponse<Any>): Resource<Unit> {
        val result = authRepository.aksi(call)
        if (result is Resource.Success) segarkanBelumDibaca()
        return result
    }

    companion object {
        private const val PAGE_SIZE = 20

        /** Batas maksimal backend untuk sekali sinkronisasi. */
        const val BATAS_BARU = 100
    }
}
