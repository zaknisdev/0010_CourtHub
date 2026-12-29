package com.zaknis.courthub.data.repository

import com.zaknis.courthub.data.model.DashboardAnggota
import com.zaknis.courthub.data.model.DashboardPengurus
import com.zaknis.courthub.data.model.toDashboard
import com.zaknis.courthub.data.model.wajib
import com.zaknis.courthub.data.remote.ApiService
import com.zaknis.courthub.util.Resource

/** Ringkasan di Beranda. Setiap pemuatan ikut memperbarui badge lonceng. */
class DashboardRepository(
    private val api: ApiService,
    private val authRepository: AuthRepository,
    private val notificationRepository: NotificationRepository,
) {
    suspend fun pengurus(): Resource<DashboardPengurus> =
        authRepository.ambil({ api.pengurusDashboard() }) { data ->
            data.toDashboard().also { perbaruiLonceng(data.belumDibaca) }
        }

    suspend fun anggota(): Resource<DashboardAnggota> =
        authRepository.ambil({ api.anggotaDashboard() }) { data ->
            data.toDashboard().also { perbaruiLonceng(data.belumDibaca) }
        }

    private fun perbaruiLonceng(belumDibaca: Int?) =
        notificationRepository.perbaruiBelumDibaca(belumDibaca.wajib("notifikasi_belum_dibaca"))
}
