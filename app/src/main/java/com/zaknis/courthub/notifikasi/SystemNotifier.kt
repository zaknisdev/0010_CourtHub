package com.zaknis.courthub.notifikasi

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.annotation.StringRes
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.zaknis.courthub.MainActivity
import com.zaknis.courthub.R
import com.zaknis.courthub.data.model.Notifikasi
import com.zaknis.courthub.data.model.TipeNotifikasi

private const val CHANNEL_PENGINGAT_LATIHAN = "pengingat_latihan"

// Tag memisahkan id notifikasi server dari id jadwal, yang angkanya bisa sama.
private const val TAG_SERVER = "server"
private const val TAG_LATIHAN = "latihan"
private const val TAG_CONTOH = "contoh"
private const val TAG_RINGKASAN = "ringkasan"
private const val GRUP_SERVER = "server"

/** Menampilkan notifikasi sistem Android. */
class SystemNotifier(private val context: Context) {

    private val manager = NotificationManagerCompat.from(context)

    /** false kalau izinnya ditolak atau notifikasi aplikasi dimatikan di pengaturan sistem. */
    val isDiizinkan: Boolean get() = manager.areNotificationsEnabled()

    /** Aman dipanggil berulang; pilihan pengguna pada channel yang sudah ada tidak berubah. */
    fun buatChannel() {
        fun channel(
            id: String,
            @StringRes nama: Int,
            @StringRes keterangan: Int,
            penting: Boolean = false,
        ) = NotificationChannelCompat.Builder(
            id,
            if (penting) {
                NotificationManagerCompat.IMPORTANCE_HIGH
            } else {
                NotificationManagerCompat.IMPORTANCE_DEFAULT
            },
        )
            .setName(context.getString(nama))
            .setDescription(context.getString(keterangan))
            .build()

        manager.createNotificationChannelsCompat(
            listOf(
                channel(
                    TipeNotifikasi.JADWAL.channel,
                    R.string.channel_jadwal,
                    R.string.channel_jadwal_isi,
                ),
                channel(
                    TipeNotifikasi.PENGINGAT.channel,
                    R.string.channel_pengingat,
                    R.string.channel_pengingat_isi,
                ),
                channel(
                    TipeNotifikasi.PERTANDINGAN.channel,
                    R.string.channel_pertandingan,
                    R.string.channel_pertandingan_isi,
                ),
                channel(
                    TipeNotifikasi.IURAN.channel,
                    R.string.channel_iuran,
                    R.string.channel_iuran_isi,
                ),
                channel(
                    CHANNEL_PENGINGAT_LATIHAN,
                    R.string.channel_latihan,
                    R.string.channel_latihan_isi,
                    penting = true,
                ),
            )
        )
    }

    /**
     * Grupnya dibuat sendiri. Tanpa ini Android menggabungkan beberapa notifikasi secara otomatis,
     * dan mengetuk gabungan itu membuka Beranda, bukan riwayat notifikasi.
     */
    fun tampilkan(notifikasi: Notifikasi) {
        kirim(
            tag = TAG_SERVER,
            id = notifikasi.id,
            channel = notifikasi.tipe.channel,
            judul = notifikasi.judul,
            isi = notifikasi.isi,
            waktu = notifikasi.dibuatPada.toEpochMilli(),
        ) { setGroup(GRUP_SERVER) }
        kirim(
            tag = TAG_RINGKASAN,
            id = 0,
            channel = TipeNotifikasi.PENGINGAT.channel,
            judul = context.getString(R.string.notifikasi_baru),
            isi = context.getString(R.string.notifikasi_baru_isi),
        ) {
            setGroup(GRUP_SERVER)
            setGroupSummary(true)
            setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_CHILDREN)
        }
    }

    fun tampilkanLatihan(jadwalId: Int, judul: String, isi: String) =
        kirim(TAG_LATIHAN, jadwalId, CHANNEL_PENGINGAT_LATIHAN, judul, isi)

    fun tampilkanContoh() = kirim(
        tag = TAG_CONTOH,
        id = 0,
        channel = TipeNotifikasi.PENGINGAT.channel,
        judul = context.getString(R.string.notifikasi_tes_judul),
        isi = context.getString(R.string.notifikasi_tes_isi),
    )

    /** Menutup notifikasi server yang sudah dibaca atau dihapus di aplikasi. */
    fun tutup(id: Int) {
        manager.cancel(TAG_SERVER, id)
        val masihAda = manager.activeNotifications.any { it.tag == TAG_SERVER && it.id != id }
        if (!masihAda) manager.cancel(TAG_RINGKASAN, 0)
    }

    fun tutupSemua() = manager.cancelAll()

    @SuppressLint("MissingPermission") // sudah diperiksa lewat isDiizinkan
    private fun kirim(
        tag: String,
        id: Int,
        channel: String,
        judul: String,
        isi: String,
        waktu: Long = System.currentTimeMillis(),
        atur: NotificationCompat.Builder.() -> Unit = {},
    ) {
        if (!isDiizinkan) return
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notifikasi)
            .setColor(context.getColor(R.color.oranye))
            .setContentTitle(judul)
            .setContentText(isi)
            .setStyle(NotificationCompat.BigTextStyle().bigText(isi))
            .setWhen(waktu)
            .setShowWhen(true)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(bukaRiwayat())
            .apply(atur)
            .build()
        manager.notify(tag, id, notification)
    }

    private fun bukaRiwayat(): PendingIntent = PendingIntent.getActivity(
        context,
        0,
        Intent(context, MainActivity::class.java)
            .setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
            .putExtra(MainActivity.EXTRA_BUKA_NOTIFIKASI, true),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private val TipeNotifikasi.channel: String get() = name.lowercase()
}
