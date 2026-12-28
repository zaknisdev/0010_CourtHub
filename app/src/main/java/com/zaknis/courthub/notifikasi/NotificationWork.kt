package com.zaknis.courthub.notifikasi

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.zaknis.courthub.data.local.NotificationSettingsStore
import com.zaknis.courthub.data.local.UserSummary
import com.zaknis.courthub.data.repository.NotificationRepository
import com.zaknis.courthub.data.repository.ScheduleRepository
import com.zaknis.courthub.util.Resource
import com.zaknis.courthub.util.hariIniWib
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.Duration

private const val KERJA_BERKALA = "sinkron-notifikasi"
private const val KERJA_SEKARANG = "sinkron-notifikasi-sekarang"

/** Interval terpendek yang diizinkan Android untuk pekerjaan berkala. */
private val INTERVAL: Duration = Duration.ofMinutes(15)

/** Menyalakan dan mematikan pekerjaan latar notifikasi mengikuti sesi login. */
class NotificationWork(
    context: Context,
    private val currentUser: Flow<UserSummary?>,
    private val settings: NotificationSettingsStore,
    private val repository: NotificationRepository,
    private val scheduleRepository: ScheduleRepository,
    private val syncer: NotificationSyncer,
    private val reminder: TrainingReminderScheduler,
    private val notifier: SystemNotifier,
) {
    private val workManager = WorkManager.getInstance(context)
    private val jaringan = Constraints(requiredNetworkType = NetworkType.CONNECTED)

    /**
     * Mengamati user yang tersimpan, jadi login, Splash, logout, dan sesi berakhir (termasuk yang
     * terjadi di latar) semuanya tertangani di satu tempat.
     */
    suspend fun pantauSesi() = currentUser
        // Selama password sementara belum diganti, backend menolak semua permintaan.
        .map { user -> user?.takeUnless { it.harusGantiPassword }?.id }
        .distinctUntilChanged()
        .collect { id -> if (id == null) hentikan() else mulai() }

    private fun mulai() {
        workManager.enqueueUniquePeriodicWork(
            KERJA_BERKALA,
            ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<NotificationSyncWorker>(INTERVAL)
                .setConstraints(jaringan)
                .build(),
        )
    }

    private suspend fun hentikan() {
        workManager.cancelUniqueWork(KERJA_BERKALA)
        workManager.cancelUniqueWork(KERJA_SEKARANG)
        reminder.batalkanSemua()
        settings.hapusLastNotificationId()
        repository.kosongkanBelumDibaca()
        notifier.tutupSemua()
    }

    /** Dipanggil saat aplikasi kembali ke depan. Tidak melakukan apa-apa kalau belum login. */
    fun sinkronSekarang() {
        workManager.enqueueUniqueWork(
            KERJA_SEKARANG,
            ExistingWorkPolicy.KEEP,
            OneTimeWorkRequestBuilder<NotificationSyncWorker>().setConstraints(jaringan).build(),
        )
    }

    /** Isi [NotificationSyncWorker]. */
    suspend fun sinkron() {
        syncer.sinkron()
        if (currentUser.first() == null) return // sesi ternyata sudah berakhir
        repository.segarkanBelumDibaca()
        val hariIni = hariIniWib()
        val jadwal = scheduleRepository.semua(hariIni, hariIni.plusDays(HARI_PENGINGAT))
        if (jadwal is Resource.Success) reminder.samakan(jadwal.data)
    }
}
