package com.zaknis.courthub.notifikasi

import com.zaknis.courthub.data.local.NotificationSettingsStore
import com.zaknis.courthub.data.local.UserSummary
import com.zaknis.courthub.data.model.Notifikasi
import com.zaknis.courthub.data.repository.NotificationRepository
import com.zaknis.courthub.util.Resource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Mengambil notifikasi baru dari server lalu menampilkannya sebagai notifikasi sistem. */
class NotificationSyncer(
    private val repository: NotificationRepository,
    private val settings: NotificationSettingsStore,
    private val currentUser: Flow<UserSummary?>,
    private val tampilkan: (Notifikasi) -> Unit,
) {
    // Sinkronisasi berkala dan saat aplikasi dibuka bisa jalan bersamaan.
    private val mutex = Mutex()

    /**
     * Kegagalan (jaringan, server mati, sesi berakhir) diabaikan: titik terakhir tidak berubah,
     * jadi yang terlewat ikut diambil pada sinkronisasi berikutnya.
     */
    suspend fun sinkron(): Unit = mutex.withLock {
        val userId = idUser() ?: return
        var terakhir = settings.lastNotificationId(userId)
        if (terakhir == null) {
            // Pertama kali: cukup catat titik awalnya, notifikasi lama tidak ditampilkan.
            val awal = ambil(null) ?: return
            if (idUser() == userId) settings.setLastNotificationId(userId, awal.latestId)
            return
        }

        repeat(MAKS_PUTARAN) {
            val baru = ambil(terakhir) ?: return
            // Bisa saja logout selama menunggu jawaban server.
            if (idUser() != userId) return
            val tipeAktif = settings.pengaturan.first().tipeAktif
            baru.items.filter { !it.dibaca && it.tipe in tipeAktif }.forEach(tampilkan)
            settings.setLastNotificationId(userId, baru.latestId)
            terakhir = baru.latestId
            if (baru.items.size < NotificationRepository.BATAS_BARU) return
        }
    }

    private suspend fun ambil(afterId: Int?) =
        (repository.baru(afterId) as? Resource.Success)?.data

    private suspend fun idUser(): Int? = currentUser.first()?.id

    private companion object {
        const val MAKS_PUTARAN = 5
    }
}
