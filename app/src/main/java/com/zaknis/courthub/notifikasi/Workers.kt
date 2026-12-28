package com.zaknis.courthub.notifikasi

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.zaknis.courthub.CourtHubApp
import com.zaknis.courthub.di.AppContainer
import kotlinx.coroutines.flow.first
import java.time.Instant

private val CoroutineWorker.container: AppContainer
    get() = (applicationContext as CourtHubApp).container

/**
 * Selalu berakhir sukses. Kalau server tidak terjangkau atau sesinya habis, tidak perlu mencoba
 * terus: jadwal berkala berikutnya akan mengambil yang terlewat.
 */
class NotificationSyncWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        if (container.authRepository.isLoggedIn.first()) container.notificationWork.sinkron()
        return Result.success()
    }
}

class TrainingReminderWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val isAktif = container.notificationSettingsStore.pengaturan.first().pengingatLatihan
        val judul = judulPengingat(
            mulai = Instant.ofEpochMilli(inputData.getLong(KEY_MULAI, 0)),
            sekarang = Instant.now(),
        )
        if (isAktif && judul != null && container.authRepository.isLoggedIn.first()) {
            container.systemNotifier.tampilkanLatihan(
                jadwalId = inputData.getInt(KEY_ID, 0),
                judul = judul,
                isi = inputData.getString(KEY_ISI).orEmpty(),
            )
        }
        return Result.success()
    }

    companion object {
        const val KEY_ID = "id"
        const val KEY_MULAI = "mulai"
        const val KEY_ISI = "isi"
    }
}
