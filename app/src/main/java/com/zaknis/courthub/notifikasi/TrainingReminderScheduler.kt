package com.zaknis.courthub.notifikasi

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.zaknis.courthub.R
import com.zaknis.courthub.data.local.UserSummary
import com.zaknis.courthub.data.model.Schedule
import com.zaknis.courthub.util.formatJam
import java.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private const val TAG = "pengingat-latihan"
private const val AWALAN_NAMA = "latihan-"
private const val AWALAN_MULAI = "mulai-"

/** Memasang pengingat 2 jam sebelum latihan lewat WorkManager, satu pekerjaan per jadwal. */
class TrainingReminderScheduler(
    private val context: Context,
    private val currentUser: Flow<UserSummary?>,
) {
    private val workManager = WorkManager.getInstance(context)
    private val mutex = Mutex()

    /** Untuk [jadwal] yang baru dimuat. Jadwal lain dibiarkan karena daftarnya bisa terfilter. */
    suspend fun terapkan(jadwal: List<Schedule>) = mutex.withLock { pasang(jadwal) }

    /** @param semua seluruh jadwal 7 hari ke depan; yang tidak ada di sini berarti sudah hilang. */
    suspend fun samakan(semua: List<Schedule>) = mutex.withLock {
        val ada = semua.map { namaKerja(it.id) }.toSet()
        workManager.getWorkInfosByTagFlow(TAG).first()
            .filter { !it.state.isFinished }
            .mapNotNull { info -> info.tags.find { it.startsWith(AWALAN_NAMA) } }
            .filter { it !in ada }
            .forEach { workManager.cancelUniqueWork(it) }
        pasang(semua)
    }

    fun batalkan(jadwalId: Int) {
        workManager.cancelUniqueWork(namaKerja(jadwalId))
    }

    suspend fun batalkanSemua() = mutex.withLock {
        workManager.cancelAllWorkByTag(TAG)
        Unit
    }

    private suspend fun pasang(jadwal: List<Schedule>) {
        // Daftar yang baru selesai dimuat setelah logout tidak boleh memasang pengingat lagi.
        if (currentUser.first() == null) return
        val sekarang = Instant.now()
        jadwal.forEach {
            when (val rencana = rencanaPengingat(it, sekarang)) {
                is RencanaPengingat.Pasang -> pasang(it, rencana)
                RencanaPengingat.Batalkan -> batalkan(it.id)
                RencanaPengingat.Biarkan -> if (!terpasangUntuk(it)) batalkan(it.id)
            }
        }
    }

    private fun pasang(jadwal: Schedule, rencana: RencanaPengingat.Pasang) {
        val request = OneTimeWorkRequestBuilder<TrainingReminderWorker>()
            .setInitialDelay(rencana.jeda)
            .setInputData(
                workDataOf(
                    TrainingReminderWorker.KEY_ID to jadwal.id,
                    TrainingReminderWorker.KEY_MULAI to jadwal.waktuMulai.toEpochMilli(),
                    TrainingReminderWorker.KEY_ISI to
                        context.getString(
                            R.string.notifikasi_pengingat_isi,
                            formatJam(jadwal.jamMulai, jadwal.jamSelesai),
                            jadwal.lokasi,
                        ),
                )
            )
            .addTag(TAG)
            .addTag(namaKerja(jadwal.id))
            .addTag(tagMulai(jadwal))
            .build()
        workManager.enqueueUniqueWork(namaKerja(jadwal.id), ExistingWorkPolicy.REPLACE, request)
    }

    private suspend fun terpasangUntuk(jadwal: Schedule): Boolean =
        workManager.getWorkInfosForUniqueWorkFlow(namaKerja(jadwal.id)).first()
            .any { info: WorkInfo -> !info.state.isFinished && tagMulai(jadwal) in info.tags }

    private fun namaKerja(id: Int) = "$AWALAN_NAMA$id"

    private fun tagMulai(jadwal: Schedule) =
        "$AWALAN_MULAI${jadwal.waktuMulai.toEpochMilli()}"
}
