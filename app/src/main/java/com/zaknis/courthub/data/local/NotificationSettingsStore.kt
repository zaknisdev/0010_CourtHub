package com.zaknis.courthub.data.local

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import com.zaknis.courthub.data.model.TipeNotifikasi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** Hanya mengatur notifikasi sistem; riwayat di aplikasi tetap lengkap. */
data class PengaturanNotifikasi(
    val tipeAktif: Set<TipeNotifikasi> = TipeNotifikasi.entries.toSet(),
    /** Pengingat latihan 2 jam sebelumnya. */
    val pengingatLatihan: Boolean = true,
)

/** Pengaturan berlaku per perangkat, jadi tetap ada setelah logout. */
class NotificationSettingsStore(private val dataStore: DataStore<Preferences>) {

    val pengaturan: Flow<PengaturanNotifikasi> = dataStore.data.map { prefs ->
        PengaturanNotifikasi(
            tipeAktif = TipeNotifikasi.entries.filter { prefs[kunciTipe(it)] ?: true }.toSet(),
            pengingatLatihan = prefs[KEY_PENGINGAT_LATIHAN] ?: true,
        )
    }.distinctUntilChanged()

    suspend fun setTipe(tipe: TipeNotifikasi, aktif: Boolean) {
        dataStore.edit { it[kunciTipe(tipe)] = aktif }
    }

    suspend fun setPengingatLatihan(aktif: Boolean) {
        dataStore.edit { it[KEY_PENGINGAT_LATIHAN] = aktif }
    }

    /** Izin notifikasi Android 13+ hanya ditawarkan sekali. */
    val izinSudahDitawarkan: Flow<Boolean> =
        dataStore.data.map { it[KEY_IZIN_DITAWARKAN] ?: false }.distinctUntilChanged()

    suspend fun tandaiIzinDitawarkan() {
        dataStore.edit { it[KEY_IZIN_DITAWARKAN] = true }
    }

    /**
     * Notifikasi terakhir yang sudah disinkronkan, null = belum pernah. Dicatat bersama pemiliknya
     * supaya akun lain di perangkat yang sama tidak melanjutkan dari titik milik akun sebelumnya.
     */
    suspend fun lastNotificationId(userId: Int): Int? {
        val prefs = dataStore.data.first()
        return prefs[KEY_LAST_ID].takeIf { prefs[KEY_LAST_ID_USER] == userId }
    }

    suspend fun setLastNotificationId(userId: Int, id: Int) {
        dataStore.edit {
            it[KEY_LAST_ID] = id
            it[KEY_LAST_ID_USER] = userId
        }
    }

    suspend fun hapusLastNotificationId() {
        dataStore.edit {
            it.remove(KEY_LAST_ID)
            it.remove(KEY_LAST_ID_USER)
        }
    }

    private companion object {
        fun kunciTipe(tipe: TipeNotifikasi) = booleanPreferencesKey("tipe_${tipe.name}")
        val KEY_PENGINGAT_LATIHAN = booleanPreferencesKey("pengingat_latihan")
        val KEY_IZIN_DITAWARKAN = booleanPreferencesKey("izin_ditawarkan")
        val KEY_LAST_ID = intPreferencesKey("last_notification_id")
        val KEY_LAST_ID_USER = intPreferencesKey("last_notification_id_user")
    }
}
